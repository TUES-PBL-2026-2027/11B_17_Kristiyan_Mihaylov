package com.trustage.notification.config;

import com.trustage.notification.event.DeadLetterRecoverer;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaListenerConfigurer;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.converter.JacksonJsonMessageConverter;
import org.springframework.util.backoff.ExponentialBackOff;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@Configuration
public class KafkaConfig {
    public static final String NOTIFICATIONS_TOPIC = "notifications";
    public static final String DEAD_LETTER_TOPIC = "notifications.DLT";
    private static final long INITIAL_RETRY_INTERVAL_MS = 1000;
    private static final double RETRY_MULTIPLIER = 2;
    private static final long MAX_RETRY_INTERVAL_MS = 30_000;
    private static final long MAX_RETRY_TIME_MS = 120_000;

    @Bean
    NewTopic notificationsTopic() {
        return TopicBuilder.name(NOTIFICATIONS_TOPIC).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic deadLetterTopic() {
        return TopicBuilder.name(DEAD_LETTER_TOPIC).partitions(1).replicas(1).build();
    }

    @Bean
    JacksonJsonMessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    KafkaListenerConfigurer listenerValidation(LocalValidatorFactoryBean validator) {
        return registrar -> registrar.setValidator(validator);
    }

    @Bean
    DefaultErrorHandler errorHandler(DeadLetterRecoverer deadLetterRecoverer) {
        ExponentialBackOff backOff = new ExponentialBackOff(INITIAL_RETRY_INTERVAL_MS, RETRY_MULTIPLIER);
        backOff.setMaxInterval(MAX_RETRY_INTERVAL_MS);
        backOff.setMaxElapsedTime(MAX_RETRY_TIME_MS);
        return new DefaultErrorHandler(deadLetterRecoverer, backOff);
    }
}
