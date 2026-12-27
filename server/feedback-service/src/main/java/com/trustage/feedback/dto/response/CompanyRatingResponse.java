package com.trustage.feedback.dto.response;

public record CompanyRatingResponse(Long companyId, Double averageRating, long reviewCount) {
}
