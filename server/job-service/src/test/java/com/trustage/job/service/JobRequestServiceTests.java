package com.trustage.job.service;

import com.trustage.job.TestcontainersConfiguration;
import com.trustage.job.client.CompanyClient;
import com.trustage.job.client.CompanyRole;
import com.trustage.job.client.CompanyWorkers;
import com.trustage.job.client.UserClient;
import com.trustage.job.client.UserInfo;
import com.trustage.job.client.Worker;
import com.trustage.job.dto.request.CreateJobRequest;
import com.trustage.job.dto.response.AvailableCompanyResponse;
import com.trustage.job.dto.response.JobRequestResponse;
import com.trustage.job.entity.enums.JobRequestStatus;
import com.trustage.job.entity.enums.ServiceType;
import com.trustage.job.exception.CompanyNotFoundException;
import com.trustage.job.exception.JobRequestNotFoundException;
import com.trustage.job.exception.JobRequestNotOpenException;
import com.trustage.job.exception.WorkerNotAvailableException;
import com.trustage.job.repository.JobRepository;
import com.trustage.job.repository.JobRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JobRequestServiceTests {

    private static final Long CLIENT = 1L;
    private static final Long MANAGER = 2L;
    private static final Long WORKER = 3L;
    private static final Long STRANGER = 4L;
    private static final Long OTHER_WORKER = 5L;
    private static final Long COMPANY = 7L;
    private static final Instant INSPECTION = Instant.now().plus(Duration.ofDays(2));

    @Autowired
    private JobRequestService jobRequestService;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private JobRequestRepository jobRequestRepository;

    @MockitoBean
    private CompanyClient companyClient;

    @MockitoBean
    private UserClient userClient;

    @BeforeEach
    void setUp() {
        jobRepository.deleteAll();
        jobRequestRepository.deleteAll();
        CompanyWorkers company = new CompanyWorkers(COMPANY, "Test", "Sofia", ServiceType.PLUMBING,
                List.of(new Worker(WORKER, "First"), new Worker(OTHER_WORKER, "Second")));
        when(companyClient.findWorkers(COMPANY)).thenReturn(Optional.of(company));
        when(companyClient.searchWorkers(ServiceType.PLUMBING, "Sofia")).thenReturn(List.of(company));
        when(userClient.getCurrentUser()).thenReturn(new UserInfo("Мария", "Иванова", "+359888123456"));
        when(companyClient.findRole(COMPANY, MANAGER)).thenReturn(Optional.of(CompanyRole.MANAGER));
        when(companyClient.findRole(COMPANY, WORKER)).thenReturn(Optional.of(CompanyRole.WORKER));
    }

    @Test
    void createSavesOpenRequestToChosenCompany() {
        JobRequestResponse created = create(WORKER, INSPECTION);

        assertThat(created.id()).isNotNull();
        assertThat(created.clientId()).isEqualTo(CLIENT);
        assertThat(created.companyId()).isEqualTo(COMPANY);
        assertThat(created.workerId()).isEqualTo(WORKER);
        assertThat(created.serviceType()).isEqualTo(ServiceType.PLUMBING);
        assertThat(created.status()).isEqualTo(JobRequestStatus.OPEN);
        assertThat(jobRequestRepository.existsById(created.id())).isTrue();
    }

    @Test
    void busyWorkerIsNotOffered() {
        create(WORKER, INSPECTION);

        assertThat(availableWorkers(INSPECTION.plus(Duration.ofHours(1)))).containsExactly(OTHER_WORKER);
        assertThat(availableWorkers(INSPECTION.plus(Duration.ofHours(2)))).containsExactly(WORKER, OTHER_WORKER);
    }

    @Test
    void companyWithoutFreeWorkersIsNotShown() {
        create(WORKER, INSPECTION);
        create(OTHER_WORKER, INSPECTION);

        assertThat(jobRequestService.getAvailableCompanies(ServiceType.PLUMBING, "Sofia", INSPECTION)).isEmpty();
    }

    @Test
    void busyOrUnknownWorkerCannotBeRequested() {
        create(WORKER, INSPECTION);

        assertThatThrownBy(() -> create(WORKER, INSPECTION.minus(Duration.ofHours(1))))
                .isInstanceOf(WorkerNotAvailableException.class);
        assertThatThrownBy(() -> create(STRANGER, INSPECTION))
                .isInstanceOf(WorkerNotAvailableException.class);
    }

    @Test
    void unknownCompanyCannotBeRequested() {
        when(companyClient.findWorkers(COMPANY)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> create(WORKER, INSPECTION)).isInstanceOf(CompanyNotFoundException.class);
    }

    @Test
    void cancelFreesWorker() {
        JobRequestResponse created = create(WORKER, INSPECTION);
        jobRequestService.cancel(CLIENT, created.id());

        assertThat(availableWorkers(INSPECTION)).contains(WORKER);
        assertThat(create(WORKER, INSPECTION).status()).isEqualTo(JobRequestStatus.OPEN);
    }

    @Test
    void everyoneSeesOnlyTheirRequests() {
        Long id = create(WORKER, INSPECTION).id();

        assertThat(jobRequestService.getMine(CLIENT)).extracting(JobRequestResponse::id).containsExactly(id);
        assertThat(jobRequestService.getMine(STRANGER)).isEmpty();
        assertThat(jobRequestService.getMyInspections(WORKER)).extracting(JobRequestResponse::id).containsExactly(id);
        assertThat(jobRequestService.getMyInspections(OTHER_WORKER)).isEmpty();
        assertThat(jobRequestService.getByCompany(MANAGER, COMPANY)).extracting(JobRequestResponse::id).containsExactly(id);
        assertThatThrownBy(() -> jobRequestService.getByCompany(WORKER, COMPANY))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void requestIsVisibleOnlyToItsParticipants() {
        Long id = create(WORKER, INSPECTION).id();

        assertThat(jobRequestService.getById(CLIENT, id).id()).isEqualTo(id);
        assertThat(jobRequestService.getById(WORKER, id).id()).isEqualTo(id);
        assertThat(jobRequestService.getById(MANAGER, id).id()).isEqualTo(id);
        assertThatThrownBy(() -> jobRequestService.getById(STRANGER, id))
                .isInstanceOf(JobRequestNotFoundException.class);
        assertThatThrownBy(() -> jobRequestService.getById(CLIENT, -1L))
                .isInstanceOf(JobRequestNotFoundException.class);
    }

    @Test
    void onlyClientCancelsAndOnlyOnce() {
        Long id = create(WORKER, INSPECTION).id();

        assertThatThrownBy(() -> jobRequestService.cancel(STRANGER, id))
                .isInstanceOf(JobRequestNotFoundException.class);
        jobRequestService.cancel(CLIENT, id);
        assertThatThrownBy(() -> jobRequestService.cancel(CLIENT, id))
                .isInstanceOf(JobRequestNotOpenException.class);
    }

    @Test
    void onlyManagerDeclines() {
        Long id = create(WORKER, INSPECTION).id();

        assertThatThrownBy(() -> jobRequestService.decline(WORKER, id)).isInstanceOf(AccessDeniedException.class);
        jobRequestService.decline(MANAGER, id);
        assertThat(jobRequestService.getById(CLIENT, id).status()).isEqualTo(JobRequestStatus.DECLINED);
    }

    private List<Long> availableWorkers(Instant inspectionAt) {
        return jobRequestService.getAvailableCompanies(ServiceType.PLUMBING, "Sofia", inspectionAt)
                .stream()
                .map(AvailableCompanyResponse::availableWorkers)
                .flatMap(List::stream)
                .map(Worker::userId)
                .toList();
    }

    private JobRequestResponse create(Long workerId, Instant inspectionAt) {
        return jobRequestService.create(CLIENT, new CreateJobRequest(COMPANY, workerId, inspectionAt,
                "Leaking pipe", "The pipe under the sink leaks",
                "Sofia", "1 Test Street", LocalDate.now().plusDays(7)));
    }
}
