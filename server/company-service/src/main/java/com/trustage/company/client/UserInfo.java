package com.trustage.company.client;

public record UserInfo(Long id, String firstName, String lastName) {

    public String fullName() {
        return firstName + " " + lastName;
    }
}
