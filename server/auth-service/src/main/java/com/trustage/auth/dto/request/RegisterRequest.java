package com.trustage.auth.dto.request;

import com.trustage.auth.dto.validation.ValidPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(@NotBlank @Size(max = 100) String firstName,
                              @NotBlank @Size(max = 100) String lastName,
                              @NotBlank @Size(max = 20) @Pattern(regexp = "^(\\+359|0)\\d{8,9}$") String phoneNumber,
                              @NotBlank @Email @Size(max = 255) String email,
                              @ValidPassword String password) {
}
