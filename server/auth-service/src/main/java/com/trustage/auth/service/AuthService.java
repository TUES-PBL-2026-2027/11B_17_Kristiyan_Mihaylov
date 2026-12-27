package com.trustage.auth.service;

import com.trustage.auth.dto.request.LoginRequest;
import com.trustage.auth.dto.request.RegisterRequest;
import com.trustage.auth.dto.response.AuthResponse;
import com.trustage.auth.dto.response.UserLookupResponse;
import com.trustage.auth.dto.response.UserResponse;

public interface AuthService {
    UserResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refresh(String refreshToken);

    void logout(String refreshToken);

    UserResponse getCurrentUser(Long userId);

    UserLookupResponse findByEmail(String email);
}
