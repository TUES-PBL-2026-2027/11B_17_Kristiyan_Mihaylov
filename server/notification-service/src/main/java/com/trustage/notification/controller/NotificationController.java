package com.trustage.notification.controller;

import com.trustage.notification.config.CurrentUserId;
import com.trustage.notification.dto.response.NotificationResponse;
import com.trustage.notification.dto.response.UnreadCountResponse;
import com.trustage.notification.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    private final NotificationService notificationService;

    NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<List<NotificationResponse>> getMine(@CurrentUserId Long userId) {
        return ResponseEntity.ok(notificationService.getMine(userId));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<UnreadCountResponse> countUnread(@CurrentUserId Long userId) {
        return ResponseEntity.ok(notificationService.countUnread(userId));
    }

    @PostMapping("/read-all")
    public ResponseEntity<Void> markAllAsRead(@CurrentUserId Long userId) {
        notificationService.markAllAsRead(userId);
        return ResponseEntity.noContent().build();
    }
}
