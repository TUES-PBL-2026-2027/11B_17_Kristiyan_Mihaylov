package com.trustage.auth.service;

import com.trustage.auth.entity.User;

public interface EmailVerificationService {
    void sendVerification(User user);

    void verify(String rawToken);

    void resend(String email);
}
