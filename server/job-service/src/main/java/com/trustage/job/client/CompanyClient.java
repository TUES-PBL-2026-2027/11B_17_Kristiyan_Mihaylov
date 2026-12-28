package com.trustage.job.client;

import com.trustage.job.entity.enums.ServiceType;

import java.util.List;
import java.util.Optional;

public interface CompanyClient {
    Optional<CompanyInfo> findCompany(Long companyId);

    List<CompanyInfo> findMyCompanies();

    Optional<CompanyRole> findRole(Long companyId, Long userId);

    Optional<CompanyWorkers> findWorkers(Long companyId);

    List<CompanyWorkers> searchWorkers(ServiceType serviceType, String city);
}
