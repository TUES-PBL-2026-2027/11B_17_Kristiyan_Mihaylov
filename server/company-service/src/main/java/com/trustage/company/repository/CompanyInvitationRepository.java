package com.trustage.company.repository;

import com.trustage.company.entity.CompanyInvitation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CompanyInvitationRepository extends JpaRepository<CompanyInvitation, Long> {
    boolean existsByCompanyIdAndUserId(Long companyId, Long userId);
    Optional<CompanyInvitation> findByIdAndUserId(Long id, Long userId);
    Optional<CompanyInvitation> findByIdAndCompanyId(Long id, Long companyId);

    @EntityGraph(attributePaths = "company")
    List<CompanyInvitation> findAllByCompanyId(Long companyId);

    @EntityGraph(attributePaths = "company")
    List<CompanyInvitation> findAllByUserId(Long userId);
}
