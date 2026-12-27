package com.trustage.company.service;

import com.trustage.company.client.UserClient;
import com.trustage.company.client.UserInfo;
import com.trustage.company.dto.request.AddMemberRequest;
import com.trustage.company.dto.response.CompanyMemberResponse;
import com.trustage.company.entity.Company;
import com.trustage.company.entity.CompanyMember;
import com.trustage.company.entity.enums.CompanyRole;
import com.trustage.company.entity.enums.CompanyStatus;
import com.trustage.company.exception.CompanyNotApprovedException;
import com.trustage.company.exception.MemberAlreadyExistsException;
import com.trustage.company.exception.MemberNotFoundException;
import com.trustage.company.exception.UserNotFoundException;
import com.trustage.company.repository.CompanyMemberRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CompanyMemberServiceImplementation implements CompanyMemberService {
    private final CompanyMemberRepository companyMemberRepository;
    private final UserClient userClient;

    CompanyMemberServiceImplementation(CompanyMemberRepository companyMemberRepository, UserClient userClient) {
        this.companyMemberRepository = companyMemberRepository;
        this.userClient = userClient;
    }

    @Override
    @Transactional
    public CompanyMemberResponse addMember(Long currentUserId, Long companyId, AddMemberRequest request) {
        CompanyMember actor = requireMember(currentUserId, companyId);
        requireCanManage(actor.getRole(), request.role());

        Company company = actor.getCompany();
        if (company.getStatus() != CompanyStatus.APPROVED) {
            throw new CompanyNotApprovedException(companyId);
        }

        UserInfo user = userClient.findByEmail(request.email())
                .orElseThrow(() -> new UserNotFoundException(request.email()));

        if (companyMemberRepository.existsByCompanyIdAndUserId(companyId, user.id())) {
            throw new MemberAlreadyExistsException(user.id());
        }

        CompanyMember member = new CompanyMember();
        member.setCompany(company);
        member.setUserId(user.id());
        member.setRole(request.role());
        member.setDisplayName(user.fullName());
        return CompanyMemberResponse.from(companyMemberRepository.save(member));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompanyMemberResponse> getMembers(Long currentUserId, Long companyId) {
        requireMember(currentUserId, companyId);
        return companyMemberRepository.findAllByCompanyId(companyId).stream()
                .map(CompanyMemberResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CompanyMemberResponse getMember(Long currentUserId, Long companyId, Long userId) {
        requireMember(currentUserId, companyId);
        return CompanyMemberResponse.from(findMember(companyId, userId));
    }

    @Override
    @Transactional
    public void removeMember(Long currentUserId, Long companyId, Long userId) {
        CompanyMember actor = requireMember(currentUserId, companyId);
        CompanyMember member = findMember(companyId, userId);
        requireCanManage(actor.getRole(), member.getRole());
        companyMemberRepository.delete(member);
    }

    private CompanyMember requireMember(Long userId, Long companyId) {
        return companyMemberRepository.findByCompanyIdAndUserId(companyId, userId)
                .orElseThrow(() -> new AccessDeniedException("You are not a member of this company"));
    }

    private CompanyMember findMember(Long companyId, Long userId) {
        return companyMemberRepository.findByCompanyIdAndUserId(companyId, userId)
                .orElseThrow(() -> new MemberNotFoundException(userId));
    }

    private void requireCanManage(CompanyRole actor, CompanyRole target) {
        boolean allowed = switch (actor) {
            case OWNER -> target != CompanyRole.OWNER;
            case MANAGER -> target == CompanyRole.WORKER;
            case WORKER -> false;
        };
        if (!allowed) {
            throw new AccessDeniedException("Your role cannot manage a member with role " + target);
        }
    }
}
