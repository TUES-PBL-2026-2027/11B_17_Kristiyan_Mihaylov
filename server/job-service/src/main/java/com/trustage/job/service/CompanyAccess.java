package com.trustage.job.service;

import com.trustage.job.client.CompanyClient;
import com.trustage.job.client.CompanyRole;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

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

    public void requireCanManage(Long userId, Long companyId) {
        if (!canManage(userId, companyId)) {
            throw new AccessDeniedException("Only the owner or a manager of the company can do this");
        }
    }
}
