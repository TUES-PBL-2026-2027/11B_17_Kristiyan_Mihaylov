package com.trustage.job.service;

import com.trustage.job.TestcontainersConfiguration;
import com.trustage.job.client.CompanyClient;
import com.trustage.job.client.CompanyRole;
import com.trustage.job.dto.request.AssignWorkerRequest;
import com.trustage.job.dto.response.JobAssignmentResponse;
import com.trustage.job.dto.response.JobResponse;
import com.trustage.job.entity.Job;
import com.trustage.job.entity.JobRequest;
import com.trustage.job.entity.Offer;
import com.trustage.job.entity.enums.JobRequestStatus;
import com.trustage.job.entity.enums.JobStatus;
import com.trustage.job.entity.enums.OfferStatus;
import com.trustage.job.entity.enums.ServiceType;
import com.trustage.job.exception.AssignmentNotFoundException;
import com.trustage.job.exception.JobNotActiveException;
import com.trustage.job.exception.JobNotFoundException;
import com.trustage.job.exception.WorkerAlreadyAssignedException;
import com.trustage.job.exception.WorkerNotInCompanyException;
import com.trustage.job.repository.JobAssignmentRepository;
import com.trustage.job.repository.JobRepository;
import com.trustage.job.repository.JobRequestRepository;
import com.trustage.job.repository.OfferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JobAssignmentServiceTests {

    private static final Long CLIENT = 1L;
    private static final Long MANAGER = 2L;
    private static final Long WORKER = 3L;
    private static final Long STRANGER = 4L;
    private static final Long OTHER_WORKER = 5L;
    private static final Long COMPANY = 7L;

    @Autowired
    private JobAssignmentService jobAssignmentService;

    @Autowired
    private JobAssignmentRepository jobAssignmentRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private OfferRepository offerRepository;

    @Autowired
    private JobRequestRepository jobRequestRepository;

    @MockitoBean
    private CompanyClient companyClient;

    private Long jobId;

    @BeforeEach
    void setUp() {
        jobAssignmentRepository.deleteAll();
        jobRepository.deleteAll();
        offerRepository.deleteAll();
        jobRequestRepository.deleteAll();
        when(companyClient.findRole(COMPANY, MANAGER)).thenReturn(Optional.of(CompanyRole.MANAGER));
        when(companyClient.findRole(COMPANY, WORKER)).thenReturn(Optional.of(CompanyRole.WORKER));
        when(companyClient.findRole(COMPANY, OTHER_WORKER)).thenReturn(Optional.of(CompanyRole.WORKER));
        jobId = saveJob();
    }

    @Test
    void managerAssignsSeveralWorkers() {
        assign(MANAGER, WORKER);
        assign(MANAGER, OTHER_WORKER);

        assertThat(jobAssignmentService.getByJob(CLIENT, jobId))
                .extracting(JobAssignmentResponse::workerId)
                .containsExactlyInAnyOrder(WORKER, OTHER_WORKER);
        assertThat(jobAssignmentService.getByJob(CLIENT, jobId))
                .extracting(JobAssignmentResponse::assignedBy)
                .containsOnly(MANAGER);
    }

    @Test
    void onlyManagerAssignsAndRemoves() {
        assertThatThrownBy(() -> assign(WORKER, WORKER)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> assign(CLIENT, WORKER)).isInstanceOf(AccessDeniedException.class);

        assign(MANAGER, WORKER);
        assertThatThrownBy(() -> jobAssignmentService.remove(WORKER, jobId, WORKER))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void workerIsAssignedOnlyOnce() {
        assign(MANAGER, WORKER);

        assertThatThrownBy(() -> assign(MANAGER, WORKER)).isInstanceOf(WorkerAlreadyAssignedException.class);
    }

    @Test
    void onlyWorkersOfCompanyCanBeAssigned() {
        assertThatThrownBy(() -> assign(MANAGER, STRANGER)).isInstanceOf(WorkerNotInCompanyException.class);
        assertThatThrownBy(() -> assign(MANAGER, MANAGER)).isInstanceOf(WorkerNotInCompanyException.class);
    }

    @Test
    void finishedJobKeepsItsTeam() {
        assign(MANAGER, WORKER);
        Job job = jobRepository.findById(jobId).orElseThrow();
        job.setJobStatus(JobStatus.COMPLETED);
        jobRepository.save(job);

        assertThatThrownBy(() -> assign(MANAGER, OTHER_WORKER)).isInstanceOf(JobNotActiveException.class);
        assertThatThrownBy(() -> jobAssignmentService.remove(MANAGER, jobId, WORKER))
                .isInstanceOf(JobNotActiveException.class);
    }

    @Test
    void removedWorkerNoLongerSeesJob() {
        assign(MANAGER, WORKER);
        assertThat(jobAssignmentService.getMyJobs(WORKER)).extracting(JobResponse::id).containsExactly(jobId);

        jobAssignmentService.remove(MANAGER, jobId, WORKER);

        assertThat(jobAssignmentService.getMyJobs(WORKER)).isEmpty();
        assertThatThrownBy(() -> jobAssignmentService.getByJob(WORKER, jobId))
                .isInstanceOf(JobNotFoundException.class);
        assertThatThrownBy(() -> jobAssignmentService.remove(MANAGER, jobId, WORKER))
                .isInstanceOf(AssignmentNotFoundException.class);
    }

    private void assign(Long userId, Long workerId) {
        jobAssignmentService.assign(userId, jobId, new AssignWorkerRequest(workerId));
    }

    private Long saveJob() {
        JobRequest request = new JobRequest();
        request.setClientId(CLIENT);
        request.setClientName("Мария Иванова");
        request.setClientPhone("+359888123456");
        request.setCompanyId(COMPANY);
        request.setWorkerId(WORKER);
        request.setInspectionAt(Instant.now().minus(Duration.ofDays(1)));
        request.setTitle("Leaking pipe");
        request.setDescription("The pipe under the sink leaks");
        request.setServiceType(ServiceType.PLUMBING);
        request.setCity("Sofia");
        request.setAddress("1 Test Street");
        request.setDesiredDeadline(LocalDate.now().plusDays(7));
        request.setJobRequestStatus(JobRequestStatus.ACCEPTED);
        jobRequestRepository.save(request);

        Offer offer = new Offer();
        offer.setJobRequest(request);
        offer.setCompanyId(COMPANY);
        offer.setCreatedBy(MANAGER);
        offer.setPrice(new BigDecimal("120.50"));
        offer.setDescription("Will replace the pipe");
        offer.setDeadline(LocalDate.now().plusDays(3));
        offer.setUpdateIntervalDays(2);
        offer.setOfferStatus(OfferStatus.ACCEPTED);
        offerRepository.save(offer);

        Job job = new Job();
        job.setOffer(offer);
        job.setClientId(CLIENT);
        job.setCompanyId(COMPANY);
        return jobRepository.save(job).getId();
    }
}
