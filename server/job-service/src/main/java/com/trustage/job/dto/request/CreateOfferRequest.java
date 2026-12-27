package com.trustage.job.dto.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateOfferRequest(@NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal price,
                                 @NotBlank @Size(max = 2000) String description,
                                 @NotNull @FutureOrPresent LocalDate deadline,
                                 @NotNull @Min(1) @Max(14) Integer updateIntervalDays) {
}
