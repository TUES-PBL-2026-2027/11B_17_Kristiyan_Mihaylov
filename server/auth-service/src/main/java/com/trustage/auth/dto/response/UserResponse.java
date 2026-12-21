package com.trustage.auth.dto.response;

import com.trustage.auth.entity.User;
import com.trustage.auth.entity.enums.Role;

import java.time.Instant;

public record UserResponse(Long id, String firstName, String lastName, String phoneNumber, String email, Role role, boolean emailVerified, Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getPhoneNumber(),
                user.getEmail(),
                user.getRole(),
                user.isEmailVerified(),
                user.getCreatedAt()
        );
    }
}
