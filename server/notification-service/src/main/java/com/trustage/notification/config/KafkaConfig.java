package com.trustage.notification.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.converter.JacksonJsonMessageConverter;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {
    public static final String NOTIFICATIONS_TOPIC = "notifications";
    private static final long RETRY_INTERVAL_MS = 5000;
    private static final long MAX_RETRIES = 60;

    @Bean
    NewTopic notificationsTopic() {
        return TopicBuilder.name(NOTIFICATIONS_TOPIC).partitions(1).replicas(1).build();
    }

    @Bean
    JacksonJsonMessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    DefaultErrorHandler errorHandler() {
        return new DefaultErrorHandler(new FixedBackOff(RETRY_INTERVAL_MS, MAX_RETRIES));
    }
}
