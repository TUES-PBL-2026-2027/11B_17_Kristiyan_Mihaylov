package com.trustage.auth.service;

import com.trustage.auth.entity.User;

public interface RefreshTokenService {
    String issue(User user);

    /** Marks the token as used and returns its owner. */
    User consume(String rawToken);

    void revoke(String rawToken);

    void revokeAll(User user);
}
