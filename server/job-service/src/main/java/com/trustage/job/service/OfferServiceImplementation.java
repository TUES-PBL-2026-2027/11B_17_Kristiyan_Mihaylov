package com.trustage.job.service;

import com.trustage.job.client.CompanyClient;
import com.trustage.job.client.CompanyStatus;
import com.trustage.job.dto.request.CreateOfferRequest;
import com.trustage.job.dto.response.JobResponse;
import com.trustage.job.dto.response.OfferResponse;
import com.trustage.job.entity.Job;
import com.trustage.job.entity.JobAssignment;
import com.trustage.job.entity.JobRequest;
import com.trustage.job.entity.Offer;
import com.trustage.job.entity.enums.JobRequestStatus;
import com.trustage.job.entity.enums.OfferStatus;
import com.trustage.job.event.JobEventPublisher;
import com.trustage.job.event.JobEventType;
import com.trustage.job.exception.InspectionNotCompletedException;
import com.trustage.job.exception.JobRequestNotFoundException;
import com.trustage.job.exception.JobRequestNotOpenException;
import com.trustage.job.exception.OfferAlreadyExistsException;
import com.trustage.job.exception.OfferNotFoundException;
import com.trustage.job.exception.OfferNotPendingException;
import com.trustage.job.repository.JobAssignmentRepository;
import com.trustage.job.repository.JobRepository;
import com.trustage.job.repository.JobRequestRepository;
import com.trustage.job.repository.OfferRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class OfferServiceImplementation implements OfferService {
    private final OfferRepository offerRepository;
    private final JobRequestRepository jobRequestRepository;
    private final JobRepository jobRepository;
    private final CompanyClient companyClient;
    private final CompanyAccess companyAccess;
    private final JobAssignmentRepository jobAssignmentRepository;
    private final JobEventPublisher jobEventPublisher;

    OfferServiceImplementation(OfferRepository offerRepository,
                               JobRequestRepository jobRequestRepository,
                               JobRepository jobRepository,
                               CompanyClient companyClient,
                               CompanyAccess companyAccess,
                               JobAssignmentRepository jobAssignmentRepository,
                               JobEventPublisher jobEventPublisher) {
        this.offerRepository = offerRepository;
        this.jobRequestRepository = jobRequestRepository;
        this.jobRepository = jobRepository;
        this.companyClient = companyClient;
        this.companyAccess = companyAccess;
        this.jobAssignmentRepository = jobAssignmentRepository;
        this.jobEventPublisher = jobEventPublisher;
    }

    @Override
    @Transactional
    public OfferResponse create(Long userId, Long jobRequestId, CreateOfferRequest request) {
        JobRequest jobRequest = jobRequestRepository.findById(jobRequestId)
                .orElseThrow(() -> new JobRequestNotFoundException(jobRequestId));

        companyAccess.requireCanManage(userId, jobRequest.getCompanyId());
        requireApproved(jobRequest.getCompanyId());

        if (jobRequest.getJobRequestStatus() != JobRequestStatus.OPEN) {
            throw new JobRequestNotOpenException(jobRequestId);
        }

        if (jobRequest.getInspectionAt().isAfter(Instant.now())) {
            throw new InspectionNotCompletedException(jobRequestId);
        }

        if (offerRepository.existsByJobRequestId(jobRequestId)) {
            throw new OfferAlreadyExistsException(jobRequestId);
        }

        Offer offer = new Offer();
        offer.setJobRequest(jobRequest);
        offer.setCompanyId(jobRequest.getCompanyId());
        offer.setCreatedBy(userId);
        offer.setPrice(request.price());
        offer.setDescription(request.description());
        offer.setDeadline(request.deadline());
        offer.setUpdateIntervalDays(request.updateIntervalDays());
        Offer saved = offerRepository.save(offer);
        jobEventPublisher.publish(JobEventType.OFFER_CREATED, jobRequest);
        return OfferResponse.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OfferResponse> getByCompany(Long userId, Long companyId) {
        companyAccess.requireCanManage(userId, companyId);
        return offerRepository.findAllByCompanyId(companyId)
                .stream()
                .map(OfferResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OfferResponse> getByJobRequest(Long clientId, Long jobRequestId) {
        jobRequestRepository.findById(jobRequestId)
                .filter(jobRequest -> jobRequest.getClientId().equals(clientId))
                .orElseThrow(() -> new JobRequestNotFoundException(jobRequestId));

        return offerRepository.findAllByJobRequestId(jobRequestId)
                .stream()
                .map(OfferResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public OfferResponse rejectOffer(Long clientId, Long offerId) {
        Offer offer = findPendingOffer(clientId, offerId);
        offer.setOfferStatus(OfferStatus.REJECTED);
        offer.getJobRequest().setJobRequestStatus(JobRequestStatus.CANCELLED);
        jobEventPublisher.publish(JobEventType.OFFER_REJECTED, offer.getJobRequest());
        return OfferResponse.from(offer);
    }

    @Override
    @Transactional
    public JobResponse acceptOffer(Long clientId, Long offerId) {
        Offer offer = findPendingOffer(clientId, offerId);

        if (offer.getJobRequest().getJobRequestStatus() != JobRequestStatus.OPEN) {
            throw new JobRequestNotOpenException(offer.getJobRequest().getId());
        }

        offer.setOfferStatus(OfferStatus.ACCEPTED);
        offer.getJobRequest().setJobRequestStatus(JobRequestStatus.ACCEPTED);
        Job job = new Job();
        job.setOffer(offer);
        job.setClientId(clientId);
        job.setCompanyId(offer.getCompanyId());
        Job savedJob = jobRepository.save(job);
        assignInspectionWorker(savedJob, offer);
        jobEventPublisher.publish(JobEventType.OFFER_ACCEPTED, savedJob, offer.getJobRequest().getWorkerId());
        return JobResponse.from(savedJob);
    }

    private void assignInspectionWorker(Job job, Offer offer) {
        Long workerId = offer.getJobRequest().getWorkerId();
        boolean stillInCompany = companyClient.findWorkers(offer.getCompanyId())
                .stream()
                .flatMap(company -> company.workers().stream())
                .anyMatch(worker -> worker.userId().equals(workerId));

        if (!stillInCompany) {
            return;
        }

        JobAssignment assignment = new JobAssignment();
        assignment.setJob(job);
        assignment.setWorkerId(workerId);
        assignment.setAssignedBy(offer.getCreatedBy());
        jobAssignmentRepository.save(assignment);
    }

    private Offer findPendingOffer(Long clientId, Long offerId) {
        Offer offer = offerRepository.findById(offerId)
                .filter(found -> found.getJobRequest().getClientId().equals(clientId))
                .orElseThrow(() -> new OfferNotFoundException(offerId));

        if (offer.getOfferStatus() != OfferStatus.PENDING) {
            throw new OfferNotPendingException(offerId);
        }

        return offer;
    }

    private void requireApproved(Long companyId) {
        companyClient.findCompany(companyId)
                .filter(company -> company.status() == CompanyStatus.APPROVED)
                .orElseThrow(() -> new AccessDeniedException("The company is not approved"));
    }
}
