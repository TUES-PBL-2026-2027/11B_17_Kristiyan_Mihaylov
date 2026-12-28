package com.trustage.job.config;

import com.trustage.job.live.LiveSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
@EnableAsync
public class WebSocketConfig implements WebSocketConfigurer {
    public static final String LIVE_PATH = "/api/v1/live";

    private final LiveSocketHandler liveSocketHandler;

    WebSocketConfig(LiveSocketHandler liveSocketHandler) {
        this.liveSocketHandler = liveSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(liveSocketHandler, LIVE_PATH).setAllowedOrigins("*");
    }
}
