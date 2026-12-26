package com.trustage.company.dto.request;

import com.trustage.company.entity.enums.CompanyRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AddMemberRequest(@NotNull Long userId,
                               @NotNull CompanyRole role,
                               @NotBlank @Size(max = 150) String displayName) {
}
