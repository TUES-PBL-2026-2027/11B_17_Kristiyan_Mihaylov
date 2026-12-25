package com.trustage.company.controller;

import com.trustage.company.config.CurrentUserId;
import com.trustage.company.dto.request.AddMemberRequest;
import com.trustage.company.dto.response.CompanyMemberResponse;
import com.trustage.company.service.CompanyMemberService;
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
@RequestMapping("/api/v1/companies/{companyId}/members")
public class CompanyMemberController {
    private final CompanyMemberService companyMemberService;

    CompanyMemberController(CompanyMemberService companyMemberService) {
        this.companyMemberService = companyMemberService;
    }

    @PostMapping
    public ResponseEntity<CompanyMemberResponse> addMember(@CurrentUserId Long currentUserId,
                                                           @PathVariable Long companyId,
                                                           @Valid @RequestBody AddMemberRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(companyMemberService.addMember(currentUserId, companyId, request));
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
