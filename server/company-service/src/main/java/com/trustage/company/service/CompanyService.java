package com.trustage.company.service;

import com.trustage.company.dto.request.CreateCompanyRequest;
import com.trustage.company.dto.request.UpdateCompanyRequest;
import com.trustage.company.dto.response.CompanyResponse;
import com.trustage.company.entity.enums.ServiceType;

import java.util.List;

public interface CompanyService {
    CompanyResponse create(Long userId, CreateCompanyRequest request);

    CompanyResponse getById(Long userId, Long companyId);

    List<CompanyResponse> getMine(Long userId);

    List<CompanyResponse> search(String name, ServiceType serviceType);

    CompanyResponse update(Long userId, Long companyId, UpdateCompanyRequest request);
}
