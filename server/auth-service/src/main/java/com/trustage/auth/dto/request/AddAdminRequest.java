package com.trustage.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AddAdminRequest(@NotBlank @Email String email) {
}
