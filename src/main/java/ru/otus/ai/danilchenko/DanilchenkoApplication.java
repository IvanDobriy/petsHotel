package ru.otus.ai.danilchenko;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class DanilchenkoApplication {
    public static void main(String[] args) {
        SpringApplication.run(DanilchenkoApplication.class, args);
    }
}
