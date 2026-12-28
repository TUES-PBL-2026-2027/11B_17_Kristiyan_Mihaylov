package com.trustage.notification.service;

import com.trustage.notification.dto.response.NotificationResponse;
import com.trustage.notification.dto.response.UnreadCountResponse;
import com.trustage.notification.entity.Notification;
import com.trustage.notification.event.NotificationEvent;
import com.trustage.notification.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class NotificationServiceImplementation implements NotificationService{
    private final NotificationRepository notificationRepository;

    public NotificationServiceImplementation(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> getMine(Long userId) {
        return this.notificationRepository.findTop50ByUserIdOrderByCreatedAtDesc(userId)
            .stream()
            .map(NotificationResponse::from)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UnreadCountResponse countUnread(Long userId) {
        return new UnreadCountResponse(notificationRepository.countByUserIdAndReadFalse(userId));
    }

    @Override
    @Transactional
    public void markAllAsRead(Long userId) {
        notificationRepository.findAllByUserIdAndReadFalse(userId)
            .forEach(notification -> notification.setRead(true));
    }

    @Override
    @Transactional
    public void create(NotificationEvent event) {
        Set<Long> alreadyNotified = notificationRepository.findUserIdsByEventId(event.eventId());

        List<Notification> notifications = event.recipientIds()
            .stream()
            .filter(recipientId -> !alreadyNotified.contains(recipientId))
            .map(recipientId -> toNotification(event, recipientId))
            .toList();

        notificationRepository.saveAll(notifications);
    }

    private Notification toNotification(NotificationEvent event, Long recipientId) {
        Notification notification = new Notification();
        notification.setEventId(event.eventId());
        notification.setUserId(recipientId);
        notification.setType(event.type());
        notification.setJobId(event.jobId());
        notification.setJobRequestId(event.jobRequestId());
        return notification;
    }
}
