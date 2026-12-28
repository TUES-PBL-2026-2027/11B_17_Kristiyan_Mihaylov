package com.trustage.company.service;

import com.trustage.company.dto.request.InviteMemberRequest;
import com.trustage.company.dto.response.CompanyMemberResponse;
import com.trustage.company.dto.response.InvitationResponse;

import java.util.List;

public interface CompanyInvitationService {
    InvitationResponse invite(Long currentUserId, Long companyId, InviteMemberRequest request);

    List<InvitationResponse> getByCompany(Long currentUserId, Long companyId);

    void withdraw(Long currentUserId, Long companyId, Long invitationId);

    List<InvitationResponse> getMine(Long userId);

    CompanyMemberResponse accept(Long userId, Long invitationId);

    void decline(Long userId, Long invitationId);
}
