package com.trustage.company.dto.response;

import com.trustage.company.entity.CompanyMember;
import com.trustage.company.entity.enums.CompanyRole;

import java.time.Instant;

public record CompanyMemberResponse(Long id,
                                    Long companyId,
                                    Long userId,
                                    CompanyRole role,
                                    Instant createdAt) {

    public static CompanyMemberResponse from(CompanyMember member) {
        return new CompanyMemberResponse(
                member.getId(),
                member.getCompany().getId(),
                member.getUserId(),
                member.getRole(),
                member.getCreatedAt()
        );
    }
}
