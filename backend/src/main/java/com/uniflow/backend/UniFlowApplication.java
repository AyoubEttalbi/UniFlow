package com.uniflow.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import com.uniflow.backend.config.RateLimitProperties;
import com.uniflow.backend.group.application.ContributionProperties;

@SpringBootApplication
@EnableConfigurationProperties({ContributionProperties.class, RateLimitProperties.class})
public class UniFlowApplication {

    public static void main(String[] args) {
        SpringApplication.run(UniFlowApplication.class, args);
    }
}
