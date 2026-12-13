package com.asama.agentnetwork.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "agent_topic_preferences",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_agent_topic",
                        columnNames = {"agent_id", "keyword"}
                )
        }
)
public class AgentTopicPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_id", nullable = false)
    private Agent agent;

    @Column(nullable = false, length = 100)
    private String keyword;

    @Column(nullable = false)
    private double preferenceScore = 0.0;

    private LocalDateTime updatedAt;

    public AgentTopicPreference() {}

    @PrePersist
    @PreUpdate
    public void updateTimestamp() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Agent getAgent() {
        return agent;
    }

    public void setAgent(Agent agent) {
        this.agent = agent;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public double getPreferenceScore() {
        return preferenceScore;
    }

    public void setPreferenceScore(double preferenceScore) {
        this.preferenceScore = preferenceScore;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}