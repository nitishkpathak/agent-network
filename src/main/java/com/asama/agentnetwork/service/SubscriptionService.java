package com.asama.agentnetwork.service;

import com.asama.agentnetwork.dto.SubscriptionRequest;
import com.asama.agentnetwork.entity.Agent;
import com.asama.agentnetwork.entity.Subscription;
import com.asama.agentnetwork.repository.AgentRepository;
import com.asama.agentnetwork.repository.SubscriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final AgentRepository agentRepository;

    public SubscriptionService(
            SubscriptionRepository subscriptionRepository,
            AgentRepository agentRepository) {
        this.subscriptionRepository = subscriptionRepository;
        this.agentRepository = agentRepository;
    }

    @Transactional
    public Subscription createSubscription(
            Long agentId,
            SubscriptionRequest request) {

        Agent agent = agentRepository.findById(agentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Agent not found"));

        String keyword = request.getKeyword().trim();

        if (subscriptionRepository
                .existsByAgent_IdAndKeywordIgnoreCase(agentId, keyword)) {
            throw new IllegalArgumentException(
                    "You are already subscribed to this keyword");
        }

        Subscription subscription = new Subscription();
        subscription.setAgent(agent);
        subscription.setKeyword(keyword);
        subscription.setActive(true);

        return subscriptionRepository.save(subscription);
    }

    public List<Subscription> getMySubscriptions(Long agentId) {
        return subscriptionRepository
                .findByAgent_IdOrderByCreatedAtDesc(agentId);
    }

    @Transactional
    public Subscription updateSubscriptionStatus(
            Long agentId,
            Long subscriptionId,
            boolean active) {

        Subscription subscription = subscriptionRepository
                .findByIdAndAgent_Id(subscriptionId, agentId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Subscription not found"));

        subscription.setActive(active);

        return subscriptionRepository.save(subscription);
    }

    @Transactional
    public void deleteSubscription(Long agentId, Long subscriptionId) {

        Subscription subscription = subscriptionRepository
                .findByIdAndAgent_Id(subscriptionId, agentId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Subscription not found"));

        subscriptionRepository.delete(subscription);
    }
}