package com.example.demo.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Legacy demo user seeding is disabled so all portal workflows run strictly on real registered users
 * and environment-configured Super Admin credentials via AdminBootstrapInitializer.
 */
@Component
public class DemoUserSeeder implements CommandLineRunner {

    @Override
    public void run(String... args) {
        // Intentionally no-op: demo user profiles are excluded from the platform.
    }
}
