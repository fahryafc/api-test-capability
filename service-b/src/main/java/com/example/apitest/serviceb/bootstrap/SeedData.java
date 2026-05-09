package com.example.apitest.serviceb.bootstrap;

import com.example.apitest.serviceb.domain.UserAccount;
import com.example.apitest.serviceb.repository.UserAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class SeedData implements CommandLineRunner {
    private final UserAccountRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public SeedData(UserAccountRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (!userRepository.existsByEmail("alice@example.com")) {
            userRepository.save(new UserAccount(
                    "alice@example.com",
                    "Alice Demo",
                    passwordEncoder.encode("password123")
            ));
        }
    }
}
