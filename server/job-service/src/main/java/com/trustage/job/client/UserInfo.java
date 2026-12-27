package com.trustage.job.client;

public record UserInfo(String firstName, String lastName, String phoneNumber) {

    public String fullName() {
        return firstName + " " + lastName;
    }
}
