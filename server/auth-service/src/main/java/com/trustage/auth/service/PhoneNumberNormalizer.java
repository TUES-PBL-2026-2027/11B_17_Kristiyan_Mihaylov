package com.trustage.auth.service;

import org.springframework.stereotype.Component;

@Component
public class PhoneNumberNormalizer {

    public String normalize(String phoneNumber) {
        String trimmed = phoneNumber.trim();
        if (trimmed.startsWith("0")) {
            return "+359" + trimmed.substring(1);
        }
        return trimmed;
    }
}
