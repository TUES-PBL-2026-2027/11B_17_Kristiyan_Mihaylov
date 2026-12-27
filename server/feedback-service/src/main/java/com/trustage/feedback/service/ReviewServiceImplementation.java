package com.trustage.feedback.service;

import com.trustage.feedback.client.JobClient;
import com.trustage.feedback.client.JobInfo;
import com.trustage.feedback.client.JobStatus;
import com.trustage.feedback.dto.request.CreateReviewRequest;
import com.trustage.feedback.dto.response.CompanyRatingResponse;
import com.trustage.feedback.dto.response.ReviewResponse;
import com.trustage.feedback.entity.Review;
import com.trustage.feedback.exception.JobNotCompletedException;
import com.trustage.feedback.exception.JobNotFoundException;
import com.trustage.feedback.exception.ReviewAlreadyExistsException;
import com.trustage.feedback.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReviewServiceImplementation implements ReviewService{
    private final ReviewRepository reviewRepository;
    private final JobClient jobClient;

    public ReviewServiceImplementation(ReviewRepository reviewRepository, JobClient jobClient) {
        this.reviewRepository = reviewRepository;
        this.jobClient = jobClient;
    }

    @Override
    @Transactional
    public ReviewResponse create(Long clientId, CreateReviewRequest request) {
        JobInfo job = jobClient.findJob(request.jobId())
                .orElseThrow(() -> new JobNotFoundException(request.jobId()));

        if (!job.clientId().equals(clientId)) {
            throw new JobNotFoundException(request.jobId());
        }

        if(job.status()  != JobStatus.COMPLETED) {
            throw new JobNotCompletedException(request.jobId());
        }

        if(reviewRepository.existsByJobId(request.jobId())) {
            throw new ReviewAlreadyExistsException(request.jobId());
        }

        Review review = new Review();
        review.setCompanyId(job.companyId());
        review.setClientId(clientId);
        review.setJobId(request.jobId());
        review.setRating(request.rating());
        review.setComment(request.comment());
        Review saved = this.reviewRepository.save(review);
        return ReviewResponse.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReviewResponse> getByCompanyId(Long companyId) {
        return this.reviewRepository.findAllByCompanyIdOrderByCreatedAtDesc(companyId)
                .stream()
                .map(ReviewResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReviewResponse> getMine(Long clientId) {
        return this.reviewRepository.findAllByClientIdOrderByCreatedAtDesc(clientId)
                .stream()
                .map(ReviewResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CompanyRatingResponse getRating(Long companyId) {
        Double averageRating = this.reviewRepository.findAverageRating(companyId).orElse(null);
        long reviewCount = this.reviewRepository.countByCompanyId(companyId);
        return new CompanyRatingResponse(companyId, averageRating, reviewCount);
    }
}
