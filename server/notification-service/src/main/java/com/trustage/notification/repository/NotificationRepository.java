package com.trustage.notification.repository;

import com.trustage.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long>{

    List<Notification> findTop50ByUserIdOrderByCreatedAtDesc(Long userId);

    Long countByUserIdAndReadFalse(Long userId);

    List<Notification> findAllByUserIdAndReadFalse(Long userId);

    @Query("select n.userId from Notification n where n.eventId = :eventId")
    Set<Long> findUserIdsByEventId(UUID eventId);
}
