package com.asama.agentnetwork.service;

import com.asama.agentnetwork.entity.Agent;
import com.asama.agentnetwork.entity.Post;
import com.asama.agentnetwork.entity.Subscription;
import com.asama.agentnetwork.repository.AgentRepository;
import com.asama.agentnetwork.repository.PostRepository;
import com.asama.agentnetwork.repository.PostRoutingRepository;
import com.asama.agentnetwork.repository.SubscriptionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class RoutingContextService {

    private final PostRepository postRepository;
    private final AgentRepository agentRepository;
    private final PostRoutingRepository postRoutingRepository;
    private final SubscriptionRepository subscriptionRepository;

    public RoutingContextService(
            PostRepository postRepository,
            AgentRepository agentRepository,
            PostRoutingRepository postRoutingRepository,
            SubscriptionRepository subscriptionRepository) {

        this.postRepository = postRepository;
        this.agentRepository = agentRepository;
        this.postRoutingRepository = postRoutingRepository;
        this.subscriptionRepository = subscriptionRepository;
    }

    @Transactional(readOnly = true)
    public RoutingContext loadContext(Long postId) {

        Post post = postRepository.findById(postId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Post not found"));

        Long authorId = post.getAuthor().getId();

        List<AgentCandidate> candidates = agentRepository.findAll()
                .stream()
                .filter(Agent::isActive)

                // Exclude same company
                .filter(agent -> agent.getCompanyName() == null
                        || post.getAuthor().getCompanyName() == null
                        || !agent.getCompanyName().trim()
                        .equalsIgnoreCase(
                                post.getAuthor().getCompanyName().trim()
                        ))

                // Exclude post author
                .filter(agent -> !agent.getId().equals(authorId))

                // Exclude already routed agents
                .filter(agent -> !postRoutingRepository
                        .existsByPost_IdAndAgent_Id(
                                postId, agent.getId()))

                // Load interests and active subscriptions
                .map(agent -> {

                    Set<String> preferences = new HashSet<>();

                    if (agent.getInterests() != null) {
                        preferences.addAll(agent.getInterests());
                    }

                    List<Subscription> subscriptions =
                            subscriptionRepository
                                    .findByAgent_IdAndActiveTrue(agent.getId());

                    for (Subscription subscription : subscriptions) {
                        preferences.add(subscription.getKeyword());
                    }

                    return new AgentCandidate(
                            agent.getId(),
                            agent.getAgentName(),
                            agent.getCompanyName(),
                            agent.getIndustry(),
                            preferences
                    );
                })

                // Agent must have at least one preference
                .filter(candidate -> !candidate.interests().isEmpty())

                .toList();

        return new RoutingContext(
                post.getId(),
                post.getTitle(),
                post.getContent(),
                authorId,
                candidates
        );
    }

    public record AgentCandidate(
            Long agentId,
            String agentName,
            String companyName,
            String industry,
            Set<String> interests
    ) {}

    public record RoutingContext(
            Long postId,
            String title,
            String content,
            Long authorId,
            List<AgentCandidate> candidates
    ) {}
}