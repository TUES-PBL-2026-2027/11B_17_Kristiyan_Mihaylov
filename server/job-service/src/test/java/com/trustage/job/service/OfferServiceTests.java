package com.trustage.job.service;

import com.trustage.job.TestcontainersConfiguration;
import com.trustage.job.client.CompanyClient;
import com.trustage.job.client.CompanyInfo;
import com.trustage.job.client.CompanyRole;
import com.trustage.job.client.CompanyStatus;
import com.trustage.job.client.CompanyWorkers;
import com.trustage.job.client.UserClient;
import com.trustage.job.client.UserInfo;
import com.trustage.job.client.Worker;
import com.trustage.job.dto.request.CreateJobRequest;
import com.trustage.job.dto.request.CreateOfferRequest;
import com.trustage.job.dto.response.JobResponse;
import com.trustage.job.dto.response.OfferResponse;
import com.trustage.job.entity.JobRequest;
import com.trustage.job.entity.enums.JobRequestStatus;
import com.trustage.job.entity.enums.JobStatus;
import com.trustage.job.entity.enums.OfferStatus;
import com.trustage.job.entity.enums.ServiceType;
import com.trustage.job.exception.InspectionNotCompletedException;
import com.trustage.job.exception.JobRequestNotFoundException;
import com.trustage.job.exception.JobRequestNotOpenException;
import com.trustage.job.exception.OfferAlreadyExistsException;
import com.trustage.job.exception.OfferNotFoundException;
import com.trustage.job.exception.OfferNotPendingException;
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
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class OfferServiceTests {

    private static final Long CLIENT = 1L;
    private static final Long MANAGER = 2L;
    private static final Long WORKER = 3L;
    private static final Long STRANGER = 4L;
    private static final Long COMPANY = 7L;

    @Autowired
    private OfferService offerService;

    @Autowired
    private JobRequestService jobRequestService;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private OfferRepository offerRepository;

    @Autowired
    private JobRequestRepository jobRequestRepository;

    @MockitoBean
    private CompanyClient companyClient;

    @MockitoBean
    private UserClient userClient;

    private Long jobRequestId;

    @BeforeEach
    void setUp() {
        jobRepository.deleteAll();
        offerRepository.deleteAll();
        jobRequestRepository.deleteAll();
        when(userClient.getCurrentUser()).thenReturn(new UserInfo("Мария", "Иванова", "+359888123456"));
        when(companyClient.findRole(COMPANY, MANAGER)).thenReturn(Optional.of(CompanyRole.MANAGER));
        when(companyClient.findRole(COMPANY, WORKER)).thenReturn(Optional.of(CompanyRole.WORKER));
        when(companyClient.findRole(COMPANY, STRANGER)).thenReturn(Optional.empty());
        companyIs(CompanyStatus.APPROVED);
        when(companyClient.findWorkers(COMPANY)).thenReturn(Optional.of(new CompanyWorkers(
                COMPANY, "Test", "Sofia", ServiceType.PLUMBING, List.of(new Worker(WORKER, "First")))));
        jobRequestId = jobRequestService.create(CLIENT, new CreateJobRequest(
                COMPANY, WORKER, Instant.now().plus(Duration.ofDays(1)),
                "Leaking pipe", "The pipe under the sink leaks",
                "Sofia", "1 Test Street", LocalDate.now().plusDays(7))).id();
        inspectionIs(Instant.now().minus(Duration.ofHours(1)));
    }

    @Test
    void managerCreatesPendingOffer() {
        OfferResponse offer = create(MANAGER);

        assertThat(offer.id()).isNotNull();
        assertThat(offer.jobRequestId()).isEqualTo(jobRequestId);
        assertThat(offer.companyId()).isEqualTo(COMPANY);
        assertThat(offer.status()).isEqualTo(OfferStatus.PENDING);
        assertThat(offerRepository.findById(offer.id()).orElseThrow().getCreatedBy()).isEqualTo(MANAGER);
    }

    @Test
    void workerAndStrangerCannotCreateOffer() {
        assertThatThrownBy(() -> create(WORKER)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> create(STRANGER)).isInstanceOf(AccessDeniedException.class);
        assertThat(offerRepository.count()).isZero();
    }

    @Test
    void companyThatIsNotApprovedCannotCreateOffer() {
        companyIs(CompanyStatus.SUSPENDED);

        assertThatThrownBy(() -> create(MANAGER)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void offerIsMadeOnlyAfterInspection() {
        inspectionIs(Instant.now().plus(Duration.ofHours(1)));

        assertThatThrownBy(() -> create(MANAGER)).isInstanceOf(InspectionNotCompletedException.class);
    }

    @Test
    void companyCannotOfferTwiceForSameRequest() {
        create(MANAGER);

        assertThatThrownBy(() -> create(MANAGER)).isInstanceOf(OfferAlreadyExistsException.class);
    }

    @Test
    void cancelledRequestAcceptsNoOffers() {
        jobRequestService.cancel(CLIENT, jobRequestId);

        assertThatThrownBy(() -> create(MANAGER)).isInstanceOf(JobRequestNotOpenException.class);
    }

    @Test
    void onlyManagersSeeCompanyOffers() {
        OfferResponse offer = create(MANAGER);

        assertThat(offerService.getByCompany(MANAGER, COMPANY)).containsExactly(stored(offer));
        assertThatThrownBy(() -> offerService.getByCompany(WORKER, COMPANY))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void onlyClientSeesOffersForRequest() {
        OfferResponse offer = create(MANAGER);

        assertThat(offerService.getByJobRequest(CLIENT, jobRequestId)).containsExactly(stored(offer));
        assertThatThrownBy(() -> offerService.getByJobRequest(STRANGER, jobRequestId))
                .isInstanceOf(JobRequestNotFoundException.class);
    }

    @Test
    void clientRejectsOfferOnce() {
        OfferResponse offer = create(MANAGER);

        assertThat(offerService.rejectOffer(CLIENT, offer.id()).status()).isEqualTo(OfferStatus.REJECTED);
        assertThat(stored(offer).status()).isEqualTo(OfferStatus.REJECTED);
        assertThatThrownBy(() -> offerService.rejectOffer(CLIENT, offer.id()))
                .isInstanceOf(OfferNotPendingException.class);
    }

    @Test
    void strangerCannotRejectOffer() {
        OfferResponse offer = create(MANAGER);

        assertThatThrownBy(() -> offerService.rejectOffer(STRANGER, offer.id()))
                .isInstanceOf(OfferNotFoundException.class);
        assertThat(stored(offer).status()).isEqualTo(OfferStatus.PENDING);
    }

    @Test
    void acceptedOfferBecomesJob() {
        OfferResponse offer = create(MANAGER);

        JobResponse job = offerService.acceptOffer(CLIENT, offer.id());

        assertThat(job.offerId()).isEqualTo(offer.id());
        assertThat(job.clientId()).isEqualTo(CLIENT);
        assertThat(job.companyId()).isEqualTo(COMPANY);
        assertThat(job.status()).isEqualTo(JobStatus.SCHEDULED);
        assertThat(jobRepository.count()).isEqualTo(1);
        assertThat(stored(offer).status()).isEqualTo(OfferStatus.ACCEPTED);
        assertThat(requestStatus()).isEqualTo(JobRequestStatus.ACCEPTED);
        assertThatThrownBy(() -> offerService.acceptOffer(CLIENT, offer.id()))
                .isInstanceOf(OfferNotPendingException.class);
    }

    @Test
    void strangerCannotAcceptOffer() {
        OfferResponse offer = create(MANAGER);

        assertThatThrownBy(() -> offerService.acceptOffer(STRANGER, offer.id()))
                .isInstanceOf(OfferNotFoundException.class);
        assertThat(jobRepository.count()).isZero();
    }

    @Test
    void rejectedOfferClosesRequest() {
        offerService.rejectOffer(CLIENT, create(MANAGER).id());

        assertThat(requestStatus()).isEqualTo(JobRequestStatus.CANCELLED);
    }

    @Test
    void cancelledRequestRejectsItsOffer() {
        OfferResponse offer = create(MANAGER);
        jobRequestService.cancel(CLIENT, jobRequestId);

        assertThat(stored(offer).status()).isEqualTo(OfferStatus.REJECTED);
    }

    private JobRequestStatus requestStatus() {
        return jobRequestRepository.findById(jobRequestId).orElseThrow().getJobRequestStatus();
    }

    private void inspectionIs(Instant inspectionAt) {
        JobRequest jobRequest = jobRequestRepository.findById(jobRequestId).orElseThrow();
        jobRequest.setInspectionAt(inspectionAt);
        jobRequestRepository.save(jobRequest);
    }

    private OfferResponse create(Long userId) {
        return offerService.create(userId, jobRequestId, new CreateOfferRequest(
                new BigDecimal("120.50"), "Will replace the pipe", LocalDate.now().plusDays(3), 2));
    }

    private OfferResponse stored(OfferResponse offer) {
        return OfferResponse.from(offerRepository.findById(offer.id()).orElseThrow());
    }

    private void companyIs(CompanyStatus status) {
        when(companyClient.findCompany(COMPANY))
                .thenReturn(Optional.of(new CompanyInfo(COMPANY, status)));
    }
}
