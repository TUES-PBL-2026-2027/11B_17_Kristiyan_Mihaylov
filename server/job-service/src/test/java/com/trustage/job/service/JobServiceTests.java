package com.trustage.job.service;

import com.trustage.job.TestcontainersConfiguration;
import com.trustage.job.client.CompanyClient;
import com.trustage.job.client.CompanyRole;
import com.trustage.job.dto.request.AssignWorkerRequest;
import com.trustage.job.dto.request.UpdateJobStatusRequest;
import com.trustage.job.dto.response.JobResponse;
import com.trustage.job.entity.Job;
import com.trustage.job.entity.JobRequest;
import com.trustage.job.entity.Offer;
import com.trustage.job.entity.enums.JobRequestStatus;
import com.trustage.job.entity.enums.JobStatus;
import com.trustage.job.entity.enums.OfferStatus;
import com.trustage.job.entity.enums.ServiceType;
import com.trustage.job.exception.InvalidJobStatusException;
import com.trustage.job.exception.JobNotFoundException;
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
class JobServiceTests {

    private static final Long CLIENT = 1L;
    private static final Long MANAGER = 2L;
    private static final Long WORKER = 3L;
    private static final Long STRANGER = 4L;
    private static final Long OTHER_WORKER = 5L;
    private static final Long COMPANY = 7L;

    @Autowired
    private JobService jobService;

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
    void clientAndManagerSeeTheirJobs() {
        assertThat(jobService.getMine(CLIENT)).extracting(JobResponse::id).containsExactly(jobId);
        assertThat(jobService.getMine(STRANGER)).isEmpty();
        assertThat(jobService.getByCompany(MANAGER, COMPANY)).extracting(JobResponse::id).containsExactly(jobId);
        assertThatThrownBy(() -> jobService.getByCompany(WORKER, COMPANY))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void jobIsVisibleOnlyToItsParticipants() {
        assertThat(jobService.getById(CLIENT, jobId).title()).isEqualTo("Leaking pipe");
        assertThat(jobService.getById(MANAGER, jobId).id()).isEqualTo(jobId);
        assertThatThrownBy(() -> jobService.getById(STRANGER, jobId)).isInstanceOf(JobNotFoundException.class);
        assertThatThrownBy(() -> jobService.getById(WORKER, jobId)).isInstanceOf(JobNotFoundException.class);

        assignWorker();
        assertThat(jobService.getById(WORKER, jobId).id()).isEqualTo(jobId);
    }

    @Test
    void assignedWorkerStartsAndCompletesJob() {
        assignWorker();

        assertThat(change(WORKER, JobStatus.IN_PROGRESS).startedAt()).isNotNull();
        assertThat(change(WORKER, JobStatus.COMPLETED).completedAt()).isNotNull();
        assertThat(status()).isEqualTo(JobStatus.COMPLETED);
    }

    @Test
    void statusChangesOnlyInOrder() {
        assertThatThrownBy(() -> change(MANAGER, JobStatus.COMPLETED))
                .isInstanceOf(InvalidJobStatusException.class);

        change(MANAGER, JobStatus.IN_PROGRESS);
        change(MANAGER, JobStatus.COMPLETED);

        assertThatThrownBy(() -> change(MANAGER, JobStatus.IN_PROGRESS))
                .isInstanceOf(InvalidJobStatusException.class);
        assertThatThrownBy(() -> change(MANAGER, JobStatus.CANCELLED))
                .isInstanceOf(InvalidJobStatusException.class);
    }

    @Test
    void clientCannotStartJob() {
        assertThatThrownBy(() -> change(CLIENT, JobStatus.IN_PROGRESS))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void clientCancelsOnlyBeforeStart() {
        change(MANAGER, JobStatus.IN_PROGRESS);
        assertThatThrownBy(() -> change(CLIENT, JobStatus.CANCELLED)).isInstanceOf(AccessDeniedException.class);

        setUp();
        assertThat(change(CLIENT, JobStatus.CANCELLED).status()).isEqualTo(JobStatus.CANCELLED);
    }

    @Test
    void workerCannotCancelJob() {
        assignWorker();

        assertThatThrownBy(() -> change(WORKER, JobStatus.CANCELLED)).isInstanceOf(AccessDeniedException.class);
        assertThat(status()).isEqualTo(JobStatus.SCHEDULED);
    }

    private void assignWorker() {
        jobAssignmentService.assign(MANAGER, jobId, new AssignWorkerRequest(WORKER));
    }

    private JobResponse change(Long userId, JobStatus status) {
        return jobService.updateStatus(userId, jobId, new UpdateJobStatusRequest(status));
    }

    private JobStatus status() {
        return jobRepository.findById(jobId).orElseThrow().getJobStatus();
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
