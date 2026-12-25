package com.trustage.company.dto.request;

import com.trustage.company.entity.enums.CompanyRole;
import jakarta.validation.constraints.NotNull;

public record AddMemberRequest(@NotNull Long userId,
                               @NotNull CompanyRole role) {
}
