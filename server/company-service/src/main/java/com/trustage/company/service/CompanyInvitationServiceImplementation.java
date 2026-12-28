package com.trustage.company.service;

import com.trustage.company.client.UserClient;
import com.trustage.company.client.UserInfo;
import com.trustage.company.dto.request.InviteMemberRequest;
import com.trustage.company.dto.response.CompanyMemberResponse;
import com.trustage.company.dto.response.InvitationResponse;
import com.trustage.company.entity.Company;
import com.trustage.company.entity.CompanyInvitation;
import com.trustage.company.entity.CompanyMember;
import com.trustage.company.entity.enums.CompanyRole;
import com.trustage.company.entity.enums.CompanyStatus;
import com.trustage.company.exception.CompanyNotApprovedException;
import com.trustage.company.exception.InvitationAlreadyExistsException;
import com.trustage.company.exception.InvitationNotFoundException;
import com.trustage.company.exception.MemberAlreadyExistsException;
import com.trustage.company.exception.UserNotFoundException;
import com.trustage.company.repository.CompanyInvitationRepository;
import com.trustage.company.repository.CompanyMemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CompanyInvitationServiceImplementation implements CompanyInvitationService {
    private final CompanyInvitationRepository companyInvitationRepository;
    private final CompanyMemberRepository companyMemberRepository;
    private final CompanyAccess companyAccess;
    private final UserClient userClient;

    CompanyInvitationServiceImplementation(CompanyInvitationRepository companyInvitationRepository,
                                           CompanyMemberRepository companyMemberRepository,
                                           CompanyAccess companyAccess,
                                           UserClient userClient) {
        this.companyInvitationRepository = companyInvitationRepository;
        this.companyMemberRepository = companyMemberRepository;
        this.companyAccess = companyAccess;
        this.userClient = userClient;
    }

    @Override
    @Transactional
    public InvitationResponse invite(Long currentUserId, Long companyId, InviteMemberRequest request) {
        Company company = companyAccess.requireCanManage(currentUserId, companyId, request.role()).getCompany();
        requireApproved(company);

        UserInfo user = userClient.findByEmail(request.email())
                .orElseThrow(() -> new UserNotFoundException(request.email()));

        if (companyMemberRepository.existsByCompanyIdAndUserId(companyId, user.id())) {
            throw new MemberAlreadyExistsException(user.id());
        }
        if (companyInvitationRepository.existsByCompanyIdAndUserId(companyId, user.id())) {
            throw new InvitationAlreadyExistsException(user.id());
        }

        CompanyInvitation invitation = new CompanyInvitation();
        invitation.setCompany(company);
        invitation.setUserId(user.id());
        invitation.setRole(request.role());
        invitation.setDisplayName(user.fullName());
        return InvitationResponse.from(companyInvitationRepository.save(invitation));
    }

    @Override
    @Transactional(readOnly = true)
    public List<InvitationResponse> getByCompany(Long currentUserId, Long companyId) {
        companyAccess.requireCanManage(currentUserId, companyId, CompanyRole.WORKER);
        return companyInvitationRepository.findAllByCompanyId(companyId).stream()
                .map(InvitationResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public void withdraw(Long currentUserId, Long companyId, Long invitationId) {
        companyAccess.requireCanManage(currentUserId, companyId, CompanyRole.WORKER);
        CompanyInvitation invitation = companyInvitationRepository.findByIdAndCompanyId(invitationId, companyId)
                .orElseThrow(() -> new InvitationNotFoundException(invitationId));
        companyAccess.requireCanManage(currentUserId, companyId, invitation.getRole());
        companyInvitationRepository.delete(invitation);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InvitationResponse> getMine(Long userId) {
        return companyInvitationRepository.findAllByUserId(userId).stream()
                .map(InvitationResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public CompanyMemberResponse accept(Long userId, Long invitationId) {
        CompanyInvitation invitation = findMine(userId, invitationId);
        requireApproved(invitation.getCompany());

        CompanyMember member = new CompanyMember();
        member.setCompany(invitation.getCompany());
        member.setUserId(userId);
        member.setRole(invitation.getRole());
        member.setDisplayName(invitation.getDisplayName());
        companyInvitationRepository.delete(invitation);
        return CompanyMemberResponse.from(companyMemberRepository.save(member));
    }

    @Override
    @Transactional
    public void decline(Long userId, Long invitationId) {
        companyInvitationRepository.delete(findMine(userId, invitationId));
    }

    private CompanyInvitation findMine(Long userId, Long invitationId) {
        return companyInvitationRepository.findByIdAndUserId(invitationId, userId)
                .orElseThrow(() -> new InvitationNotFoundException(invitationId));
    }

    private void requireApproved(Company company) {
        if (company.getStatus() != CompanyStatus.APPROVED) {
            throw new CompanyNotApprovedException(company.getId());
        }
    }
}
