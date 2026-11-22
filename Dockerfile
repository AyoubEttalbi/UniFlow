# syntax=docker/dockerfile:1.7

FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /workspace

COPY pom.xml ./
COPY shared/pom.xml shared/pom.xml
COPY backend/pom.xml backend/pom.xml
COPY desktop/pom.xml desktop/pom.xml

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp -pl backend -am -Dmaven.test.skip=true -DexcludeGroupIds=com.uniflow \
    dependency:go-offline

COPY shared/src shared/src
COPY backend/src backend/src

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp -pl backend -am -Dmaven.test.skip=true package

RUN java -Djarmode=layertools -jar backend/target/uniflow-backend.jar extract --destination /workspace/layers

FROM eclipse-temurin:21-jre-alpine AS runtime

RUN mkdir -p /app/uploads \
    && addgroup -S -g 10001 uniflow \
    && adduser -S -u 10001 -G uniflow -h /app uniflow \
    && chown -R uniflow:uniflow /app

WORKDIR /app

COPY --from=build --chown=uniflow:uniflow /workspace/layers/dependencies/ ./
COPY --from=build --chown=uniflow:uniflow /workspace/layers/spring-boot-loader/ ./
COPY --from=build --chown=uniflow:uniflow /workspace/layers/snapshot-dependencies/ ./
COPY --from=build --chown=uniflow:uniflow /workspace/layers/application/ ./

USER uniflow
EXPOSE 8080

ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"

HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
    CMD wget -q --spider http://127.0.0.1:8080/actuator/health || exit 1

ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
