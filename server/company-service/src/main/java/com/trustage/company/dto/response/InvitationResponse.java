package com.trustage.company.dto.response;

import com.trustage.company.entity.CompanyInvitation;
import com.trustage.company.entity.enums.CompanyRole;

import java.time.Instant;

public record InvitationResponse(Long id,
                                 Long companyId,
                                 String companyName,
                                 CompanyRole role,
                                 String displayName,
                                 Instant createdAt) {

    public static InvitationResponse from(CompanyInvitation invitation) {
        return new InvitationResponse(
                invitation.getId(),
                invitation.getCompany().getId(),
                invitation.getCompany().getCompanyName(),
                invitation.getRole(),
                invitation.getDisplayName(),
                invitation.getCreatedAt()
        );
    }
}
