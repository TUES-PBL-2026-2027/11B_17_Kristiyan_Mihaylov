package com.trustage.company.controller;

import com.trustage.company.config.CurrentUserId;
import com.trustage.company.dto.request.CreateCompanyRequest;
import com.trustage.company.dto.request.UpdateCompanyRequest;
import com.trustage.company.dto.response.CompanyResponse;
import com.trustage.company.entity.enums.ServiceType;
import com.trustage.company.service.CompanyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/companies")
public class CompanyController {
    private final CompanyService companyService;

    CompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    @PostMapping
    @PreAuthorize("!hasRole('ADMIN')")
    public ResponseEntity<CompanyResponse> create(@CurrentUserId Long userId,
                                                  @Valid @RequestBody CreateCompanyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(companyService.create(userId, request));
    }

    @GetMapping
    public ResponseEntity<List<CompanyResponse>> search(@RequestParam(required = false) String name,
                                                        @RequestParam(required = false) ServiceType serviceType) {
        return ResponseEntity.ok(companyService.search(name, serviceType));
    }

    @GetMapping("/my")
    public ResponseEntity<List<CompanyResponse>> getMine(@CurrentUserId Long userId) {
        return ResponseEntity.ok(companyService.getMine(userId));
    }

    @GetMapping("/{companyId}")
    public ResponseEntity<CompanyResponse> getById(@CurrentUserId Long userId, @PathVariable Long companyId) {
        return ResponseEntity.ok(companyService.getById(userId, companyId));
    }

    @PutMapping("/{companyId}")
    public ResponseEntity<CompanyResponse> update(@CurrentUserId Long userId,
                                                  @PathVariable Long companyId,
                                                  @Valid @RequestBody UpdateCompanyRequest request) {
        return ResponseEntity.ok(companyService.update(userId, companyId, request));
    }
}
