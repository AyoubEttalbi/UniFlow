package com.uniflow.backend.bootstrap;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component
public class DemoSeedHealthIndicator implements HealthIndicator {

    private final DemoDataSeeder seeder;

    public DemoSeedHealthIndicator(DemoDataSeeder seeder) {
        this.seeder = seeder;
    }

    @Override
    public Health health() {
        if (seeder.isReady()) {
            return Health.up().withDetail("demoSeed", "ready").build();
        }
        return Health.down().withDetail("demoSeed", "not ready").build();
    }
}
