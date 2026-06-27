package com.spacebook;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Spring Boot entry point for the SpaceBook backend application.
 */
@SpringBootApplication
@EnableAsync
public class SpaceBookApplication {
    /**
     * Starts the SpaceBook application.
     *
     * @param args command-line arguments passed to the application
     */
    public static void main(String[] args) {
        SpringApplication.run(SpaceBookApplication.class, args);
    }
}
