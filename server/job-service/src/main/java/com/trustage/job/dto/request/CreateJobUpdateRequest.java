package com.trustage.job.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateJobUpdateRequest(@NotBlank @Size(max = 1000) String comment) {
}
