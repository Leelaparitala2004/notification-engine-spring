package com.cyepro.notification.repository;

import com.cyepro.notification.model.Notification;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface NotificationRepository extends MongoRepository<Notification, String> {
    Optional<Notification> findByEventId(String eventId);
    Optional<Notification> findByDedupeKey(String dedupeKey);
}