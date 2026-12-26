package com.trustage.company.service;

import com.trustage.company.dto.response.CompanyWorkersResponse;
import com.trustage.company.entity.enums.ServiceType;

import java.util.List;

public interface CompanyWorkerService {
    CompanyWorkersResponse getByCompany(Long companyId);

    List<CompanyWorkersResponse> search(ServiceType serviceType, String city);
}
