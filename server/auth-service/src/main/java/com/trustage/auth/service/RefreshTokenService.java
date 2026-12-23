package com.trustage.auth.service;

import com.trustage.auth.entity.User;

public interface RefreshTokenService {
    String issue(User user);

    User consume(String rawToken);

    void revoke(String rawToken);

    void revokeAll(User user);
}
