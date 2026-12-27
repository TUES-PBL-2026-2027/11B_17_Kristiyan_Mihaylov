package com.trustage.job.service;

import com.trustage.job.TestcontainersConfiguration;
import com.trustage.job.client.CompanyClient;
import com.trustage.job.client.CompanyRole;
import com.trustage.job.dto.request.CreateJobUpdateRequest;
import com.trustage.job.dto.response.JobUpdateResponse;
import com.trustage.job.dto.response.UpdateStatsResponse;
import com.trustage.job.entity.Job;
import com.trustage.job.entity.JobAssignment;
import com.trustage.job.entity.JobRequest;
import com.trustage.job.entity.Offer;
import com.trustage.job.entity.enums.JobRequestStatus;
import com.trustage.job.entity.enums.JobStatus;
import com.trustage.job.entity.enums.OfferStatus;
import com.trustage.job.entity.enums.ServiceType;
import com.trustage.job.exception.InvalidPhotoException;
import com.trustage.job.exception.JobNotActiveException;
import com.trustage.job.exception.JobNotFoundException;
import com.trustage.job.exception.PhotoNotFoundException;
import com.trustage.job.repository.JobAssignmentRepository;
import com.trustage.job.repository.JobRepository;
import com.trustage.job.repository.JobRequestRepository;
import com.trustage.job.repository.JobUpdateRepository;
import com.trustage.job.repository.OfferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.when;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JobUpdateServiceTests {

    private static final Long CLIENT = 1L;
    private static final Long MANAGER = 2L;
    private static final Long WORKER = 3L;
    private static final Long STRANGER = 4L;
    private static final Long OTHER_WORKER = 5L;
    private static final Long COMPANY = 7L;
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2, 3};

    @Autowired
    private JobUpdateService jobUpdateService;

    @Autowired
    private JobUpdateRepository jobUpdateRepository;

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

    @Value("${app.photos.directory}")
    private Path photosDirectory;

    private Long jobId;

    @BeforeEach
    void setUp() {
        jobUpdateRepository.deleteAll();
        jobAssignmentRepository.deleteAll();
        jobRepository.deleteAll();
        offerRepository.deleteAll();
        jobRequestRepository.deleteAll();
        when(companyClient.findRole(COMPANY, MANAGER)).thenReturn(Optional.of(CompanyRole.MANAGER));
        when(companyClient.findRole(COMPANY, WORKER)).thenReturn(Optional.of(CompanyRole.WORKER));
        when(companyClient.findRole(COMPANY, OTHER_WORKER)).thenReturn(Optional.of(CompanyRole.WORKER));
        jobId = saveJob(1);
        assignWorker();
    }

    @Test
    void clientReadsUpdatesFromNewestToOldest() {
        JobUpdateResponse first = post(WORKER, "The old pipe is removed");
        JobUpdateResponse second = post(MANAGER, "The new pipe arrives tomorrow");

        assertThat(first.jobId()).isEqualTo(jobId);
        assertThat(first.authorId()).isEqualTo(WORKER);
        assertThat(first.createdAt()).isNotNull();
        assertThat(jobUpdateService.getByJob(CLIENT, jobId))
                .extracting(JobUpdateResponse::comment)
                .containsExactly(second.comment(), first.comment());
    }

    @Test
    void clientCannotPostUpdates() {
        assertThatThrownBy(() -> post(CLIENT, "When will it be ready?")).isInstanceOf(AccessDeniedException.class);

        assertThat(jobUpdateRepository.count()).isZero();
    }

    @Test
    void peopleOutsideTheJobNeitherReadNorPost() {
        post(WORKER, "The old pipe is removed");

        for (Long outsider : new Long[]{STRANGER, OTHER_WORKER}) {
            assertThatThrownBy(() -> post(outsider, "Hello")).isInstanceOf(JobNotFoundException.class);
            assertThatThrownBy(() -> jobUpdateService.getByJob(outsider, jobId))
                    .isInstanceOf(JobNotFoundException.class);
        }
    }

    @Test
    void finishedJobKeepsItsUpdatesButAcceptsNoMore() {
        post(WORKER, "Everything is ready");
        Job job = jobRepository.findById(jobId).orElseThrow();
        job.setJobStatus(JobStatus.COMPLETED);
        jobRepository.save(job);

        assertThatThrownBy(() -> post(WORKER, "One more thing")).isInstanceOf(JobNotActiveException.class);
        assertThat(jobUpdateService.getByJob(CLIENT, jobId)).hasSize(1);
    }

    @Test
    void updateBeforeTheStartIsNeverLate() {
        assertThat(post(WORKER, "We start tomorrow").late()).isFalse();
        assertThat(jobRepository.findById(jobId).orElseThrow().getNextUpdateDue()).isNull();
    }

    @Test
    void updateAfterTheDeadlineIsLateAndMovesTheDeadline() {
        startJob(Instant.now().minus(Duration.ofHours(1)));

        assertThat(post(WORKER, "Sorry for the delay").late()).isTrue();
        assertThat(jobRepository.findById(jobId).orElseThrow().getNextUpdateDue())
                .isCloseTo(Instant.now().plus(Duration.ofDays(2)), within(1, ChronoUnit.MINUTES));
        assertThat(post(WORKER, "The new pipe is here").late()).isFalse();
    }

    @Test
    void updateBeforeTheDeadlineIsOnTime() {
        startJob(Instant.now().plus(Duration.ofHours(1)));

        assertThat(post(WORKER, "The old pipe is removed").late()).isFalse();
        assertThat(jobRepository.findById(jobId).orElseThrow().getNextUpdateDue())
                .isCloseTo(Instant.now().plus(Duration.ofDays(2)), within(1, ChronoUnit.MINUTES));
    }

    @Test
    void statsCountLateUpdatesAndMissedDeadlines() {
        post(WORKER, "We start tomorrow");
        assertThat(stats()).isEqualTo(new UpdateStatsResponse(COMPANY, null, 0));

        startJob(Instant.now().minus(Duration.ofHours(1)));
        assertThat(stats()).isEqualTo(new UpdateStatsResponse(COMPANY, 0, 1));

        post(WORKER, "Sorry for the delay");
        assertThat(stats()).isEqualTo(new UpdateStatsResponse(COMPANY, 0, 1));
        post(WORKER, "The new pipe is here");
        assertThat(stats()).isEqualTo(new UpdateStatsResponse(COMPANY, 50, 2));

        Job job = jobRepository.findById(jobId).orElseThrow();
        job.setJobStatus(JobStatus.COMPLETED);
        job.setCompletedAt(job.getNextUpdateDue().minus(Duration.ofHours(1)));
        jobRepository.save(job);
        assertThat(stats()).isEqualTo(new UpdateStatsResponse(COMPANY, 50, 2));

        job.setCompletedAt(job.getNextUpdateDue().plus(Duration.ofHours(1)));
        jobRepository.save(job);
        assertThat(stats()).isEqualTo(new UpdateStatsResponse(COMPANY, 33, 3));
    }

    @Test
    void photoIsFoundOnlyThroughItsOwnJob() throws IOException {
        Long photoId = post(WORKER, "The new pipe", List.of(photo(PNG))).photos().getFirst().id();
        Long otherJobId = saveJob(2);

        assertThat(jobUpdateService.getPhoto(CLIENT, jobId, photoId).content().getContentAsByteArray())
                .isEqualTo(PNG);
        assertThatThrownBy(() -> jobUpdateService.getPhoto(CLIENT, otherJobId, photoId))
                .isInstanceOf(PhotoNotFoundException.class);
        assertThatThrownBy(() -> jobUpdateService.getPhoto(STRANGER, jobId, photoId))
                .isInstanceOf(JobNotFoundException.class);
    }

    @Test
    void rejectedUpdateLeavesNoFiles() throws IOException {
        long filesBefore = countFiles();
        MultipartFile text = photo("not a photo".getBytes());

        assertThatThrownBy(() -> post(WORKER, "One is broken", List.of(photo(PNG), text)))
                .isInstanceOf(InvalidPhotoException.class);
        assertThatThrownBy(() -> post(WORKER, "a".repeat(1001), List.of(photo(PNG))))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> post(WORKER, "Too many", Collections.nCopies(6, photo(PNG))))
                .isInstanceOf(InvalidPhotoException.class);

        assertThat(countFiles()).isEqualTo(filesBefore);
        assertThat(jobUpdateRepository.count()).isZero();
    }

    private JobUpdateResponse post(Long userId, String comment) {
        return post(userId, comment, List.of());
    }

    private JobUpdateResponse post(Long userId, String comment, List<MultipartFile> photos) {
        return jobUpdateService.create(userId, jobId, new CreateJobUpdateRequest(comment), photos);
    }

    private MultipartFile photo(byte[] content) {
        return new MockMultipartFile("photos", content);
    }

    private long countFiles() throws IOException {
        try (Stream<Path> files = Files.list(photosDirectory)) {
            return files.count();
        }
    }

    private UpdateStatsResponse stats() {
        return jobUpdateService.getStats(COMPANY);
    }

    private void startJob(Instant nextUpdateDue) {
        Job job = jobRepository.findById(jobId).orElseThrow();
        job.setJobStatus(JobStatus.IN_PROGRESS);
        job.setStartedAt(Instant.now());
        job.setNextUpdateDue(nextUpdateDue);
        jobRepository.save(job);
    }

    private void assignWorker() {
        JobAssignment assignment = new JobAssignment();
        assignment.setJob(jobRepository.findById(jobId).orElseThrow());
        assignment.setWorkerId(WORKER);
        assignment.setAssignedBy(MANAGER);
        jobAssignmentRepository.save(assignment);
    }

    private Long saveJob(int daysSinceInspection) {
        JobRequest request = new JobRequest();
        request.setClientId(CLIENT);
        request.setClientName("Мария Иванова");
        request.setClientPhone("+359888123456");
        request.setCompanyId(COMPANY);
        request.setWorkerId(WORKER);
        request.setInspectionAt(Instant.now().minus(Duration.ofDays(daysSinceInspection)));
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
