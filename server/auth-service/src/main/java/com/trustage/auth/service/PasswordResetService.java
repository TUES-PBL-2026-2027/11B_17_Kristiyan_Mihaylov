package com.trustage.auth.service;

import com.trustage.auth.dto.request.ResetPasswordRequest;

public interface PasswordResetService {
    void requestReset(String email);

    void resetPassword(ResetPasswordRequest request);
}
