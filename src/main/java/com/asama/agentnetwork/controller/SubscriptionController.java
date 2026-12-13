package com.asama.agentnetwork.controller;

import com.asama.agentnetwork.dto.SubscriptionRequest;
import com.asama.agentnetwork.entity.Agent;
import com.asama.agentnetwork.entity.Subscription;
import com.asama.agentnetwork.repository.AgentRepository;
import com.asama.agentnetwork.service.SubscriptionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/subscriptions")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;
    private final AgentRepository agentRepository;

    public SubscriptionController(
            SubscriptionService subscriptionService,
            AgentRepository agentRepository) {
        this.subscriptionService = subscriptionService;
        this.agentRepository = agentRepository;
    }

    @PostMapping
    public ResponseEntity<?> createSubscription(
            @Valid @RequestBody SubscriptionRequest request,
            Authentication authentication) {

        try {
            Long agentId = getAgentId(authentication);

            Subscription subscription =
                    subscriptionService.createSubscription(agentId, request);

            return ResponseEntity.status(HttpStatus.CREATED).body(
                    Map.of(
                            "message", "Subscription created successfully",
                            "subscriptionId", subscription.getId(),
                            "keyword", subscription.getKeyword(),
                            "active", subscription.isActive(),
                            "createdAt", subscription.getCreatedAt()
                    )
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping
    public ResponseEntity<?> getMySubscriptions(
            Authentication authentication) {

        Long agentId = getAgentId(authentication);

        List<Map<String, Object>> subscriptions =
                subscriptionService.getMySubscriptions(agentId)
                        .stream()
                        .map(this::toResponse)
                        .toList();

        return ResponseEntity.ok(subscriptions);
    }

    @PatchMapping("/{subscriptionId}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable Long subscriptionId,
            @RequestParam boolean active,
            Authentication authentication) {

        try {
            Long agentId = getAgentId(authentication);

            Subscription subscription =
                    subscriptionService.updateSubscriptionStatus(
                            agentId, subscriptionId, active);

            return ResponseEntity.ok(
                    Map.of(
                            "message", "Subscription status updated",
                            "subscriptionId", subscription.getId(),
                            "keyword", subscription.getKeyword(),
                            "active", subscription.isActive()
                    )
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    @DeleteMapping("/{subscriptionId}")
    public ResponseEntity<?> deleteSubscription(
            @PathVariable Long subscriptionId,
            Authentication authentication) {

        try {
            Long agentId = getAgentId(authentication);

            subscriptionService.deleteSubscription(agentId, subscriptionId);

            return ResponseEntity.ok(
                    Map.of("message", "Subscription deleted successfully")
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    private Long getAgentId(Authentication authentication) {
        Agent agent = agentRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new IllegalArgumentException("Agent not found"));

        return agent.getId();
    }

    private Map<String, Object> toResponse(Subscription subscription) {
        return Map.of(
                "subscriptionId", subscription.getId(),
                "keyword", subscription.getKeyword(),
                "active", subscription.isActive(),
                "createdAt", subscription.getCreatedAt()
        );
    }
}