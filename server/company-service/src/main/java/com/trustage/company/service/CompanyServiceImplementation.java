package com.trustage.company.service;

import com.trustage.company.dto.request.CreateCompanyRequest;
import com.trustage.company.dto.request.UpdateCompanyRequest;
import com.trustage.company.dto.response.CompanyResponse;
import com.trustage.company.entity.Company;
import com.trustage.company.entity.CompanyMember;
import com.trustage.company.entity.enums.CompanyRole;
import com.trustage.company.entity.enums.CompanyStatus;
import com.trustage.company.entity.enums.ServiceType;
import com.trustage.company.exception.CompanyAlreadyExistsException;
import com.trustage.company.exception.CompanyNotFoundException;
import com.trustage.company.repository.CompanyMemberRepository;
import com.trustage.company.repository.CompanyRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CompanyServiceImplementation implements CompanyService{
    private final CompanyRepository companyRepository;
    private final CompanyMemberRepository companyMemberRepository;

    CompanyServiceImplementation(CompanyRepository companyRepository, CompanyMemberRepository companyMemberRepository) {
        this.companyRepository = companyRepository;
        this.companyMemberRepository = companyMemberRepository;
    }

    @Override
    @Transactional
    public CompanyResponse create(Long userId, CreateCompanyRequest request) {

        if (companyRepository.existsByEIK(request.EIK())) {
            throw new CompanyAlreadyExistsException(request.EIK());
        }

        Company company = new Company();
        company.setCompanyName(request.companyName());
        company.setEIK(request.EIK());
        company.setDescription(request.description());
        company.setPhoneNumber(request.phoneNumber());
        company.setServiceType(request.serviceType());
        company.setCity(request.city());
        Company savedCompany = companyRepository.save(company);

        CompanyMember owner = new CompanyMember();
        owner.setCompany(savedCompany);
        owner.setUserId(userId);
        owner.setRole(CompanyRole.OWNER);
        companyMemberRepository.save(owner);

        return CompanyResponse.from(savedCompany);
    }

    @Override
    @Transactional(readOnly = true)
    public CompanyResponse getById(Long userId, Long companyId) {
        return companyRepository.findById(companyId)
                .filter(company -> company.getStatus() == CompanyStatus.APPROVED
                        || companyMemberRepository.existsByCompanyIdAndUserId(companyId, userId))
                .map(CompanyResponse::from)
                .orElseThrow(() -> new CompanyNotFoundException(companyId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompanyResponse> getMine(Long userId) {
        return companyMemberRepository.findAllByUserId(userId).stream()
                .map(CompanyMember::getCompany)
                .map(CompanyResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompanyResponse> search(String name, ServiceType serviceType) {
        String companyName = name == null ? "" : name.trim();

        List<Company> companies = serviceType == null
                ? companyRepository.findAllByStatusAndCompanyNameContainingIgnoreCase(
                        CompanyStatus.APPROVED, companyName)
                : companyRepository.findAllByStatusAndServiceTypeAndCompanyNameContainingIgnoreCase(
                        CompanyStatus.APPROVED, serviceType, companyName);

        return companies.stream().map(CompanyResponse::from).toList();
    }

    @Override
    @Transactional
    public CompanyResponse update(Long userId, Long companyId, UpdateCompanyRequest request) {
        CompanyMember member = companyMemberRepository.findByCompanyIdAndUserId(companyId, userId)
                .filter(found -> found.getRole() == CompanyRole.OWNER)
                .orElseThrow(() -> new AccessDeniedException("Only the owner can update the company"));

        Company company = member.getCompany();
        company.setServiceType(request.serviceType());
        company.setDescription(request.description());
        company.setPhoneNumber(request.phoneNumber());
        company.setCity(request.city());

        return CompanyResponse.from(company);
    }
}
