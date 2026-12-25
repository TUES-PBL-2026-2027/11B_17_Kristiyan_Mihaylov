package com.trustage.company.service;

import com.trustage.company.dto.request.RejectCompanyRequest;
import com.trustage.company.dto.response.CompanyResponse;
import com.trustage.company.entity.Company;
import com.trustage.company.entity.enums.CompanyStatus;
import com.trustage.company.exception.CompanyAlreadyReviewedException;
import com.trustage.company.exception.CompanyNotFoundException;
import com.trustage.company.repository.CompanyRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@PreAuthorize("hasRole('ADMIN')")
public class CompanyReviewServiceImplementation implements CompanyReviewService {
    private final CompanyRepository companyRepository;

    CompanyReviewServiceImplementation(CompanyRepository companyRepository) {
        this.companyRepository = companyRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompanyResponse> getPending() {
        return companyRepository.findAllByStatus(CompanyStatus.PENDING).stream()
                .map(CompanyResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public CompanyResponse approve(Long adminId, Long companyId) {
        Company company = findPending(companyId);
        review(company, adminId, CompanyStatus.APPROVED);
        return CompanyResponse.from(company);
    }

    @Override
    @Transactional
    public CompanyResponse reject(Long adminId, Long companyId, RejectCompanyRequest request) {
        Company company = findPending(companyId);
        review(company, adminId, CompanyStatus.REJECTED);
        company.setRejectionReason(request.reason());
        return CompanyResponse.from(company);
    }

    private Company findPending(Long companyId) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new CompanyNotFoundException(companyId));
        if (company.getStatus() != CompanyStatus.PENDING) {
            throw new CompanyAlreadyReviewedException(companyId);
        }
        return company;
    }

    private void review(Company company, Long adminId, CompanyStatus status) {
        company.setStatus(status);
        company.setReviewedBy(adminId);
        company.setReviewedAt(Instant.now());
    }
}
