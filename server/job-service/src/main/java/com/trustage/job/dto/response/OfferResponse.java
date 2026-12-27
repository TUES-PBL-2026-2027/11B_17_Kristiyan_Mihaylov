package com.trustage.job.dto.response;

import com.trustage.job.entity.Offer;
import com.trustage.job.entity.enums.OfferStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record OfferResponse(Long id,
                            Long jobRequestId,
                            Long companyId,
                            BigDecimal price,
                            String description,
                            LocalDate deadline,
                            Integer updateIntervalDays,
                            OfferStatus status,
                            Instant createdAt) {

    public static OfferResponse from(Offer offer) {
        return new OfferResponse(
                offer.getId(),
                offer.getJobRequest().getId(),
                offer.getCompanyId(),
                offer.getPrice(),
                offer.getDescription(),
                offer.getDeadline(),
                offer.getUpdateIntervalDays(),
                offer.getOfferStatus(),
                offer.getCreatedAt()
        );
    }
}
