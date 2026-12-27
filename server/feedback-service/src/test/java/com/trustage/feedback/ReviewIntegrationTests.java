package com.trustage.feedback;

import com.trustage.feedback.client.JobClient;
import com.trustage.feedback.client.JobInfo;
import com.trustage.feedback.client.JobStatus;
import com.trustage.feedback.entity.Review;
import com.trustage.feedback.exception.JobServiceUnavailableException;
import com.trustage.feedback.repository.ReviewRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class ReviewIntegrationTests {
    private static final String URL = "/api/v1/reviews";
    private static final long CLIENT = 1;
    private static final long STRANGER = 4;
    private static final long COMPANY = 7;
    private static final long JOB = 10;
    private static final long SECOND_JOB = 11;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ReviewRepository reviewRepository;
    @MockitoBean
    private JobClient jobClient;

    @BeforeEach
    void setUp() {
        reviewRepository.deleteAll();
        jobIs(JOB, JobStatus.COMPLETED);
        jobIs(SECOND_JOB, JobStatus.COMPLETED);
    }

    @Test
    void clientReviewsCompanyOfCompletedJob() throws Exception {
        create(CLIENT, JOB, 5).andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.jobId").value(JOB))
                .andExpect(jsonPath("$.companyId").value(COMPANY))
                .andExpect(jsonPath("$.clientId").value(CLIENT))
                .andExpect(jsonPath("$.rating").value(5))
                .andExpect(jsonPath("$.comment").value("Супер"));
    }

    @ParameterizedTest
    @EnumSource(value = JobStatus.class, names = "COMPLETED", mode = EnumSource.Mode.EXCLUDE)
    void unfinishedJobCannotBeReviewed(JobStatus status) throws Exception {
        jobIs(JOB, status);

        create(CLIENT, JOB, 1).andExpect(status().isConflict());
        assertThat(reviewRepository.count()).isZero();
    }

    @Test
    void foreignOrMissingJobCannotBeReviewed() throws Exception {
        create(STRANGER, JOB, 1).andExpect(status().isNotFound());
        create(CLIENT, 99, 1).andExpect(status().isNotFound());
        assertThat(reviewRepository.count()).isZero();
    }

    @Test
    void jobIsReviewedOnlyOnce() throws Exception {
        create(CLIENT, JOB, 5).andExpect(status().isCreated());

        create(CLIENT, JOB, 1).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Job 10 is already reviewed"));
        create(CLIENT, SECOND_JOB, 4).andExpect(status().isCreated());
    }

    @Test
    void everyoneSeesCompanyReviewsAndRating() throws Exception {
        create(CLIENT, JOB, 5);
        create(CLIENT, SECOND_JOB, 4);

        as(STRANGER, get(URL).param("companyId", "7"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].rating").value(4));
        as(STRANGER, get(URL + "/rating").param("companyId", "7"))
                .andExpect(jsonPath("$.averageRating").value(4.5))
                .andExpect(jsonPath("$.reviewCount").value(2));
        as(CLIENT, get(URL + "/my")).andExpect(jsonPath("$.length()").value(2));
        as(STRANGER, get(URL + "/my")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void newCompanyHasNoRating() throws Exception {
        as(CLIENT, get(URL + "/rating").param("companyId", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").isEmpty())
                .andExpect(jsonPath("$.reviewCount").value(0));
        as(CLIENT, get(URL).param("companyId", "7")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void rejectsInvalidData() throws Exception {
        create(CLIENT, JOB, 0).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.rating").exists());
        create(CLIENT, JOB, 6).andExpect(status().isBadRequest());
        as(CLIENT, body("{}")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.jobId").exists());
        as(CLIENT, body("{\"jobId\":10,\"rating\":5}")).andExpect(status().isCreated());
    }

    @Test
    void databaseRejectsRatingOutsideRange() {
        Review review = new Review();
        review.setJobId(JOB);
        review.setCompanyId(COMPANY);
        review.setClientId(CLIENT);
        review.setRating(6);

        assertThatThrownBy(() -> reviewRepository.save(review)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void unavailableJobServiceIsReported() throws Exception {
        when(jobClient.findJob(JOB)).thenThrow(new JobServiceUnavailableException(new RuntimeException("test")));

        create(CLIENT, JOB, 5).andExpect(status().isServiceUnavailable());
    }

    private void jobIs(long jobId, JobStatus status) {
        when(jobClient.findJob(jobId)).thenReturn(Optional.of(new JobInfo(jobId, CLIENT, COMPANY, status)));
    }

    private ResultActions create(long userId, long jobId, int rating) throws Exception {
        return as(userId, body("{\"jobId\":%d,\"rating\":%d,\"comment\":\"Супер\"}".formatted(jobId, rating)));
    }

    private MockHttpServletRequestBuilder body(String json) {
        return post(URL).contentType(MediaType.APPLICATION_JSON).content(json);
    }

    private ResultActions as(long userId, MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(jwt().jwt(token -> token.subject(String.valueOf(userId)))));
    }
}
