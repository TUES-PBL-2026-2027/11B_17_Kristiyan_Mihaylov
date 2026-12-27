package com.trustage.feedback.dto.response;

import com.trustage.feedback.entity.Review;

import java.time.Instant;

public record ReviewResponse(Long id,
                             Long jobId,
                             Long companyId,
                             Long clientId,
                             Integer rating,
                             String comment,
                             Instant createdAt) {

    public static ReviewResponse from(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getJobId(),
                review.getCompanyId(),
                review.getClientId(),
                review.getRating(),
                review.getComment(),
                review.getCreatedAt()
        );
    }
}
