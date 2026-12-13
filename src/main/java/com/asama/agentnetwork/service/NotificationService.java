package com.asama.agentnetwork.service;

import com.asama.agentnetwork.entity.Agent;
import com.asama.agentnetwork.entity.Notification;
import com.asama.agentnetwork.entity.PostRouting;
import com.asama.agentnetwork.repository.ActivityNotificationRepository;
import com.asama.agentnetwork.repository.AgentRepository;
import com.asama.agentnetwork.repository.PostRoutingRepository;
import com.asama.agentnetwork.entity.Comment;
import com.asama.agentnetwork.entity.Post;
import com.asama.agentnetwork.entity.NotificationType;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    private final PostRoutingRepository postRoutingRepository;
    private final ActivityNotificationRepository activityNotificationRepository;
    private final AgentRepository agentRepository;

    public NotificationService(
            PostRoutingRepository postRoutingRepository,
            ActivityNotificationRepository activityNotificationRepository,
            AgentRepository agentRepository) {

        this.postRoutingRepository = postRoutingRepository;
        this.activityNotificationRepository = activityNotificationRepository;
        this.agentRepository = agentRepository;
    }

    // Get both routing and activity notifications
    @Transactional(readOnly = true)
    public Map<String, Object> getMyNotifications(String email) {

        Agent agent = agentRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("Agent not found"));

        List<Map<String, Object>> items = new ArrayList<>();

        // 1. Existing PostRouting notifications
        List<PostRouting> routingNotifications =
                postRoutingRepository
                        .findByAgent_IdOrderByCreatedAtDesc(agent.getId());

        for (PostRouting notification : routingNotifications) {

            Map<String, Object> item = new LinkedHashMap<>();

            item.put("notificationId", notification.getId());
            item.put("notificationType", "POST_ROUTING");
            item.put("type", "POST_ROUTING");

            item.put("postId", notification.getPost().getId());
            item.put("postTitle", notification.getPost().getTitle());

            item.put("actorName",
                    notification.getPost().getAuthor().getAgentName());

            item.put("publisherName",
                    notification.getPost().getAuthor().getAgentName());

            item.put("relevanceScore", notification.getRelevanceScore());
            item.put("read", notification.isRead());
            item.put("status", notification.getStatus());
            item.put("createdAt", notification.getCreatedAt());

            items.add(item);
        }

        // 2. New activity notifications
        List<Notification> activityNotifications =
                activityNotificationRepository
                        .findByRecipient_IdOrderByCreatedAtDesc(agent.getId());

        for (Notification notification : activityNotifications) {

            Map<String, Object> item = new LinkedHashMap<>();

            item.put("notificationId", notification.getId());
            item.put("notificationType", "ACTIVITY");
            item.put("type", notification.getType().name());

            item.put("actorName",
                    notification.getActor().getAgentName());

            item.put("postId", notification.getPost().getId());
            item.put("postTitle", notification.getPost().getTitle());

            item.put("commentId",
                    notification.getComment() != null
                            ? notification.getComment().getId()
                            : null);

            item.put("message", notification.getMessage());
            item.put("read", notification.isRead());
            item.put("createdAt", notification.getCreatedAt());

            items.add(item);
        }

        // 3. Sort latest notifications first
        items.sort(
                Comparator.comparing(
                        (Map<String, Object> item) ->
                                (java.time.LocalDateTime) item.get("createdAt"),
                        Comparator.nullsLast(Comparator.reverseOrder())
                )
        );

        // 4. Combined unread count
        long routingUnread =
                postRoutingRepository
                        .countByAgent_IdAndReadFalse(agent.getId());

        long activityUnread =
                activityNotificationRepository
                        .countByRecipient_IdAndReadFalse(agent.getId());

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("unreadCount", routingUnread + activityUnread);
        response.put("notifications", items);

        return response;
    }

    // Mark notification as read
    @Transactional
    public Map<String, Object> markAsRead(
            String email,
            Long notificationId,
            String notificationType) {

        Agent agent = agentRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("Agent not found"));

        if ("POST_ROUTING".equals(notificationType)) {

            PostRouting notification = postRoutingRepository
                    .findByIdAndAgent_Id(notificationId, agent.getId())
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Notification not found"));

            notification.setRead(true);
            postRoutingRepository.save(notification);

        } else if ("ACTIVITY".equals(notificationType)) {

            Notification notification = activityNotificationRepository
                    .findByIdAndRecipient_Id(notificationId, agent.getId())
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Notification not found"));

            notification.setRead(true);
            activityNotificationRepository.save(notification);

        } else {
            throw new IllegalArgumentException(
                    "Invalid notification type");
        }

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("message", "Notification marked as read");
        response.put("notificationId", notificationId);
        response.put("notificationType", notificationType);
        response.put("read", true);

        return response;
    }

    // Mark all notifications as read
    @Transactional
    public Map<String, Object> markAllAsRead(String email) {

        Agent agent = agentRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("Agent not found"));

        // Mark all PostRouting notifications as read
        int routingUpdated =
                postRoutingRepository.markAllAsRead(agent.getId());

        // Mark all Activity notifications as read
        int activityUpdated =
                activityNotificationRepository.markAllAsRead(agent.getId());

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("message", "All notifications marked as read");
        response.put("updatedCount", routingUpdated + activityUpdated);
        response.put("unreadCount", 0);

        return response;
    }

    // Create activity notification
    @Transactional
    public void createActivityNotification(
            Agent recipient,
            Agent actor,
            NotificationType type,
            Post post,
            Comment comment,
            String message) {

        // Do not notify yourself
        if (recipient == null || actor == null
                || recipient.getId().equals(actor.getId())) {
            return;
        }

        Notification notification = new Notification();

        notification.setRecipient(recipient);
        notification.setActor(actor);
        notification.setType(type);
        notification.setPost(post);
        notification.setComment(comment);
        notification.setMessage(message);
        notification.setRead(false);

        activityNotificationRepository.save(notification);
    }
}