package com.trustage.company.dto.response;

import com.trustage.company.entity.Company;
import com.trustage.company.entity.CompanyMember;
import com.trustage.company.entity.enums.ServiceType;

import java.util.List;

public record CompanyWorkersResponse(Long companyId,
                                     String companyName,
                                     String city,
                                     ServiceType serviceType,
                                     List<WorkerResponse> workers) {

    public static CompanyWorkersResponse from(Company company, List<CompanyMember> workers) {
        return new CompanyWorkersResponse(
                company.getId(),
                company.getCompanyName(),
                company.getCity(),
                company.getServiceType(),
                workers.stream().map(WorkerResponse::from).toList()
        );
    }
}
