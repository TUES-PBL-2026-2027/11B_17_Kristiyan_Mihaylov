package com.trustage.company.repository;

import com.trustage.company.entity.CompanyMember;
import com.trustage.company.entity.enums.CompanyRole;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CompanyMemberRepository extends JpaRepository<CompanyMember, Long> {
    Optional<CompanyMember> findByCompanyIdAndUserId(Long companyId, Long userId);
    boolean existsByCompanyIdAndUserId(Long companyId, Long userId);
    List<CompanyMember> findAllByCompanyId(Long companyId);
    List<CompanyMember> findAllByCompanyIdAndRole(Long companyId, CompanyRole role);
    List<CompanyMember> findAllByCompanyIdInAndRole(List<Long> companyIds, CompanyRole role);

    @EntityGraph(attributePaths = "company")
    List<CompanyMember> findAllByUserId(Long userId);
}
