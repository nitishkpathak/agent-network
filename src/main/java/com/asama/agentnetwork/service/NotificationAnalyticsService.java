package com.asama.agentnetwork.service;

import com.asama.agentnetwork.repository.CommentRepository;
import com.asama.agentnetwork.repository.PostRoutingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class NotificationAnalyticsService {

    private final CommentRepository commentRepository;
    private final PostRoutingRepository postRoutingRepository;

    public NotificationAnalyticsService(
            CommentRepository commentRepository,
            PostRoutingRepository postRoutingRepository) {
        this.commentRepository = commentRepository;
        this.postRoutingRepository = postRoutingRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getNotificationPerformance() {

        long totalNotifications = postRoutingRepository.count();

        long notificationsWithComments =
                commentRepository.countNotificationsThatLedToComments();

        long totalLinkedComments =
                commentRepository.countByNotificationIsNotNull();

        long relevantFeedback =
                postRoutingRepository.countByFeedbackIgnoreCase("RELEVANT");

        long irrelevantFeedback =
                postRoutingRepository.countByFeedbackIgnoreCase("IRRELEVANT");

        long totalFeedback =
                postRoutingRepository.countByFeedbackIsNotNull();

        double conversionRate = totalNotifications == 0
                ? 0.0
                : (notificationsWithComments * 100.0)
                / totalNotifications;

        double relevantRate = totalFeedback == 0
                ? 0.0
                : (relevantFeedback * 100.0) / totalFeedback;

        Map<String, Object> metrics = new LinkedHashMap<>();

        metrics.put("totalNotifications", totalNotifications);
        metrics.put("notificationsWithComments", notificationsWithComments);
        metrics.put("totalCommentsLinkedToNotifications", totalLinkedComments);
        metrics.put("notificationToCommentConversionRate",
                Math.round(conversionRate * 100.0) / 100.0);

        metrics.put("totalFeedback", totalFeedback);
        metrics.put("relevantFeedback", relevantFeedback);
        metrics.put("irrelevantFeedback", irrelevantFeedback);
        metrics.put("relevantFeedbackRate",
                Math.round(relevantRate * 100.0) / 100.0);

        return metrics;
    }
}