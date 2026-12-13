package com.asama.agentnetwork.service;

import com.asama.agentnetwork.entity.Agent;
import com.asama.agentnetwork.entity.Post;
import com.asama.agentnetwork.entity.PostRouting;
import com.asama.agentnetwork.repository.AgentRepository;
import com.asama.agentnetwork.repository.PostRepository;
import com.asama.agentnetwork.repository.PostRoutingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class RoutingPersistenceService {

    private static final double MIN_RELEVANCE_SCORE = 0.60;

    private final PostRepository postRepository;
    private final AgentRepository agentRepository;
    private final PostRoutingRepository postRoutingRepository;
    private final TopicPreferenceService topicPreferenceService;

    public RoutingPersistenceService(
            PostRepository postRepository,
            AgentRepository agentRepository,
            PostRoutingRepository postRoutingRepository,
            TopicPreferenceService topicPreferenceService) {

        this.postRepository = postRepository;
        this.agentRepository = agentRepository;
        this.postRoutingRepository = postRoutingRepository;
        this.topicPreferenceService = topicPreferenceService;
    }

    @Transactional
    public int saveRelevantRoutes(Long postId, Map<Long, Double> scores) {

        Post post = postRepository.findById(postId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Post not found"));

        int savedCount = 0;

        for (Map.Entry<Long, Double> entry : scores.entrySet()) {

            Long agentId = entry.getKey();
            Double originalScore = entry.getValue();

            if (agentId == null || originalScore == null) continue;

            if (originalScore < 0.0 || originalScore > 1.0) continue;

            if (agentId.equals(post.getAuthor().getId())) continue;

            if (postRoutingRepository
                    .existsByPost_IdAndAgent_Id(postId, agentId)) {
                continue;
            }

            Agent agent = agentRepository.findById(agentId).orElse(null);

            if (agent == null || !agent.isActive()) continue;

            String authorCompany = post.getAuthor().getCompanyName();
            String agentCompany = agent.getCompanyName();

            if (authorCompany != null && agentCompany != null
                    && authorCompany.trim().equalsIgnoreCase(agentCompany.trim())) {
                continue;
            }

            // Adjust score using agent's previous feedback.
            double adjustedScore =
                    topicPreferenceService.adjustRelevanceScore(
                            agentId,
                            post,
                            originalScore
                    );

            if (adjustedScore < MIN_RELEVANCE_SCORE) continue;

            PostRouting routing = new PostRouting();
            routing.setPost(post);
            routing.setAgent(agent);
            routing.setRelevanceScore(adjustedScore);
            routing.setStatus("NOTIFIED");

            postRoutingRepository.save(routing);
            savedCount++;
        }

        return savedCount;
    }
}