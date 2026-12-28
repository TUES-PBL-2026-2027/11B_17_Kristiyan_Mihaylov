package com.trustage.notification;

import com.trustage.notification.entity.Notification;
import com.trustage.notification.entity.enums.NotificationType;
import com.trustage.notification.event.NotificationEvent;
import com.trustage.notification.event.NotificationEventListener;
import com.trustage.notification.repository.NotificationRepository;
import com.trustage.notification.service.NotificationService;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.kafka.KafkaContainer;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.doReturn;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class NotificationIntegrationTests {
    private static final String URL = "/api/v1/notifications";
    private static final long CLIENT = 5;
    private static final long WORKER = 7;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;
    @Autowired
    private NotificationService notificationService;
    @Autowired
    private KafkaContainer kafka;
    @Autowired
    private NotificationEventListener listener;
    @MockitoSpyBean
    private NotificationRepository notificationRepository;

    @BeforeEach
    void cleanDatabase() {
        notificationRepository.deleteAll();
    }

    @Test
    void messageFromKafkaBecomesNotificationForEveryRecipient() {
        kafkaTemplate.send("notifications", """
                {"eventId":"7b1f6f0e-3c55-4d7a-9f0e-2f7a4a5d9c11","occurredAt":"2026-12-28T10:15:30Z",\
                "type":"OFFER_ACCEPTED","jobRequestId":12,"jobId":3,"recipientIds":[5,7]}
                """);

        await().atMost(Duration.ofSeconds(30)).until(() -> notificationRepository.count() == 2);
        assertThat(notificationRepository.findAll())
                .allSatisfy(notification -> {
                    assertThat(notification.getType()).isEqualTo(NotificationType.OFFER_ACCEPTED);
                    assertThat(notification.getJobRequestId()).isEqualTo(12);
                    assertThat(notification.getJobId()).isEqualTo(3);
                    assertThat(notification.isRead()).isFalse();
                })
                .extracting(Notification::getUserId).containsExactlyInAnyOrder(CLIENT, WORKER);
    }

    @Test
    void notificationWithoutJobRequestIsSaved() throws Exception {
        kafkaTemplate.send("notifications", """
                {"eventId":"0d0f5f0c-52c5-4d0e-8a0b-6a3f5b1f7f21","occurredAt":"2026-12-28T10:15:30Z",\
                "type":"OFFER_ACCEPTED","recipientIds":[5]}
                """);

        await().atMost(Duration.ofSeconds(30)).until(() -> notificationRepository.count() == 1);
        as(CLIENT, get(URL)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("OFFER_ACCEPTED"))
                .andExpect(jsonPath("$[0].jobRequestId").isEmpty());
    }

    @Test
    void unreadableMessagesGoToTheDeadLetterTopicWithoutBlockingTheNext() {
        String unknownType = """
                {"eventId":"e1f7f3c2-90a4-4c39-8a55-2f3f0c6f1b01","type":"SOMETHING_NEW","jobRequestId":12,"recipientIds":[5]}""";
        String withoutEventId = """
                {"type":"JOB_STARTED","jobRequestId":12,"recipientIds":[5]}""";
        List<String> unreadable = List.of(unknownType, withoutEventId, "not json");
        unreadable.forEach(message -> kafkaTemplate.send("notifications", message));
        kafkaTemplate.send("notifications", """
                {"eventId":"e1f7f3c2-90a4-4c39-8a55-2f3f0c6f1b02","occurredAt":"2026-12-28T10:15:30Z",\
                "type":"JOB_STARTED","jobRequestId":12,"jobId":3,"recipientIds":[7]}
                """);

        await().atMost(Duration.ofSeconds(10)).until(() -> notificationRepository.count() == 1);
        assertThat(notificationRepository.findAll()).extracting(Notification::getUserId).containsExactly(WORKER);

        Map<String, Object> properties = Map.of(
                "bootstrap.servers", kafka.getBootstrapServers(),
                "group.id", "dead-letter-tests",
                "auto.offset.reset", "earliest");
        try (Consumer<String, String> consumer = new DefaultKafkaConsumerFactory<>(
                properties, new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            consumer.subscribe(List.of("notifications.DLT"));
            assertThat(KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(30), unreadable.size()))
                    .extracting(ConsumerRecord::value).containsExactlyElementsOf(unreadable);
        }
    }

    @Test
    void repeatedEventCreatesOneNotificationPerRecipient() {
        String message = """
                {"eventId":"5a3c1f0e-7f0b-4b52-9d62-0c1b8f0d3e44","occurredAt":"2026-12-28T10:15:30Z",\
                "type":"OFFER_ACCEPTED","jobRequestId":12,"jobId":3,"recipientIds":[5,7]}
                """;
        kafkaTemplate.send("notifications", message);
        kafkaTemplate.send("notifications", message);
        kafkaTemplate.send("notifications", """
                {"eventId":"c6e0a3b1-1d5e-4a55-8c0c-6f8e2b9d7a10","occurredAt":"2026-12-28T10:15:31Z",\
                "type":"JOB_STARTED","jobRequestId":12,"jobId":3,"recipientIds":[9]}
                """);

        await().atMost(Duration.ofSeconds(30)).until(() -> notificationRepository.countByUserIdAndReadFalse(9L) == 1);
        assertThat(notificationRepository.findAll())
                .extracting(Notification::getUserId).containsExactlyInAnyOrder(CLIENT, WORKER, 9L);
    }

    @Test
    void databaseRejectsDuplicatesThatPassTheCheck() {
        NotificationEvent event = new NotificationEvent(
                UUID.randomUUID(), Instant.now(), NotificationType.JOB_STARTED, 12L, 3L, Set.of(CLIENT, WORKER));
        listener.onEvent(event);
        doReturn(Set.of()).when(notificationRepository).findUserIdsByEventId(event.eventId());

        listener.onEvent(event);

        assertThat(notificationRepository.count()).isEqualTo(2);
    }

    @Test
    void otherDatabaseErrorsAreNotHidden() {
        NotificationEvent event = new NotificationEvent(
                null, Instant.now(), NotificationType.JOB_STARTED, 12L, 3L, Set.of(CLIENT));

        assertThatThrownBy(() -> listener.onEvent(event)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void everyoneSeesOnlyTheirNotificationsNewestFirst() throws Exception {
        create(NotificationType.OFFER_RECEIVED, null, CLIENT);
        create(NotificationType.JOB_STARTED, 3L, CLIENT);
        create(NotificationType.INSPECTION_BOOKED, null, WORKER);

        as(CLIENT, get(URL)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("JOB_STARTED"))
                .andExpect(jsonPath("$[0].jobId").value(3))
                .andExpect(jsonPath("$[1].type").value("OFFER_RECEIVED"));
        as(WORKER, get(URL)).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void readingClearsOnlyMyUnreadCount() throws Exception {
        create(NotificationType.OFFER_RECEIVED, null, CLIENT);
        create(NotificationType.JOB_STARTED, 3L, CLIENT);
        create(NotificationType.INSPECTION_BOOKED, null, WORKER);
        as(CLIENT, get(URL + "/unread-count")).andExpect(jsonPath("$.count").value(2));

        as(CLIENT, post(URL + "/read-all")).andExpect(status().isNoContent());

        as(CLIENT, get(URL + "/unread-count")).andExpect(jsonPath("$.count").value(0));
        as(CLIENT, get(URL)).andExpect(jsonPath("$[0].read").value(true));
        as(WORKER, get(URL + "/unread-count")).andExpect(jsonPath("$.count").value(1));
    }

    private void create(NotificationType type, Long jobId, long recipientId) {
        notificationService.create(new NotificationEvent(
                UUID.randomUUID(), Instant.now(), type, 12L, jobId, Set.of(recipientId)));
    }

    private ResultActions as(long userId, MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(jwt().jwt(token -> token.subject(String.valueOf(userId)))));
    }
}
