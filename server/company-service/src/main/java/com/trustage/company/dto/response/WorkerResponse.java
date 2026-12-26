package com.trustage.company.dto.response;

import com.trustage.company.entity.CompanyMember;

public record WorkerResponse(Long userId, String displayName) {

    public static WorkerResponse from(CompanyMember member) {
        return new WorkerResponse(member.getUserId(), member.getDisplayName());
    }
}
