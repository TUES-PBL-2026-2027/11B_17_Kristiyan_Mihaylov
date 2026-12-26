package com.trustage.company.service;

import com.trustage.company.dto.response.CompanyWorkersResponse;
import com.trustage.company.entity.Company;
import com.trustage.company.entity.CompanyMember;
import com.trustage.company.entity.enums.CompanyRole;
import com.trustage.company.entity.enums.CompanyStatus;
import com.trustage.company.entity.enums.ServiceType;
import com.trustage.company.exception.CompanyNotFoundException;
import com.trustage.company.repository.CompanyMemberRepository;
import com.trustage.company.repository.CompanyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CompanyWorkerServiceImplementation implements CompanyWorkerService {
    private final CompanyRepository companyRepository;
    private final CompanyMemberRepository companyMemberRepository;

    CompanyWorkerServiceImplementation(CompanyRepository companyRepository,
                                       CompanyMemberRepository companyMemberRepository) {
        this.companyRepository = companyRepository;
        this.companyMemberRepository = companyMemberRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public CompanyWorkersResponse getByCompany(Long companyId) {
        Company company = companyRepository.findById(companyId)
                .filter(found -> found.getStatus() == CompanyStatus.APPROVED)
                .orElseThrow(() -> new CompanyNotFoundException(companyId));

        return CompanyWorkersResponse.from(company,
                companyMemberRepository.findAllByCompanyIdAndRole(companyId, CompanyRole.WORKER));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompanyWorkersResponse> search(ServiceType serviceType, String city) {
        List<Company> companies = companyRepository.findAllByStatusAndServiceTypeAndCityContainingIgnoreCase(
                CompanyStatus.APPROVED, serviceType, city == null ? "" : city.trim());
        List<Long> companyIds = companies.stream().map(Company::getId).toList();

        Map<Long, List<CompanyMember>> workersByCompany = companyMemberRepository
                .findAllByCompanyIdInAndRole(companyIds, CompanyRole.WORKER)
                .stream()
                .collect(Collectors.groupingBy(member -> member.getCompany().getId()));

        return companies.stream()
                .filter(company -> workersByCompany.containsKey(company.getId()))
                .map(company -> CompanyWorkersResponse.from(company, workersByCompany.get(company.getId())))
                .toList();
    }
}
