package com.startupmap.config;

import com.startupmap.model.Admin;
import com.startupmap.repository.AdminRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        // Create default admin if it doesn't exist
        if (adminRepository.findByUsername("admin").isEmpty()) {
            Admin admin = new Admin();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("admin123")); // Change this in production!
            admin.setPasscode(passwordEncoder.encode("123start@")); // Change this in production!
            admin.setRole("ADMIN");
            adminRepository.save(admin);
            System.out.println("Default admin created: username=admin, password=admin123, passcode=123start@");
        }
    }
}

