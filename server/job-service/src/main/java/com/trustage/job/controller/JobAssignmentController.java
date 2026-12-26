package com.trustage.job.controller;

import com.trustage.job.config.CurrentUserId;
import com.trustage.job.dto.request.AssignWorkerRequest;
import com.trustage.job.dto.response.JobAssignmentResponse;
import com.trustage.job.dto.response.JobResponse;
import com.trustage.job.service.JobAssignmentService;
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
@RequestMapping("/api/v1/jobs")
public class JobAssignmentController {
    private final JobAssignmentService jobAssignmentService;

    JobAssignmentController(JobAssignmentService jobAssignmentService) {
        this.jobAssignmentService = jobAssignmentService;
    }

    @GetMapping("/assigned")
    public ResponseEntity<List<JobResponse>> getMyJobs(@CurrentUserId Long userId) {
        return ResponseEntity.ok(jobAssignmentService.getMyJobs(userId));
    }

    @GetMapping("/{jobId}/workers")
    public ResponseEntity<List<JobAssignmentResponse>> getByJob(@CurrentUserId Long userId,
                                                                @PathVariable Long jobId) {
        return ResponseEntity.ok(jobAssignmentService.getByJob(userId, jobId));
    }

    @PostMapping("/{jobId}/workers")
    public ResponseEntity<JobAssignmentResponse> assign(@CurrentUserId Long userId,
                                                        @PathVariable Long jobId,
                                                        @Valid @RequestBody AssignWorkerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jobAssignmentService.assign(userId, jobId, request));
    }

    @DeleteMapping("/{jobId}/workers/{workerId}")
    public ResponseEntity<Void> remove(@CurrentUserId Long userId,
                                       @PathVariable Long jobId,
                                       @PathVariable Long workerId) {
        jobAssignmentService.remove(userId, jobId, workerId);
        return ResponseEntity.noContent().build();
    }
}
