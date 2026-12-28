package com.trustage.company.service;

import com.trustage.company.entity.CompanyMember;
import com.trustage.company.entity.enums.CompanyRole;
import com.trustage.company.repository.CompanyMemberRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

@Component
public class CompanyAccess {
    private final CompanyMemberRepository companyMemberRepository;

    CompanyAccess(CompanyMemberRepository companyMemberRepository) {
        this.companyMemberRepository = companyMemberRepository;
    }

    public CompanyMember requireMember(Long userId, Long companyId) {
        return companyMemberRepository.findByCompanyIdAndUserId(companyId, userId)
                .orElseThrow(() -> new AccessDeniedException("You are not a member of this company"));
    }

    public CompanyMember requireCanManage(Long userId, Long companyId, CompanyRole target) {
        CompanyMember actor = requireMember(userId, companyId);
        boolean allowed = switch (actor.getRole()) {
            case OWNER -> target != CompanyRole.OWNER;
            case MANAGER -> target == CompanyRole.WORKER;
            case WORKER -> false;
        };
        if (!allowed) {
            throw new AccessDeniedException("Your role cannot manage a member with role " + target);
        }
        return actor;
    }
}
