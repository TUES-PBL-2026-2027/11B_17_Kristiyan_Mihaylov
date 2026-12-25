package com.trustage.company.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectCompanyRequest(@NotBlank @Size(max = 500) String reason) {
}
