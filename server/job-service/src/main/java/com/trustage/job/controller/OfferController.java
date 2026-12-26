package com.trustage.job.controller;

import com.trustage.job.config.CurrentUserId;
import com.trustage.job.dto.request.CreateOfferRequest;
import com.trustage.job.dto.response.JobResponse;
import com.trustage.job.dto.response.OfferResponse;
import com.trustage.job.service.OfferService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class OfferController {
    private final OfferService offerService;

    OfferController(OfferService offerService) {
        this.offerService = offerService;
    }

    @PostMapping("/job-requests/{jobRequestId}/offers")
    public ResponseEntity<OfferResponse> create(@CurrentUserId Long userId,
                                                @PathVariable Long jobRequestId,
                                                @Valid @RequestBody CreateOfferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(offerService.create(userId, jobRequestId, request));
    }

    @GetMapping("/job-requests/{jobRequestId}/offers")
    public ResponseEntity<List<OfferResponse>> getByJobRequest(@CurrentUserId Long userId,
                                                               @PathVariable Long jobRequestId) {
        return ResponseEntity.ok(offerService.getByJobRequest(userId, jobRequestId));
    }

    @GetMapping("/offers")
    public ResponseEntity<List<OfferResponse>> getByCompany(@CurrentUserId Long userId,
                                                            @RequestParam Long companyId) {
        return ResponseEntity.ok(offerService.getByCompany(userId, companyId));
    }

    @PostMapping("/offers/{offerId}/accept")
    public ResponseEntity<JobResponse> accept(@CurrentUserId Long userId, @PathVariable Long offerId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(offerService.acceptOffer(userId, offerId));
    }

    @PostMapping("/offers/{offerId}/reject")
    public ResponseEntity<OfferResponse> reject(@CurrentUserId Long userId, @PathVariable Long offerId) {
        return ResponseEntity.ok(offerService.rejectOffer(userId, offerId));
    }
}
