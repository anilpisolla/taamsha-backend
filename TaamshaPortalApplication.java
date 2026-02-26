package com.taamsha;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Taamsha Village Portal — Spring Boot Application Entry Point
 *
 * @EnableScheduling activates the scheduler used for:
 *   - Auto-publishing content when publishAt arrives
 *   - Auto-archiving content when expireAt passes
 *   - Cleaning up expired unverified user accounts
 */
@SpringBootApplication
@EnableScheduling
public class TaamshaPortalApplication {

    public static void main(String[] args) {
        SpringApplication.run(TaamshaPortalApplication.class, args);
    }
}
