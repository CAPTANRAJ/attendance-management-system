package com.captanraj.attendance.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

@Configuration
@RequiredArgsConstructor
public class DemoSeedConfig {

    private final DemoDataSeeder demoDataSeeder;

    @Value("${app.seed.demo-data:false}")
    private boolean demoDataEnabled;

    @Bean
    @Order(2)
    public CommandLineRunner seedDemoData() {
        return args -> {
            if (demoDataEnabled && demoDataSeeder.seedIfEmpty()) {
                System.out.println("Demo data seeded: 8 members with attendance for the last 14 days (excluding Sundays).");
            }
        };
    }
}
