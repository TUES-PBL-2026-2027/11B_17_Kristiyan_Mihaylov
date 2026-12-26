package com.trustage.job.service;

import com.trustage.job.dto.request.CreateOfferRequest;
import com.trustage.job.dto.response.JobResponse;
import com.trustage.job.dto.response.OfferResponse;

import java.util.List;

public interface OfferService {
    OfferResponse create(Long userId, Long jobRequestId, CreateOfferRequest request);

    List<OfferResponse> getByCompany(Long userId, Long companyId);

    List<OfferResponse> getByJobRequest(Long clientId, Long jobRequestId);

    JobResponse acceptOffer(Long clientId, Long offerId);

    OfferResponse rejectOffer(Long clientId, Long offerId);
}
