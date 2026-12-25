package com.trustage.company.dto.request;

import com.trustage.company.entity.enums.ServiceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateCompanyRequest(@NotBlank @Size(max = 150) String companyName,
                                   @NotBlank @Pattern(regexp = "^(\\d{9}|\\d{13})$") String EIK,
                                   @NotNull ServiceType serviceType,
                                   @Size(max = 1000) String description,
                                   @NotBlank @Size(max = 20) @Pattern(regexp = "^(\\+359|0)\\d{8,9}$") String phoneNumber,
                                   @NotBlank @Size(max = 100) String city) {
}
