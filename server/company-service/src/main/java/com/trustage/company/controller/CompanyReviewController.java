package com.trustage.company.controller;

import com.trustage.company.config.CurrentUserId;
import com.trustage.company.dto.request.RejectCompanyRequest;
import com.trustage.company.dto.response.CompanyResponse;
import com.trustage.company.service.CompanyReviewService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/companies")
public class CompanyReviewController {
    private final CompanyReviewService companyReviewService;

    CompanyReviewController(CompanyReviewService companyReviewService) {
        this.companyReviewService = companyReviewService;
    }

    @GetMapping("/pending")
    public ResponseEntity<List<CompanyResponse>> getPending() {
        return ResponseEntity.ok(companyReviewService.getPending());
    }

    @PostMapping("/{companyId}/approve")
    public ResponseEntity<CompanyResponse> approve(@CurrentUserId Long adminId, @PathVariable Long companyId) {
        return ResponseEntity.ok(companyReviewService.approve(adminId, companyId));
    }

    @PostMapping("/{companyId}/reject")
    public ResponseEntity<CompanyResponse> reject(@CurrentUserId Long adminId,
                                                  @PathVariable Long companyId,
                                                  @Valid @RequestBody RejectCompanyRequest request) {
        return ResponseEntity.ok(companyReviewService.reject(adminId, companyId, request));
    }
}
