package com.trustage.job.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;

public record CreateJobRequest(@NotNull Long companyId,
                               @NotNull Long workerId,
                               @NotNull @Future Instant inspectionAt,
                               @NotBlank @Size(max = 150) String title,
                               @NotBlank @Size(max = 2000) String description,
                               @NotBlank @Size(max = 100) String city,
                               @NotBlank @Size(max = 255) String address,
                               @NotNull @FutureOrPresent LocalDate desiredDeadline) {
}
