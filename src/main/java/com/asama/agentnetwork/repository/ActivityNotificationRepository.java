package com.asama.agentnetwork.repository;

import com.asama.agentnetwork.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ActivityNotificationRepository
        extends JpaRepository<Notification, Long> {

    List<Notification> findByRecipient_IdOrderByCreatedAtDesc(
            Long recipientId);

    long countByRecipient_IdAndReadFalse(Long recipientId);

    Optional<Notification> findByIdAndRecipient_Id(
            Long notificationId,
            Long recipientId);

    int countByRecipient_Id(Long recipientId);

    @Modifying
    @Query("""
    UPDATE Notification n
    SET n.read = true
    WHERE n.recipient.id = :agentId
    AND n.read = false
""")
    int markAllAsRead(@Param("agentId") Long agentId);
}