#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

mvn -q -f "$PROJECT_DIR/pom.xml" -pl shared -am install -DskipTests
mvn -f "$PROJECT_DIR/pom.xml" -pl desktop javafx:run
