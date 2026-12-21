package com.trustage.auth.service;

import com.trustage.auth.dto.request.RegisterRequest;
import com.trustage.auth.dto.response.UserResponse;

public interface AuthService {
    UserResponse register(RegisterRequest request);
}
