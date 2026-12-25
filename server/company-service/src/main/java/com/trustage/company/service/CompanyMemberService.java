package com.trustage.company.service;

import com.trustage.company.dto.request.AddMemberRequest;
import com.trustage.company.dto.response.CompanyMemberResponse;

import java.util.List;

public interface CompanyMemberService {
    CompanyMemberResponse addMember(Long currentUserId, Long companyId, AddMemberRequest request);

    List<CompanyMemberResponse> getMembers(Long currentUserId, Long companyId);

    CompanyMemberResponse getMember(Long currentUserId, Long companyId, Long userId);

    void removeMember(Long currentUserId, Long companyId, Long userId);
}
