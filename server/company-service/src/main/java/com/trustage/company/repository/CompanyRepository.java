package com.trustage.company.repository;

import com.trustage.company.entity.Company;
import com.trustage.company.entity.enums.CompanyStatus;
import com.trustage.company.entity.enums.ServiceType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CompanyRepository extends JpaRepository<Company, Long> {
    boolean existsByEIK(String EIK);
    List<Company> findAllByStatus(CompanyStatus status);
    List<Company> findAllByStatusAndCompanyNameContainingIgnoreCase(CompanyStatus status, String companyName);
    List<Company> findAllByStatusAndServiceTypeAndCompanyNameContainingIgnoreCase(CompanyStatus status, ServiceType serviceType, String companyName);
    List<Company> findAllByStatusAndServiceTypeAndCityContainingIgnoreCase(CompanyStatus status, ServiceType serviceType, String city);
}
