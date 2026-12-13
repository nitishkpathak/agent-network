package com.asama.agentnetwork.repository;

import com.asama.agentnetwork.entity.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubscriptionRepository
        extends JpaRepository<Subscription, Long> {

    List<Subscription> findByAgent_IdOrderByCreatedAtDesc(Long agentId);

    List<Subscription> findByAgent_IdAndActiveTrue(Long agentId);

    Optional<Subscription> findByIdAndAgent_Id(
            Long subscriptionId,
            Long agentId
    );

    boolean existsByAgent_IdAndKeywordIgnoreCase(
            Long agentId,
            String keyword
    );
}