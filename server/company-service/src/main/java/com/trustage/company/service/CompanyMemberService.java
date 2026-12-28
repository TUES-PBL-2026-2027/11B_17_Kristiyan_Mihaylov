package com.trustage.company.service;

import com.trustage.company.dto.response.CompanyMemberResponse;

import java.util.List;

public interface CompanyMemberService {
    List<CompanyMemberResponse> getMembers(Long currentUserId, Long companyId);

    CompanyMemberResponse getMember(Long currentUserId, Long companyId, Long userId);

    void removeMember(Long currentUserId, Long companyId, Long userId);
}
