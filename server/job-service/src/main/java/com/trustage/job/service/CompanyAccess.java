package com.trustage.job.service;

import com.trustage.job.client.CompanyClient;
import com.trustage.job.client.CompanyRole;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class CompanyAccess {
    private final CompanyClient companyClient;

    CompanyAccess(CompanyClient companyClient) {
        this.companyClient = companyClient;
    }

    public boolean canManage(Long userId, Long companyId) {
        return companyClient.findRole(companyId, userId)
                .filter(role -> role == CompanyRole.OWNER || role == CompanyRole.MANAGER)
                .isPresent();
    }

    public boolean isMember(Long userId, Long companyId) {
        return companyClient.findRole(companyId, userId).isPresent();
    }

    public Set<Long> findCompaniesOfMember(Long userId, Stream<Long> companyIds) {
        return companyIds.distinct()
                .filter(companyId -> isMember(userId, companyId))
                .collect(Collectors.toSet());
    }

    public void requireCanManage(Long userId, Long companyId) {
        if (!canManage(userId, companyId)) {
            throw new AccessDeniedException("Only the owner or a manager of the company can do this");
        }
    }
}
