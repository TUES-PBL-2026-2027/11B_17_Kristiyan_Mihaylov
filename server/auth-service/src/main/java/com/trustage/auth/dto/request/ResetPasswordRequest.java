package com.trustage.auth.dto.request;

import com.trustage.auth.dto.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;

public record ResetPasswordRequest(@NotBlank String token,
                                   @ValidPassword String newPassword) {
}
