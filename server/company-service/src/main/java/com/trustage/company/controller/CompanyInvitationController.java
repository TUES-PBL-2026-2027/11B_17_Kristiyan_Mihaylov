package com.trustage.company.controller;

import com.trustage.company.config.CurrentUserId;
import com.trustage.company.dto.request.InviteMemberRequest;
import com.trustage.company.dto.response.CompanyMemberResponse;
import com.trustage.company.dto.response.InvitationResponse;
import com.trustage.company.service.CompanyInvitationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/companies")
public class CompanyInvitationController {
    private final CompanyInvitationService companyInvitationService;

    CompanyInvitationController(CompanyInvitationService companyInvitationService) {
        this.companyInvitationService = companyInvitationService;
    }

    @PostMapping("/{companyId}/invitations")
    public ResponseEntity<InvitationResponse> invite(@CurrentUserId Long userId,
                                                     @PathVariable Long companyId,
                                                     @Valid @RequestBody InviteMemberRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(companyInvitationService.invite(userId, companyId, request));
    }

    @GetMapping("/{companyId}/invitations")
    public ResponseEntity<List<InvitationResponse>> getByCompany(@CurrentUserId Long userId,
                                                                 @PathVariable Long companyId) {
        return ResponseEntity.ok(companyInvitationService.getByCompany(userId, companyId));
    }

    @DeleteMapping("/{companyId}/invitations/{invitationId}")
    public ResponseEntity<Void> withdraw(@CurrentUserId Long userId,
                                         @PathVariable Long companyId,
                                         @PathVariable Long invitationId) {
        companyInvitationService.withdraw(userId, companyId, invitationId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/invitations/my")
    public ResponseEntity<List<InvitationResponse>> getMine(@CurrentUserId Long userId) {
        return ResponseEntity.ok(companyInvitationService.getMine(userId));
    }

    @PostMapping("/invitations/{invitationId}/accept")
    public ResponseEntity<CompanyMemberResponse> accept(@CurrentUserId Long userId,
                                                        @PathVariable Long invitationId) {
        return ResponseEntity.ok(companyInvitationService.accept(userId, invitationId));
    }

    @PostMapping("/invitations/{invitationId}/decline")
    public ResponseEntity<Void> decline(@CurrentUserId Long userId, @PathVariable Long invitationId) {
        companyInvitationService.decline(userId, invitationId);
        return ResponseEntity.noContent().build();
    }
}
