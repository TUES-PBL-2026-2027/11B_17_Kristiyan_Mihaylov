package com.trustage.feedback.service;

import com.trustage.feedback.dto.request.CreateReviewRequest;
import com.trustage.feedback.dto.response.CompanyRatingResponse;
import com.trustage.feedback.dto.response.ReviewResponse;

import java.util.List;

public interface ReviewService {
    ReviewResponse create(Long clientId, CreateReviewRequest request);

    List<ReviewResponse> getByCompanyId(Long companyId);

    List<ReviewResponse> getMine(Long clientId);

    CompanyRatingResponse getRating(Long companyId);
}
