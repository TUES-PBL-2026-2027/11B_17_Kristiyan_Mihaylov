package com.trustage.job.controller;

import com.trustage.job.config.CurrentUserId;
import com.trustage.job.dto.request.CreateJobUpdateRequest;
import com.trustage.job.dto.response.JobUpdateResponse;
import com.trustage.job.service.JobUpdateService;
import com.trustage.job.storage.PhotoFile;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/jobs/{jobId}/updates")
public class JobUpdateController {
    private final JobUpdateService jobUpdateService;

    JobUpdateController(JobUpdateService jobUpdateService) {
        this.jobUpdateService = jobUpdateService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<JobUpdateResponse> create(@CurrentUserId Long userId,
                                                    @PathVariable Long jobId,
                                                    @Valid @ModelAttribute CreateJobUpdateRequest request,
                                                    @RequestParam(required = false) List<MultipartFile> photos) {
        List<MultipartFile> files = photos == null ? List.of() : photos;
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(jobUpdateService.create(userId, jobId, request, files));
    }

    @GetMapping
    public ResponseEntity<List<JobUpdateResponse>> getByJob(@CurrentUserId Long userId, @PathVariable Long jobId) {
        return ResponseEntity.ok(jobUpdateService.getByJob(userId, jobId));
    }

    @GetMapping("/photos/{photoId}")
    public ResponseEntity<Resource> getPhoto(@CurrentUserId Long userId,
                                             @PathVariable Long jobId,
                                             @PathVariable Long photoId) {
        PhotoFile photo = jobUpdateService.getPhoto(userId, jobId, photoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.contentType()))
                .body(photo.content());
    }
}
