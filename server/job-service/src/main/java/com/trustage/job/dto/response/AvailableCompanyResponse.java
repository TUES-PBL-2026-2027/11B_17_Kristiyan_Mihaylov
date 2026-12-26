package com.trustage.job.dto.response;

import com.trustage.job.client.CompanyWorkers;
import com.trustage.job.client.Worker;

import java.util.List;

public record AvailableCompanyResponse(Long companyId,
                                       String companyName,
                                       String city,
                                       List<Worker> availableWorkers) {

    public static AvailableCompanyResponse from(CompanyWorkers company, List<Worker> availableWorkers) {
        return new AvailableCompanyResponse(
                company.companyId(),
                company.companyName(),
                company.city(),
                availableWorkers
        );
    }
}
