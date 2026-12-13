package com.asama.agentnetwork.service;

import com.asama.agentnetwork.dto.FeedbackRequest;
import com.asama.agentnetwork.entity.Agent;
import com.asama.agentnetwork.entity.NotificationType;
import com.asama.agentnetwork.entity.Post;
import com.asama.agentnetwork.entity.PostRouting;
import com.asama.agentnetwork.repository.AgentRepository;
import com.asama.agentnetwork.repository.PostRoutingRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class FeedbackService {

    private final AgentRepository agentRepository;
    private final PostRoutingRepository postRoutingRepository;
    private final TopicPreferenceService topicPreferenceService;
    private final NotificationService notificationService;

    public FeedbackService(
            AgentRepository agentRepository,
            PostRoutingRepository postRoutingRepository,
            TopicPreferenceService topicPreferenceService,
            NotificationService notificationService) {

        this.agentRepository = agentRepository;
        this.postRoutingRepository = postRoutingRepository;
        this.topicPreferenceService = topicPreferenceService;
        this.notificationService = notificationService;
    }

    @Transactional
    public PostRouting submitFeedback(
            Long postId,
            String email,
            FeedbackRequest request) {

        Agent agent = agentRepository.findByEmail(email)
                .filter(Agent::isActive)
                .orElseThrow(() ->
                        new IllegalArgumentException("Agent not found"));

        PostRouting routing = postRoutingRepository
                .findByPost_IdAndAgent_Id(postId, agent.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "This post is not available in your feed"));

        String previousFeedback = routing.getFeedback();
        String newFeedback = request.getFeedback();

        // Update learning preferences only for first feedback
        if (previousFeedback == null) {
            topicPreferenceService.updateFromFeedback(
                    agent,
                    routing.getPost(),
                    newFeedback
            );
        }

        routing.setFeedback(newFeedback);
        routing.setFeedbackAt(LocalDateTime.now());

        PostRouting savedRouting =
                postRoutingRepository.save(routing);

        // Notify post author only when feedback is new or changed
        if (!newFeedback.equalsIgnoreCase(
                previousFeedback == null ? "" : previousFeedback)) {

            Post post = routing.getPost();

            notificationService.createActivityNotification(
                    post.getAuthor(),
                    agent,
                    NotificationType.POST_FEEDBACK,
                    post,
                    null,
                    agent.getAgentName()
                            + " marked your post as "
                            + newFeedback
            );
        }

        return savedRouting;
    }
}