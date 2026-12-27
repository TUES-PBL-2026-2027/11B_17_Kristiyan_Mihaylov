package com.trustage.job.controller;

import com.trustage.job.config.CurrentUserId;
import com.trustage.job.dto.request.UpdateJobStatusRequest;
import com.trustage.job.dto.response.JobResponse;
import com.trustage.job.dto.response.UpdateStatsResponse;
import com.trustage.job.service.JobService;
import com.trustage.job.service.JobUpdateService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/jobs")
public class JobController {
    private final JobService jobService;
    private final JobUpdateService jobUpdateService;

    JobController(JobService jobService, JobUpdateService jobUpdateService) {
        this.jobService = jobService;
        this.jobUpdateService = jobUpdateService;
    }

    @GetMapping("/my")
    public ResponseEntity<List<JobResponse>> getMine(@CurrentUserId Long userId) {
        return ResponseEntity.ok(jobService.getMine(userId));
    }

    @GetMapping
    public ResponseEntity<List<JobResponse>> getByCompany(@CurrentUserId Long userId, @RequestParam Long companyId) {
        return ResponseEntity.ok(jobService.getByCompany(userId, companyId));
    }

    @GetMapping("/update-stats")
    public ResponseEntity<UpdateStatsResponse> getUpdateStats(@RequestParam Long companyId) {
        return ResponseEntity.ok(jobUpdateService.getStats(companyId));
    }

    @GetMapping("/{jobId}")
    public ResponseEntity<JobResponse> getById(@CurrentUserId Long userId, @PathVariable Long jobId) {
        return ResponseEntity.ok(jobService.getById(userId, jobId));
    }

    @PatchMapping("/{jobId}/status")
    public ResponseEntity<JobResponse> updateStatus(@CurrentUserId Long userId,
                                                    @PathVariable Long jobId,
                                                    @Valid @RequestBody UpdateJobStatusRequest request) {
        return ResponseEntity.ok(jobService.updateStatus(userId, jobId, request));
    }
}
