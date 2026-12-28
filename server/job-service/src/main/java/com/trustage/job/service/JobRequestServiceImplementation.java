package com.trustage.job.service;

import com.trustage.job.client.CompanyClient;
import com.trustage.job.client.CompanyWorkers;
import com.trustage.job.client.UserClient;
import com.trustage.job.client.UserInfo;
import com.trustage.job.dto.request.CreateJobRequest;
import com.trustage.job.dto.response.AvailableCompanyResponse;
import com.trustage.job.dto.response.JobRequestResponse;
import com.trustage.job.entity.JobRequest;
import com.trustage.job.entity.enums.JobRequestStatus;
import com.trustage.job.entity.enums.OfferStatus;
import com.trustage.job.entity.enums.ServiceType;
import com.trustage.job.event.JobEventPublisher;
import com.trustage.job.event.JobEventType;
import com.trustage.job.exception.CompanyNotFoundException;
import com.trustage.job.exception.JobRequestNotFoundException;
import com.trustage.job.exception.JobRequestNotOpenException;
import com.trustage.job.exception.WorkerNotAvailableException;
import com.trustage.job.repository.JobRequestRepository;
import com.trustage.job.repository.OfferRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

@Service
public class JobRequestServiceImplementation implements JobRequestService {
    private static final Duration INSPECTION_DURATION = Duration.ofHours(2);

    private final JobRequestRepository jobRequestRepository;
    private final OfferRepository offerRepository;
    private final CompanyClient companyClient;
    private final UserClient userClient;
    private final CompanyAccess companyAccess;
    private final JobEventPublisher jobEventPublisher;

    JobRequestServiceImplementation(JobRequestRepository jobRequestRepository,
                                    OfferRepository offerRepository,
                                    CompanyClient companyClient,
                                    UserClient userClient,
                                    CompanyAccess companyAccess,
                                    JobEventPublisher jobEventPublisher) {
        this.jobRequestRepository = jobRequestRepository;
        this.offerRepository = offerRepository;
        this.companyClient = companyClient;
        this.userClient = userClient;
        this.companyAccess = companyAccess;
        this.jobEventPublisher = jobEventPublisher;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AvailableCompanyResponse> getAvailableCompanies(ServiceType serviceType,
                                                                String city,
                                                                Instant inspectionAt) {
        Set<Long> busyWorkers = findBusyWorkers(inspectionAt);

        return companyClient.searchWorkers(serviceType, city)
                .stream()
                .map(company -> AvailableCompanyResponse.from(company, company.workers()
                        .stream()
                        .filter(worker -> !busyWorkers.contains(worker.userId()))
                        .toList()))
                .filter(company -> !company.availableWorkers().isEmpty())
                .toList();
    }

    @Override
    @Transactional
    public JobRequestResponse create(Long clientId, CreateJobRequest request) {
        CompanyWorkers company = companyClient.findWorkers(request.companyId())
                .orElseThrow(() -> new CompanyNotFoundException(request.companyId()));

        if (companyAccess.isMember(clientId, request.companyId())) {
            throw new AccessDeniedException("You cannot book an inspection at your own company");
        }

        boolean worksInCompany = company.workers()
                .stream()
                .anyMatch(worker -> worker.userId().equals(request.workerId()));

        if (!worksInCompany || findBusyWorkers(request.inspectionAt()).contains(request.workerId())) {
            throw new WorkerNotAvailableException(request.workerId());
        }

        UserInfo client = userClient.getCurrentUser();

        JobRequest jobRequest = new JobRequest();
        jobRequest.setClientId(clientId);
        jobRequest.setClientName(client.fullName());
        jobRequest.setClientPhone(client.phoneNumber());
        jobRequest.setCompanyId(request.companyId());
        jobRequest.setWorkerId(request.workerId());
        jobRequest.setInspectionAt(request.inspectionAt());
        jobRequest.setTitle(request.title());
        jobRequest.setDescription(request.description());
        jobRequest.setAddress(request.address());
        jobRequest.setCity(request.city());
        jobRequest.setDesiredDeadline(request.desiredDeadline());
        jobRequest.setServiceType(company.serviceType());
        JobRequest saved = jobRequestRepository.save(jobRequest);
        jobEventPublisher.publish(JobEventType.REQUEST_CREATED, saved);
        return JobRequestResponse.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobRequestResponse> getMine(Long clientId) {
        return jobRequestRepository.findAllByClientIdOrderByCreatedAtDesc(clientId)
                .stream()
                .map(JobRequestResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobRequestResponse> getByCompany(Long userId, Long companyId) {
        companyAccess.requireCanManage(userId, companyId);
        return jobRequestRepository.findAllByCompanyIdOrderByInspectionAtDesc(companyId)
                .stream()
                .map(JobRequestResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobRequestResponse> getMyInspections(Long workerId) {
        List<JobRequest> inspections = jobRequestRepository.findAllByWorkerIdOrderByInspectionAtDesc(workerId);
        Set<Long> companies = companyAccess.findCompaniesOfMember(
                workerId, inspections.stream().map(JobRequest::getCompanyId));

        return inspections.stream()
                .filter(inspection -> companies.contains(inspection.getCompanyId()))
                .map(JobRequestResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public JobRequestResponse getById(Long userId, Long jobRequestId) {
        JobRequest jobRequest = findJobRequest(jobRequestId);

        boolean canView = jobRequest.getClientId().equals(userId)
                || isInspectionWorker(userId, jobRequest)
                || companyAccess.canManage(userId, jobRequest.getCompanyId());

        if (!canView) {
            throw new JobRequestNotFoundException(jobRequestId);
        }

        return JobRequestResponse.from(jobRequest);
    }

    @Override
    @Transactional
    public void cancel(Long clientId, Long jobRequestId) {
        JobRequest jobRequest = findJobRequest(jobRequestId);

        if (!jobRequest.getClientId().equals(clientId)) {
            throw new JobRequestNotFoundException(jobRequestId);
        }

        close(jobRequest, JobRequestStatus.CANCELLED);
    }

    @Override
    @Transactional
    public void decline(Long userId, Long jobRequestId) {
        JobRequest jobRequest = findJobRequest(jobRequestId);
        companyAccess.requireCanManage(userId, jobRequest.getCompanyId());
        close(jobRequest, JobRequestStatus.DECLINED);
    }

    private boolean isInspectionWorker(Long userId, JobRequest jobRequest) {
        return jobRequest.getWorkerId().equals(userId)
                && companyAccess.isMember(userId, jobRequest.getCompanyId());
    }

    private void close(JobRequest jobRequest, JobRequestStatus status) {
        if (jobRequest.getJobRequestStatus() != JobRequestStatus.OPEN) {
            throw new JobRequestNotOpenException(jobRequest.getId());
        }

        jobRequest.setJobRequestStatus(status);
        offerRepository.findAllByJobRequestId(jobRequest.getId())
                .forEach(offer -> offer.setOfferStatus(OfferStatus.REJECTED));
        jobEventPublisher.publish(JobEventType.REQUEST_CLOSED, jobRequest);
    }

    private Set<Long> findBusyWorkers(Instant inspectionAt) {
        return jobRequestRepository.findBusyWorkerIds(
                inspectionAt.minus(INSPECTION_DURATION), inspectionAt.plus(INSPECTION_DURATION));
    }

    private JobRequest findJobRequest(Long jobRequestId) {
        return jobRequestRepository.findById(jobRequestId)
                .orElseThrow(() -> new JobRequestNotFoundException(jobRequestId));
    }
}
