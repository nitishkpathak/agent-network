package com.asama.agentnetwork.repository;

import com.asama.agentnetwork.entity.AgentTopicPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AgentTopicPreferenceRepository
        extends JpaRepository<AgentTopicPreference, Long> {

    Optional<AgentTopicPreference> findByAgent_IdAndKeywordIgnoreCase(
            Long agentId,
            String keyword
    );

    List<AgentTopicPreference> findByAgent_Id(Long agentId);
}