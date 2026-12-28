package com.trustage.auth.service;

import com.trustage.auth.config.AdminProperties;
import com.trustage.auth.entity.User;
import com.trustage.auth.entity.enums.Role;
import org.springframework.stereotype.Component;

@Component
public class SystemAdminPolicy {
    private final AdminProperties adminProperties;
    private final EmailNormalizer emailNormalizer;

    SystemAdminPolicy(AdminProperties adminProperties, EmailNormalizer emailNormalizer) {
        this.adminProperties = adminProperties;
        this.emailNormalizer = emailNormalizer;
    }

    public boolean isSystemAdmin(User user) {
        return adminProperties.isConfigured()
                && user.getRole() == Role.ADMIN
                && user.getEmail().equals(emailNormalizer.normalize(adminProperties.email()));
    }
}
