package com.trustage.job.repository;

import com.trustage.job.TestcontainersConfiguration;
import com.trustage.job.entity.Job;
import com.trustage.job.entity.JobAssignment;
import com.trustage.job.entity.JobRequest;
import com.trustage.job.entity.Offer;
import com.trustage.job.entity.enums.JobRequestStatus;
import com.trustage.job.entity.enums.OfferStatus;
import com.trustage.job.entity.enums.ServiceType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class RepositoryTests {
    private static final long CLIENT = 5;
    private static final long MANAGER = 6;
    private static final long WORKER = 7;
    private static final long COMPANY = 3;

    @Autowired
    private JobRequestRepository jobRequestRepository;
    @Autowired
    private OfferRepository offerRepository;
    @Autowired
    private JobRepository jobRepository;
    @Autowired
    private JobAssignmentRepository jobAssignmentRepository;
    @Autowired
    private EntityManager entityManager;

    @Test
    void findsRequestsByClientCompanyAndWorker() {
        Instant inspectionAt = Instant.now().plus(Duration.ofDays(3));
        saveRequest(inspectionAt).setJobRequestStatus(JobRequestStatus.CANCELLED);
        entityManager.flush();
        saveRequest(inspectionAt);

        assertThat(jobRequestRepository.findAllByClientIdOrderByCreatedAtDesc(CLIENT)).hasSize(2);
        assertThat(jobRequestRepository.findAllByCompanyIdOrderByInspectionAtDesc(COMPANY)).hasSize(2);
        assertThat(jobRequestRepository.findAllByWorkerIdOrderByInspectionAtDesc(WORKER)).hasSize(2);
    }

    @Test
    void findsOffersJobsAndAssignmentsWithTheirRelations() {
        Offer offer = saveOffer(saveRequest(Instant.now()), COMPANY, OfferStatus.ACCEPTED);
        Job job = saveJob(offer);
        saveAssignment(job);
        entityManager.flush();
        entityManager.clear();

        assertThat(offerRepository.findAllByJobRequestId(offer.getJobRequest().getId())).hasSize(1);
        assertThat(offerRepository.existsByJobRequestId(offer.getJobRequest().getId())).isTrue();
        assertThat(offerRepository.findAllByCompanyId(COMPANY)).hasSize(1);
        assertThat(jobRepository.findAllByCompanyId(COMPANY)).hasSize(1);
        assertThat(jobRepository.findAllByClientId(CLIENT)).singleElement()
                .satisfies(found -> assertThat(found.getOffer().getPrice()).isEqualByComparingTo("1200.50"));
        assertThat(jobAssignmentRepository.findAllByJobId(job.getId())).hasSize(1);
        assertThat(jobAssignmentRepository.existsByJobIdAndWorkerId(job.getId(), WORKER)).isTrue();
        assertThat(jobAssignmentRepository.findByJobIdAndWorkerId(job.getId(), MANAGER)).isEmpty();
        assertThat(jobAssignmentRepository.findAllByWorkerId(WORKER)).singleElement()
                .satisfies(found -> assertThat(found.getJob().getOffer().getJobRequest().getTitle()).isEqualTo("Баня"));
    }

    @Test
    void requestHasOneOffer() {
        JobRequest request = saveRequest(Instant.now());
        saveOffer(request, COMPANY, OfferStatus.PENDING);

        assertThatThrownBy(() -> saveOffer(request, COMPANY, OfferStatus.PENDING))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void workerHasOneInspectionAtATime() {
        Instant inspectionAt = Instant.now().plus(Duration.ofDays(3));
        saveRequest(inspectionAt);
        saveRequest(inspectionAt.plus(Duration.ofHours(2)));

        assertThat(jobRequestRepository.findBusyWorkerIds(
                inspectionAt.minus(Duration.ofHours(2)), inspectionAt.plus(Duration.ofHours(2))))
                .containsExactly(WORKER);
        assertThatThrownBy(() -> saveRequest(inspectionAt.plus(Duration.ofHours(1))))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void offerBecomesOneJob() {
        Offer offer = saveOffer(saveRequest(Instant.now()), COMPANY, OfferStatus.ACCEPTED);
        saveJob(offer);

        assertThatThrownBy(() -> saveJob(offer)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void workerIsAssignedOncePerJob() {
        Job job = saveJob(saveOffer(saveRequest(Instant.now()), COMPANY, OfferStatus.ACCEPTED));
        saveAssignment(job);

        assertThatThrownBy(() -> saveAssignment(job)).isInstanceOf(DataIntegrityViolationException.class);
    }

    private JobRequest saveRequest(Instant inspectionAt) {
        JobRequest request = new JobRequest();
        request.setClientId(CLIENT);
        request.setClientName("Мария Иванова");
        request.setClientPhone("+359888123456");
        request.setCompanyId(COMPANY);
        request.setWorkerId(WORKER);
        request.setInspectionAt(inspectionAt);
        request.setTitle("Баня");
        request.setDescription("Ремонт на баня");
        request.setServiceType(ServiceType.PLUMBING);
        request.setCity("София");
        request.setAddress("ул. Шипка 5");
        request.setDesiredDeadline(LocalDate.now().plusDays(30));
        return jobRequestRepository.saveAndFlush(request);
    }

    private Offer saveOffer(JobRequest request, long companyId, OfferStatus status) {
        Offer offer = new Offer();
        offer.setJobRequest(request);
        offer.setCompanyId(companyId);
        offer.setCreatedBy(MANAGER);
        offer.setPrice(new BigDecimal("1200.50"));
        offer.setDescription("Всичко включено");
        offer.setDeadline(LocalDate.now().plusDays(20));
        offer.setUpdateIntervalDays(2);
        offer.setOfferStatus(status);
        return offerRepository.saveAndFlush(offer);
    }

    private Job saveJob(Offer offer) {
        Job job = new Job();
        job.setOffer(offer);
        job.setClientId(CLIENT);
        job.setCompanyId(offer.getCompanyId());
        return jobRepository.saveAndFlush(job);
    }

    private void saveAssignment(Job job) {
        JobAssignment assignment = new JobAssignment();
        assignment.setJob(job);
        assignment.setWorkerId(WORKER);
        assignment.setAssignedBy(MANAGER);
        jobAssignmentRepository.saveAndFlush(assignment);
    }
}
