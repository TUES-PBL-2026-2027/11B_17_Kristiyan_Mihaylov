package com.trustage.job.dto.request;

import jakarta.validation.constraints.NotNull;

public record AssignWorkerRequest(@NotNull Long workerId) {
}
