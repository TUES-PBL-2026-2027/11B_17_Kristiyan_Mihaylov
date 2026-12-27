package com.trustage.feedback.controller;

import com.trustage.feedback.config.CurrentUserId;
import com.trustage.feedback.dto.request.CreateReviewRequest;
import com.trustage.feedback.dto.response.CompanyRatingResponse;
import com.trustage.feedback.dto.response.ReviewResponse;
import com.trustage.feedback.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reviews")
public class ReviewController {
    private final ReviewService reviewService;

    ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping
    public ResponseEntity<ReviewResponse> create(@CurrentUserId Long userId,
                                                 @Valid @RequestBody CreateReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.create(userId, request));
    }

    @GetMapping
    public ResponseEntity<List<ReviewResponse>> getByCompanyId(@RequestParam Long companyId) {
        return ResponseEntity.ok(reviewService.getByCompanyId(companyId));
    }

    @GetMapping("/my")
    public ResponseEntity<List<ReviewResponse>> getMine(@CurrentUserId Long userId) {
        return ResponseEntity.ok(reviewService.getMine(userId));
    }

    @GetMapping("/rating")
    public ResponseEntity<CompanyRatingResponse> getRating(@RequestParam Long companyId) {
        return ResponseEntity.ok(reviewService.getRating(companyId));
    }
}
