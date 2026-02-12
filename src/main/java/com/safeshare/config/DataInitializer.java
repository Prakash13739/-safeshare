package com.safeshare.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner initData() {
        return args -> {
            // Default user creation removed. Users must register.
            System.out.println("Application started. Ready for user registration.");
        };
    }
}
