package com.trustage.company.service;

import com.trustage.company.dto.request.RejectCompanyRequest;
import com.trustage.company.dto.response.CompanyResponse;

import java.util.List;

public interface CompanyReviewService {
    List<CompanyResponse> getPending();

    CompanyResponse approve(Long adminId, Long companyId);

    CompanyResponse reject(Long adminId, Long companyId, RejectCompanyRequest request);
}
