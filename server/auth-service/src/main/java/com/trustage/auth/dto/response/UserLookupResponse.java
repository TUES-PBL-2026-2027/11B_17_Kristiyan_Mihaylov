package com.trustage.auth.dto.response;

import com.trustage.auth.entity.User;

public record UserLookupResponse(Long id, String firstName, String lastName) {

    public static UserLookupResponse from(User user) {
        return new UserLookupResponse(user.getId(), user.getFirstName(), user.getLastName());
    }
}
