package com.trustage.auth.config;

import com.trustage.auth.entity.User;
import com.trustage.auth.entity.enums.Role;
import com.trustage.auth.repository.UserRepository;
import com.trustage.auth.service.EmailNormalizer;
import com.trustage.auth.service.PhoneNumberNormalizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DefaultAdminInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DefaultAdminInitializer.class);

    private final AdminProperties adminProperties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailNormalizer emailNormalizer;
    private final PhoneNumberNormalizer phoneNumberNormalizer;

    DefaultAdminInitializer(AdminProperties adminProperties,
                            UserRepository userRepository,
                            PasswordEncoder passwordEncoder,
                            EmailNormalizer emailNormalizer,
                            PhoneNumberNormalizer phoneNumberNormalizer) {
        this.adminProperties = adminProperties;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailNormalizer = emailNormalizer;
        this.phoneNumberNormalizer = phoneNumberNormalizer;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!adminProperties.isConfigured()) {
            return;
        }

        String email = emailNormalizer.normalize(adminProperties.email());
        if (userRepository.existsByEmail(email)) {
            return;
        }

        User admin = new User();
        admin.setFirstName("Trustage");
        admin.setLastName("Admin");
        admin.setEmail(email);
        admin.setPhoneNumber(phoneNumberNormalizer.normalize(adminProperties.phoneNumber()));
        admin.setPasswordHash(passwordEncoder.encode(adminProperties.password()));
        admin.setRole(Role.ADMIN);
        admin.setEmailVerified(true);
        userRepository.save(admin);
        log.info("Default admin account was created");
    }
}
