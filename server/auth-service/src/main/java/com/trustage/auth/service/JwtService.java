package com.trustage.auth.service;

import com.trustage.auth.entity.User;

public interface JwtService {
    String createAccessToken(User user);
}
