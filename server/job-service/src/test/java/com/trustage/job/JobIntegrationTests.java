package com.trustage.job;

import com.jayway.jsonpath.JsonPath;
import com.trustage.job.client.CompanyClient;
import com.trustage.job.client.CompanyInfo;
import com.trustage.job.client.CompanyRole;
import com.trustage.job.client.CompanyStatus;
import com.trustage.job.client.CompanyWorkers;
import com.trustage.job.client.UserClient;
import com.trustage.job.client.UserInfo;
import com.trustage.job.client.Worker;
import com.trustage.job.entity.JobRequest;
import com.trustage.job.entity.enums.ServiceType;
import com.trustage.job.event.JobEvent;
import com.trustage.job.event.JobEventType;
import com.trustage.job.exception.CompanyServiceUnavailableException;
import com.trustage.job.notification.NotificationEvent;
import com.trustage.job.notification.NotificationType;
import com.trustage.job.repository.JobRepository;
import com.trustage.job.repository.JobRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
class JobIntegrationTests {
    private static final String REQUESTS = "/api/v1/job-requests";
    private static final String OFFERS = "/api/v1/offers";
    private static final String JOBS = "/api/v1/jobs";
    private static final long CLIENT = 1;
    private static final long MANAGER = 2;
    private static final long WORKER = 3;
    private static final long STRANGER = 4;
    private static final long COMPANY = 7;
    private static final Instant INSPECTION = Instant.now().plus(Duration.ofDays(2));

    @Autowired
    private MockMvc mockMvc;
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
        CompanyWorkers company = new CompanyWorkers(COMPANY, "Ремонти", "София", ServiceType.PLUMBING,
                List.of(new Worker(WORKER, "Иван Петров")));
        when(companyClient.searchWorkers(ServiceType.PLUMBING, "София")).thenReturn(List.of(company));
        when(companyClient.findWorkers(COMPANY)).thenReturn(Optional.of(company));
        when(companyClient.findCompany(COMPANY))
                .thenReturn(Optional.of(new CompanyInfo(COMPANY, CompanyStatus.APPROVED)));
        when(userClient.getCurrentUser()).thenReturn(new UserInfo("Мария", "Иванова", "+359888123456"));
        when(companyClient.findRole(COMPANY, MANAGER)).thenReturn(Optional.of(CompanyRole.MANAGER));
        when(companyClient.findRole(COMPANY, WORKER)).thenReturn(Optional.of(CompanyRole.WORKER));
    }

    @Test
    void onlyHealthIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(get(REQUESTS + "/my")).andExpect(status().isUnauthorized());
        mockMvc.perform(get(OFFERS)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(JOBS + "/my")).andExpect(status().isUnauthorized());
    }

    @Test
    void repairGoesFromSearchToCompletion() throws Exception {
        search(INSPECTION).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].companyName").value("Ремонти"))
                .andExpect(jsonPath("$[0].availableWorkers[0].displayName").value("Иван Петров"));

        long requestId = id(createRequest(INSPECTION).andExpect(status().isCreated())
                .andExpect(jsonPath("$.clientId").value(CLIENT))
                .andExpect(jsonPath("$.status").value("OPEN")));
        search(INSPECTION).andExpect(jsonPath("$.length()").value(0));

        createOffer(MANAGER, requestId).andExpect(status().isConflict());
        completeInspection(requestId);
        long offerId = id(createOffer(MANAGER, requestId).andExpect(status().isCreated()));
        as(CLIENT, get(REQUESTS + "/" + requestId + "/offers"))
                .andExpect(jsonPath("$[0].price").value(120.5))
                .andExpect(jsonPath("$[0].updateIntervalDays").value(2));

        long jobId = id(as(CLIENT, post(OFFERS + "/" + offerId + "/accept")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED")));

        as(CLIENT, get(JOBS + "/" + jobId + "/workers"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].workerId").value(WORKER));
        as(WORKER, get(JOBS + "/assigned"))
                .andExpect(jsonPath("$[0].id").value(jobId))
                .andExpect(jsonPath("$[0].clientPhone").value("+359888123456"));

        changeStatus(WORKER, jobId, "IN_PROGRESS").andExpect(status().isOk())
                .andExpect(jsonPath("$.nextUpdateDue").isNotEmpty());
        postUpdate(WORKER, JOBS + "/" + jobId + "/updates", "Готово").andExpect(jsonPath("$.late").value(false));
        changeStatus(WORKER, jobId, "COMPLETED").andExpect(status().isOk());
        as(STRANGER, get(JOBS + "/update-stats").param("companyId", "7")).andExpect(status().isOk())
                .andExpect(jsonPath("$.onTimePercent").value(100))
                .andExpect(jsonPath("$.total").value(1));
        mockMvc.perform(get(JOBS + "/update-stats").param("companyId", "7")).andExpect(status().isUnauthorized());
        as(CLIENT, get(JOBS + "/" + jobId))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.completedAt").isNotEmpty());
        changeStatus(MANAGER, jobId, "IN_PROGRESS").andExpect(status().isConflict());
    }

    @Test
    void everyChangeIsAnnouncedToThePeopleInvolved(ApplicationEvents events) throws Exception {
        long jobId = createJob();
        String job = JOBS + "/" + jobId;
        changeStatus(WORKER, jobId, "IN_PROGRESS").andExpect(status().isOk());
        postUpdate(WORKER, job + "/updates", "Готово").andExpect(status().isCreated());
        as(MANAGER, delete(job + "/workers/" + WORKER)).andExpect(status().isNoContent());

        assertThat(events.stream(JobEvent.class).map(JobEvent::type)).containsExactly(
                JobEventType.REQUEST_CREATED, JobEventType.OFFER_CREATED, JobEventType.OFFER_ACCEPTED,
                JobEventType.JOB_STATUS_CHANGED, JobEventType.UPDATE_POSTED, JobEventType.WORKERS_CHANGED);
        assertThat(events.stream(JobEvent.class)).allSatisfy(event -> {
            assertThat(event.companyId()).isEqualTo(COMPANY);
            assertThat(event.userIds()).containsExactlyInAnyOrder(CLIENT, WORKER);
        });
    }

    @Test
    void onlyThePeopleConcernedAreNotified(ApplicationEvents events) throws Exception {
        long jobId = createJob();
        changeStatus(WORKER, jobId, "IN_PROGRESS").andExpect(status().isOk());
        postUpdate(WORKER, JOBS + "/" + jobId + "/updates", "Готово").andExpect(status().isCreated());
        changeStatus(WORKER, jobId, "COMPLETED").andExpect(status().isOk());

        assertThat(events.stream(NotificationEvent.class))
                .extracting(NotificationEvent::type, NotificationEvent::recipientIds)
                .containsExactly(
                        tuple(NotificationType.INSPECTION_BOOKED, Set.of(WORKER)),
                        tuple(NotificationType.OFFER_RECEIVED, Set.of(CLIENT)),
                        tuple(NotificationType.OFFER_ACCEPTED, Set.of(MANAGER, WORKER)),
                        tuple(NotificationType.JOB_STARTED, Set.of(CLIENT)),
                        tuple(NotificationType.UPDATE_POSTED, Set.of(CLIENT)),
                        tuple(NotificationType.JOB_COMPLETED, Set.of(CLIENT)));
        assertThat(events.stream(NotificationEvent.class)).extracting(NotificationEvent::eventId)
                .doesNotContainNull().doesNotHaveDuplicates();
        assertThat(events.stream(NotificationEvent.class)).extracting(NotificationEvent::occurredAt)
                .doesNotContainNull();
    }

    @Test
    void listsBelongToTheirUsers() throws Exception {
        long jobId = createJob();

        as(CLIENT, get(REQUESTS + "/my")).andExpect(jsonPath("$.length()").value(1));
        as(CLIENT, get(JOBS + "/my")).andExpect(jsonPath("$[0].id").value(jobId));
        as(WORKER, get(REQUESTS + "/inspections"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].clientName").value("Мария Иванова"))
                .andExpect(jsonPath("$[0].clientPhone").value("+359888123456"));
        as(STRANGER, get(REQUESTS + "/my")).andExpect(jsonPath("$.length()").value(0));
        as(STRANGER, get(JOBS + "/my")).andExpect(jsonPath("$.length()").value(0));

        for (String url : List.of(REQUESTS, OFFERS, JOBS)) {
            as(MANAGER, get(url).param("companyId", "7")).andExpect(jsonPath("$.length()").value(1));
            as(WORKER, get(url).param("companyId", "7")).andExpect(status().isForbidden());
            as(MANAGER, get(url)).andExpect(status().isBadRequest());
        }
    }

    @Test
    void strangersSeeAndChangeNothing() throws Exception {
        long jobId = createJob();
        long requestId = jobRequestRepository.findAll().getFirst().getId();

        as(STRANGER, get(REQUESTS + "/" + requestId)).andExpect(status().isNotFound());
        as(STRANGER, get(REQUESTS + "/" + requestId + "/offers")).andExpect(status().isNotFound());
        as(STRANGER, post(REQUESTS + "/" + requestId + "/cancel")).andExpect(status().isNotFound());
        as(STRANGER, post(REQUESTS + "/" + requestId + "/decline")).andExpect(status().isForbidden());
        as(STRANGER, get(JOBS + "/" + jobId)).andExpect(status().isNotFound());
        as(STRANGER, get(JOBS + "/" + jobId + "/workers")).andExpect(status().isNotFound());
        changeStatus(STRANGER, jobId, "CANCELLED").andExpect(status().isNotFound());
        assign(STRANGER, jobId, WORKER).andExpect(status().isForbidden());
    }

    @Test
    void clientCancelsAndManagerDeclinesRequest() throws Exception {
        long cancelled = id(createRequest(INSPECTION));
        as(CLIENT, get(REQUESTS + "/" + cancelled)).andExpect(status().isOk());
        as(CLIENT, post(REQUESTS + "/" + cancelled + "/cancel")).andExpect(status().isNoContent());
        as(CLIENT, post(REQUESTS + "/" + cancelled + "/cancel")).andExpect(status().isConflict());

        long declined = id(createRequest(INSPECTION).andExpect(status().isCreated()));
        as(MANAGER, post(REQUESTS + "/" + declined + "/decline")).andExpect(status().isNoContent());
        as(CLIENT, get(REQUESTS + "/" + declined)).andExpect(jsonPath("$.status").value("DECLINED"));
    }

    @Test
    void rejectedOfferDoesNotBecomeJob() throws Exception {
        long requestId = id(createRequest(INSPECTION));
        completeInspection(requestId);
        createOffer(WORKER, requestId).andExpect(status().isForbidden());
        long offerId = id(createOffer(MANAGER, requestId));

        as(CLIENT, post(OFFERS + "/" + offerId + "/reject"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED"));
        as(CLIENT, post(OFFERS + "/" + offerId + "/accept")).andExpect(status().isConflict());
        as(CLIENT, get(JOBS + "/my")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void managerReplacesInspectionWorker() throws Exception {
        long jobId = createJob();
        assign(MANAGER, jobId, STRANGER).andExpect(status().isConflict());
        assign(MANAGER, jobId, WORKER).andExpect(status().isConflict());

        as(MANAGER, delete(JOBS + "/" + jobId + "/workers/" + WORKER)).andExpect(status().isNoContent());
        as(MANAGER, delete(JOBS + "/" + jobId + "/workers/" + WORKER)).andExpect(status().isNotFound());
        as(WORKER, get(JOBS + "/assigned")).andExpect(jsonPath("$.length()").value(0));

        assign(MANAGER, jobId, WORKER).andExpect(status().isCreated());
    }

    @Test
    void removedWorkerLosesAccessAndGetsItBackWhenReturned() throws Exception {
        long jobId = createJob();
        long requestId = jobRequestRepository.findAll().getFirst().getId();
        String job = JOBS + "/" + jobId;
        postUpdate(WORKER, job + "/updates", "Старият сифон е махнат").andExpect(status().isCreated());

        when(companyClient.findRole(COMPANY, WORKER)).thenReturn(Optional.empty());
        for (String url : List.of(job, job + "/updates", job + "/workers", REQUESTS + "/" + requestId)) {
            as(WORKER, get(url)).andExpect(status().isNotFound());
        }
        postUpdate(WORKER, job + "/updates", "Още съм тук").andExpect(status().isNotFound());
        changeStatus(WORKER, jobId, "IN_PROGRESS").andExpect(status().isNotFound());
        as(WORKER, get(JOBS + "/assigned")).andExpect(jsonPath("$.length()").value(0));
        as(WORKER, get(REQUESTS + "/inspections")).andExpect(jsonPath("$.length()").value(0));
        as(CLIENT, get(job + "/updates")).andExpect(jsonPath("$.length()").value(1));

        when(companyClient.findRole(COMPANY, WORKER)).thenReturn(Optional.of(CompanyRole.WORKER));
        as(WORKER, get(job)).andExpect(status().isOk());
        as(WORKER, get(JOBS + "/assigned")).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void workerRemovedBeforeAcceptanceIsNotAssigned() throws Exception {
        long requestId = id(createRequest(INSPECTION));
        completeInspection(requestId);
        long offerId = id(createOffer(MANAGER, requestId));
        when(companyClient.findWorkers(COMPANY)).thenReturn(Optional.of(
                new CompanyWorkers(COMPANY, "Ремонти", "София", ServiceType.PLUMBING, List.of())));

        long jobId = id(as(CLIENT, post(OFFERS + "/" + offerId + "/accept")).andExpect(status().isCreated()));

        as(MANAGER, get(JOBS + "/" + jobId + "/workers")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void companyPostsUpdatesAndClientReadsThem() throws Exception {
        long jobId = createJob();
        String updates = JOBS + "/" + jobId + "/updates";

        postUpdate(WORKER, updates, "Старият сифон е махнат").andExpect(status().isCreated())
                .andExpect(jsonPath("$.jobId").value(jobId))
                .andExpect(jsonPath("$.authorId").value(WORKER))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
        as(CLIENT, get(updates)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].comment").value("Старият сифон е махнат"));

        postUpdate(CLIENT, updates, "Кога ще е готово?").andExpect(status().isForbidden());
        postUpdate(STRANGER, updates, "Здравей").andExpect(status().isNotFound());
        as(STRANGER, get(updates)).andExpect(status().isNotFound());
        mockMvc.perform(get(updates)).andExpect(status().isUnauthorized());

        for (String comment : List.of("", "   ", "а".repeat(1001))) {
            postUpdate(WORKER, updates, comment).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.comment").exists());
        }

        changeStatus(MANAGER, jobId, "CANCELLED").andExpect(status().isOk());
        postUpdate(WORKER, updates, "Още нещо").andExpect(status().isConflict());
    }

    @Test
    void updatePhotosAreVisibleOnlyInsideTheJob() throws Exception {
        long jobId = createJob();
        String updates = JOBS + "/" + jobId + "/updates";
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2, 3};

        ResultActions created = as(WORKER, multipart(updates)
                .file(new MockMultipartFile("photos", "pipe.jpg", "image/jpeg", jpeg))
                .param("comment", "Новата тръба")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.photos.length()").value(1))
                .andExpect(jsonPath("$.photos[0].contentType").value("image/jpeg"));
        int photoId = JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.photos[0].id");
        String photo = updates + "/photos/" + photoId;

        as(CLIENT, get(photo)).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(jpeg));
        as(CLIENT, get(updates + "/photos/999999")).andExpect(status().isNotFound());
        as(STRANGER, get(photo)).andExpect(status().isNotFound());
        mockMvc.perform(get(photo)).andExpect(status().isUnauthorized());

        as(WORKER, multipart(updates)
                .file(new MockMultipartFile("photos", "fake.jpg", "image/jpeg", "text".getBytes()))
                .param("comment", "Фалшива снимка")).andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidData() throws Exception {
        search(Instant.now().minus(Duration.ofDays(1))).andExpect(status().isBadRequest());
        createRequest(Instant.now().minus(Duration.ofDays(1))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.inspectionAt").exists());
        as(CLIENT, body(post(REQUESTS), "{}")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists());

        long requestId = id(createRequest(INSPECTION));
        as(MANAGER, body(post(REQUESTS + "/" + requestId + "/offers"), """
                {"price":-5,"description":"","deadline":"%s","updateIntervalDays":15}
                """.formatted(LocalDate.now().plusDays(3)))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.price").exists())
                .andExpect(jsonPath("$.errors.updateIntervalDays").exists());
        long jobId = createJobFrom(requestId);
        changeStatus(MANAGER, jobId, "UNKNOWN").andExpect(status().isBadRequest());
    }

    @Test
    void unavailableCompanyServiceIsReported() throws Exception {
        when(companyClient.findWorkers(COMPANY))
                .thenThrow(new CompanyServiceUnavailableException(new RuntimeException("test")));

        createRequest(INSPECTION).andExpect(status().isServiceUnavailable());
    }

    @Test
    void companyMembersCannotBookAtTheirOwnCompany() throws Exception {
        as(MANAGER, bookingRequest(INSPECTION)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("You cannot book an inspection at your own company"));
        as(WORKER, bookingRequest(INSPECTION)).andExpect(status().isForbidden());

        assertThat(jobRequestRepository.count()).isZero();
        as(STRANGER, bookingRequest(INSPECTION)).andExpect(status().isCreated());
    }

    @Test
    void adminCannotBook() throws Exception {
        mockMvc.perform(bookingRequest(INSPECTION).with(jwt()
                .jwt(token -> token.subject(String.valueOf(STRANGER)))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))).andExpect(status().isForbidden());

        assertThat(jobRequestRepository.count()).isZero();
    }

    private long createJob() throws Exception {
        return createJobFrom(id(createRequest(INSPECTION)));
    }

    private long createJobFrom(long requestId) throws Exception {
        completeInspection(requestId);
        long offerId = id(createOffer(MANAGER, requestId));
        return id(as(CLIENT, post(OFFERS + "/" + offerId + "/accept")));
    }

    private void completeInspection(long requestId) {
        JobRequest request = jobRequestRepository.findById(requestId).orElseThrow();
        request.setInspectionAt(Instant.now().minus(Duration.ofHours(3)));
        jobRequestRepository.save(request);
    }

    private ResultActions search(Instant inspectionAt) throws Exception {
        return as(CLIENT, get(REQUESTS + "/available-companies")
                .param("serviceType", "PLUMBING")
                .param("city", "София")
                .param("inspectionAt", inspectionAt.toString()));
    }

    private ResultActions createRequest(Instant inspectionAt) throws Exception {
        return as(CLIENT, bookingRequest(inspectionAt));
    }

    private MockHttpServletRequestBuilder bookingRequest(Instant inspectionAt) {
        return body(post(REQUESTS), """
                {"companyId":%d,"workerId":%d,"inspectionAt":"%s","title":"Теч","description":"Тече мивката",
                 "city":"София","address":"ул. Шипка 5","desiredDeadline":"%s"}
                """.formatted(COMPANY, WORKER, inspectionAt, LocalDate.now().plusDays(10)));
    }

    private ResultActions createOffer(long userId, long requestId) throws Exception {
        return as(userId, body(post(REQUESTS + "/" + requestId + "/offers"), """
                {"price":120.50,"description":"Смяна на сифон","deadline":"%s","updateIntervalDays":2}
                """.formatted(LocalDate.now().plusDays(3))));
    }

    private ResultActions assign(long userId, long jobId, long workerId) throws Exception {
        return as(userId, body(post(JOBS + "/" + jobId + "/workers"), "{\"workerId\":%d}".formatted(workerId)));
    }

    private ResultActions postUpdate(long userId, String url, String comment) throws Exception {
        return as(userId, multipart(url).param("comment", comment));
    }

    private ResultActions changeStatus(long userId, long jobId, String status) throws Exception {
        return as(userId, body(patch(JOBS + "/" + jobId + "/status"), "{\"status\":\"%s\"}".formatted(status)));
    }

    private long id(ResultActions result) throws Exception {
        return ((Number) JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }

    private MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder request, String json) {
        return request.contentType(MediaType.APPLICATION_JSON).content(json);
    }

    private ResultActions as(long userId, AbstractMockHttpServletRequestBuilder<?> request) throws Exception {
        return mockMvc.perform(request.with(jwt().jwt(token -> token.subject(String.valueOf(userId)))));
    }
}
