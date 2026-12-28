package com.trustage.company.dto.request;

import com.trustage.company.entity.enums.CompanyRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record InviteMemberRequest(@NotBlank @Email String email,
                                  @NotNull CompanyRole role) {
}
