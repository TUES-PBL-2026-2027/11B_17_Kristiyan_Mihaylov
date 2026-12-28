package com.trustage.job.live;

import com.trustage.job.TestcontainersConfiguration;
import com.trustage.job.client.CompanyClient;
import com.trustage.job.client.CompanyInfo;
import com.trustage.job.client.CompanyRole;
import com.trustage.job.client.CompanyStatus;
import com.trustage.job.event.JobEvent;
import com.trustage.job.event.JobEventType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class LiveSocketTests {
    private static final long CLIENT = 1;
    private static final long MANAGER = 2;
    private static final long WORKER = 3;
    private static final long COMPANY = 7;
    private static final JobEvent EVENT =
            new JobEvent(JobEventType.UPDATE_POSTED, 4L, 5L, COMPANY, Set.of(CLIENT));

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private TransactionTemplate transaction;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private CompanyClient companyClient;

    private final List<Connection> connections = new ArrayList<>();

    @BeforeEach
    void setUp() {
        when(jwtDecoder.decode(anyString())).thenThrow(new BadJwtException("bad token"));
        when(companyClient.findMyCompanies()).thenReturn(List.of(new CompanyInfo(COMPANY, CompanyStatus.APPROVED)));
        when(companyClient.findRole(COMPANY, MANAGER)).thenReturn(Optional.of(CompanyRole.MANAGER));
        when(companyClient.findRole(COMPANY, WORKER)).thenReturn(Optional.of(CompanyRole.WORKER));
    }

    @AfterEach
    void closeConnections() throws Exception {
        for (Connection connection : connections) {
            connection.session.close();
        }
    }

    @Test
    void onlyInterestedPeopleHearAboutTheChange() throws Exception {
        Connection client = signIn(CLIENT);
        Connection manager = signIn(MANAGER);
        Connection worker = signIn(WORKER);

        transaction.executeWithoutResult(status -> eventPublisher.publishEvent(EVENT));

        String expected = "{\"type\":\"UPDATE_POSTED\",\"jobRequestId\":4,\"jobId\":5}";
        assertThat(client.nextMessage()).isEqualTo(expected);
        assertThat(manager.nextMessage()).isEqualTo(expected);
        assertThat(worker.messages.poll(300, TimeUnit.MILLISECONDS)).isNull();
    }

    @Test
    void rolledBackChangeIsNotAnnounced() throws Exception {
        Connection client = signIn(CLIENT);

        transaction.executeWithoutResult(status -> {
            eventPublisher.publishEvent(EVENT);
            status.setRollbackOnly();
        });

        assertThat(client.messages.poll(300, TimeUnit.MILLISECONDS)).isNull();
    }

    @Test
    void badTokenClosesTheConnection() throws Exception {
        Connection connection = connect();

        connection.session.sendMessage(new TextMessage("forged"));

        assertThat(connection.closed.get(5, TimeUnit.SECONDS).getCode()).isEqualTo(4401);
        assertThat(connection.messages).isEmpty();
    }

    @Test
    void connectionEndsWhenTheTokenExpires() throws Exception {
        Connection connection = signIn(CLIENT, Instant.now().plusSeconds(1));

        assertThat(connection.closed.get(5, TimeUnit.SECONDS).getCode()).isEqualTo(4401);
    }

    private Connection signIn(long userId) throws Exception {
        return signIn(userId, Instant.now().plusSeconds(60));
    }

    private Connection signIn(long userId, Instant expiresAt) throws Exception {
        String token = "token-" + userId;
        Jwt jwt = Jwt.withTokenValue(token).header("alg", "RS256").subject(String.valueOf(userId))
                .issuedAt(Instant.now().minusSeconds(1)).expiresAt(expiresAt).build();
        doReturn(jwt).when(jwtDecoder).decode(token);

        Connection connection = connect();
        connection.session.sendMessage(new TextMessage(token));
        assertThat(connection.nextMessage()).contains("CONNECTED");
        return connection;
    }

    private Connection connect() throws Exception {
        Connection connection = new Connection();
        connection.session = new StandardWebSocketClient()
                .execute(connection, "ws://localhost:" + port + "/api/v1/live")
                .get(5, TimeUnit.SECONDS);
        connections.add(connection);
        return connection;
    }

    private static class Connection extends TextWebSocketHandler {
        private final BlockingQueue<String> messages = new LinkedBlockingQueue<>();
        private final CompletableFuture<CloseStatus> closed = new CompletableFuture<>();
        private WebSocketSession session;

        @Override
        protected void handleTextMessage(WebSocketSession session, TextMessage message) {
            messages.add(message.getPayload());
        }

        @Override
        public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
            closed.complete(status);
        }

        private String nextMessage() throws InterruptedException {
            return messages.poll(5, TimeUnit.SECONDS);
        }
    }
}
