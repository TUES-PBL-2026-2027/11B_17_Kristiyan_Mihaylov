package com.trustage.job.controller;

import com.trustage.job.config.CurrentUserId;
import com.trustage.job.dto.request.CreateJobUpdateRequest;
import com.trustage.job.dto.response.JobUpdateResponse;
import com.trustage.job.service.JobUpdateService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/jobs/{jobId}/updates")
public class JobUpdateController {
    private final JobUpdateService jobUpdateService;

    JobUpdateController(JobUpdateService jobUpdateService) {
        this.jobUpdateService = jobUpdateService;
    }

    @PostMapping
    public ResponseEntity<JobUpdateResponse> create(@CurrentUserId Long userId,
                                                    @PathVariable Long jobId,
                                                    @Valid @RequestBody CreateJobUpdateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jobUpdateService.create(userId, jobId, request));
    }

    @GetMapping
    public ResponseEntity<List<JobUpdateResponse>> getByJob(@CurrentUserId Long userId, @PathVariable Long jobId) {
        return ResponseEntity.ok(jobUpdateService.getByJob(userId, jobId));
    }
}
