package com.trustage.notification.service;

import com.trustage.notification.dto.response.NotificationResponse;
import com.trustage.notification.dto.response.UnreadCountResponse;
import com.trustage.notification.event.NotificationEvent;

import java.util.List;

public interface NotificationService {
    
    List<NotificationResponse> getMine(Long userId);

    UnreadCountResponse countUnread(Long userId);

    void markAllAsRead(Long userId);

    void create(NotificationEvent event);
}
