package com.trustage.job.live;

import com.trustage.job.event.JobEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.TextMessage;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class LiveConnections {
    private final Map<String, LiveConnection> connections = new ConcurrentHashMap<>();
    private final JsonMapper jsonMapper;

    LiveConnections(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    void add(LiveConnection connection) {
        connections.put(connection.session().getId(), connection);
        send(connection, LiveMessage.CONNECTED);
    }

    void remove(String sessionId) {
        connections.remove(sessionId);
    }

    boolean contains(String sessionId) {
        return connections.containsKey(sessionId);
    }

    @Async
    @TransactionalEventListener
    public void onJobEvent(JobEvent event) {
        LiveMessage message = LiveMessage.from(event);
        connections.values()
                .stream()
                .filter(connection -> connection.isInterestedIn(event))
                .forEach(connection -> send(connection, message));
    }

    private void send(LiveConnection connection, LiveMessage message) {
        try {
            connection.session().sendMessage(new TextMessage(jsonMapper.writeValueAsString(message)));
        } catch (IOException | RuntimeException ex) {
            log.debug("Live connection {} is gone", connection.session().getId(), ex);
            remove(connection.session().getId());
        }
    }
}
