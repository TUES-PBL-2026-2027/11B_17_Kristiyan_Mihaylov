package com.trustage.auth.dto.response;

import com.trustage.auth.entity.User;

public record AdminResponse(Long id, String firstName, String lastName, String email, boolean systemAdmin) {

    public static AdminResponse from(User user, boolean systemAdmin) {
        return new AdminResponse(user.getId(), user.getFirstName(), user.getLastName(), user.getEmail(), systemAdmin);
    }
}
