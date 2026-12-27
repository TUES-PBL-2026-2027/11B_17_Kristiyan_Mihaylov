package com.trustage.company.client;

import java.util.Optional;

public interface UserClient {
    Optional<UserInfo> findByEmail(String email);
}
