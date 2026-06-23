package com.spacebook;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class SpaceBookApplication {
    public static void main(String[] args) {
        SpringApplication.run(SpaceBookApplication.class, args);
    }
}
