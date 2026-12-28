package com.trustage.job.live;

import com.trustage.job.client.CompanyClient;
import com.trustage.job.service.CompanyAccess;
import jakarta.annotation.PreDestroy;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Component
public class LiveSocketHandler extends TextWebSocketHandler {
    static final CloseStatus TOKEN_NEEDED = new CloseStatus(4401, "A valid token is needed");
    private static final Duration LOGIN_TIMEOUT = Duration.ofSeconds(10);
    private static final int SEND_TIMEOUT_MS = 5000;
    private static final int SEND_BUFFER_BYTES = 64 * 1024;
    private static final String CLOSE_TASK = "closeTask";

    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor(
            Thread.ofPlatform().daemon().name("live-timer").factory());
    private final LiveConnections liveConnections;
    private final JwtDecoder jwtDecoder;
    private final CompanyClient companyClient;
    private final CompanyAccess companyAccess;

    LiveSocketHandler(LiveConnections liveConnections,
                      JwtDecoder jwtDecoder,
                      CompanyClient companyClient,
                      CompanyAccess companyAccess) {
        this.liveConnections = liveConnections;
        this.jwtDecoder = jwtDecoder;
        this.companyClient = companyClient;
        this.companyAccess = companyAccess;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        closeAfter(session, LOGIN_TIMEOUT);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        if (liveConnections.contains(session.getId())) {
            return;
        }

        try {
            Jwt token = jwtDecoder.decode(message.getPayload());
            Long userId = Long.valueOf(token.getSubject());
            Set<Long> managedCompanyIds = findManagedCompanies(userId, token);
            closeAfter(session, Duration.between(Instant.now(), token.getExpiresAt()));
            liveConnections.add(new LiveConnection(
                    new ConcurrentWebSocketSessionDecorator(session, SEND_TIMEOUT_MS, SEND_BUFFER_BYTES),
                    userId, managedCompanyIds));
        } catch (JwtException ex) {
            session.close(TOKEN_NEEDED);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        liveConnections.remove(session.getId());
        cancelClosing(session);
    }

    @PreDestroy
    void stopTimer() {
        timer.shutdownNow();
    }

    private Set<Long> findManagedCompanies(Long userId, Jwt token) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new JwtAuthenticationToken(token));
        SecurityContextHolder.setContext(context);

        try {
            return companyClient.findMyCompanies()
                    .stream()
                    .map(company -> company.id())
                    .filter(companyId -> companyAccess.canManage(userId, companyId))
                    .collect(Collectors.toSet());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void closeAfter(WebSocketSession session, Duration delay) {
        cancelClosing(session);
        Future<?> task = timer.schedule(() -> {
            session.close(TOKEN_NEEDED);
            return null;
        }, delay.toMillis(), TimeUnit.MILLISECONDS);
        session.getAttributes().put(CLOSE_TASK, task);
    }

    private void cancelClosing(WebSocketSession session) {
        if (session.getAttributes().remove(CLOSE_TASK) instanceof Future<?> task) {
            task.cancel(false);
        }
    }
}
