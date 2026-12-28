package com.trustage.company.controller;

import com.trustage.company.config.CurrentUserId;
import com.trustage.company.dto.response.CompanyMemberResponse;
import com.trustage.company.service.CompanyMemberService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/companies/{companyId}/members")
public class CompanyMemberController {
    private final CompanyMemberService companyMemberService;

    CompanyMemberController(CompanyMemberService companyMemberService) {
        this.companyMemberService = companyMemberService;
    }

    @GetMapping
    public ResponseEntity<List<CompanyMemberResponse>> getMembers(@CurrentUserId Long currentUserId,
                                                                  @PathVariable Long companyId) {
        return ResponseEntity.ok(companyMemberService.getMembers(currentUserId, companyId));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<CompanyMemberResponse> getMember(@CurrentUserId Long currentUserId,
                                                           @PathVariable Long companyId,
                                                           @PathVariable Long userId) {
        return ResponseEntity.ok(companyMemberService.getMember(currentUserId, companyId, userId));
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> removeMember(@CurrentUserId Long currentUserId,
                                             @PathVariable Long companyId,
                                             @PathVariable Long userId) {
        companyMemberService.removeMember(currentUserId, companyId, userId);
        return ResponseEntity.noContent().build();
    }
}
