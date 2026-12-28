package com.trustage.company.service;

import com.trustage.company.dto.response.CompanyMemberResponse;
import com.trustage.company.entity.CompanyMember;
import com.trustage.company.exception.MemberNotFoundException;
import com.trustage.company.repository.CompanyMemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CompanyMemberServiceImplementation implements CompanyMemberService {
    private final CompanyMemberRepository companyMemberRepository;
    private final CompanyAccess companyAccess;

    CompanyMemberServiceImplementation(CompanyMemberRepository companyMemberRepository, CompanyAccess companyAccess) {
        this.companyMemberRepository = companyMemberRepository;
        this.companyAccess = companyAccess;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompanyMemberResponse> getMembers(Long currentUserId, Long companyId) {
        companyAccess.requireMember(currentUserId, companyId);
        return companyMemberRepository.findAllByCompanyId(companyId).stream()
                .map(CompanyMemberResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CompanyMemberResponse getMember(Long currentUserId, Long companyId, Long userId) {
        companyAccess.requireMember(currentUserId, companyId);
        return CompanyMemberResponse.from(findMember(companyId, userId));
    }

    @Override
    @Transactional
    public void removeMember(Long currentUserId, Long companyId, Long userId) {
        companyAccess.requireMember(currentUserId, companyId);
        CompanyMember member = findMember(companyId, userId);
        companyAccess.requireCanManage(currentUserId, companyId, member.getRole());
        companyMemberRepository.delete(member);
    }

    private CompanyMember findMember(Long companyId, Long userId) {
        return companyMemberRepository.findByCompanyIdAndUserId(companyId, userId)
                .orElseThrow(() -> new MemberNotFoundException(userId));
    }
}
