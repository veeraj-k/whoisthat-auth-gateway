package com.whoisthat.auth.configs;

import com.whoisthat.auth.models.User;
import com.whoisthat.auth.repo.UserRepo;
import com.whoisthat.auth.util.PasswordUtil;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataLoader {

    @Bean
    CommandLineRunner load(UserRepo repo) {
        return args -> {
            if (repo.findByUsername("admin").isEmpty()) {
                repo.save(
                        new User(null,"admin", PasswordUtil.hash("password123"))
                );
            }
        };
    }
}