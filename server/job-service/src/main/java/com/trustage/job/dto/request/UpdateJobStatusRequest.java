package com.trustage.job.dto.request;

import com.trustage.job.entity.enums.JobStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateJobStatusRequest(@NotNull JobStatus status) {
}
