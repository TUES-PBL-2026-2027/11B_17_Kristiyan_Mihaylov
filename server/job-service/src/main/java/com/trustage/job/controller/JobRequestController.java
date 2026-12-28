package com.trustage.job.controller;

import com.trustage.job.config.CurrentUserId;
import com.trustage.job.dto.request.CreateJobRequest;
import com.trustage.job.dto.response.AvailableCompanyResponse;
import com.trustage.job.dto.response.JobRequestResponse;
import com.trustage.job.entity.enums.ServiceType;
import com.trustage.job.service.JobRequestService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/job-requests")
public class JobRequestController {
    private final JobRequestService jobRequestService;

    JobRequestController(JobRequestService jobRequestService) {
        this.jobRequestService = jobRequestService;
    }

    @GetMapping("/available-companies")
    public ResponseEntity<List<AvailableCompanyResponse>> getAvailableCompanies(
            @RequestParam ServiceType serviceType,
            @RequestParam(required = false) String city,
            @RequestParam @Future Instant inspectionAt) {
        return ResponseEntity.ok(jobRequestService.getAvailableCompanies(serviceType, city, inspectionAt));
    }

    @PostMapping
    @PreAuthorize("!hasRole('ADMIN')")
    public ResponseEntity<JobRequestResponse> create(@CurrentUserId Long userId,
                                                     @Valid @RequestBody CreateJobRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jobRequestService.create(userId, request));
    }

    @GetMapping("/my")
    public ResponseEntity<List<JobRequestResponse>> getMine(@CurrentUserId Long userId) {
        return ResponseEntity.ok(jobRequestService.getMine(userId));
    }

    @GetMapping("/inspections")
    public ResponseEntity<List<JobRequestResponse>> getMyInspections(@CurrentUserId Long userId) {
        return ResponseEntity.ok(jobRequestService.getMyInspections(userId));
    }

    @GetMapping
    public ResponseEntity<List<JobRequestResponse>> getByCompany(@CurrentUserId Long userId,
                                                                 @RequestParam Long companyId) {
        return ResponseEntity.ok(jobRequestService.getByCompany(userId, companyId));
    }

    @GetMapping("/{jobRequestId}")
    public ResponseEntity<JobRequestResponse> getById(@CurrentUserId Long userId, @PathVariable Long jobRequestId) {
        return ResponseEntity.ok(jobRequestService.getById(userId, jobRequestId));
    }

    @PostMapping("/{jobRequestId}/cancel")
    public ResponseEntity<Void> cancel(@CurrentUserId Long userId, @PathVariable Long jobRequestId) {
        jobRequestService.cancel(userId, jobRequestId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{jobRequestId}/decline")
    public ResponseEntity<Void> decline(@CurrentUserId Long userId, @PathVariable Long jobRequestId) {
        jobRequestService.decline(userId, jobRequestId);
        return ResponseEntity.noContent().build();
    }
}
