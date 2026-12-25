package com.trustage.company.dto.response;

import com.trustage.company.entity.Company;
import com.trustage.company.entity.enums.CompanyStatus;
import com.trustage.company.entity.enums.ServiceType;

import java.time.Instant;

public record CompanyResponse(Long id,
                              String companyName,
                              String EIK,
                              ServiceType serviceType,
                              String description,
                              String phoneNumber,
                              String city,
                              CompanyStatus status,
                              String rejectionReason,
                              Instant createdAt) {

    public static CompanyResponse from(Company company) {
        return new CompanyResponse(
                company.getId(),
                company.getCompanyName(),
                company.getEIK(),
                company.getServiceType(),
                company.getDescription(),
                company.getPhoneNumber(),
                company.getCity(),
                company.getStatus(),
                company.getRejectionReason(),
                company.getCreatedAt()
        );
    }
}
