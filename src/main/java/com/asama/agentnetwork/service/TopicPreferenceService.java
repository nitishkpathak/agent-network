package com.asama.agentnetwork.service;

import com.asama.agentnetwork.entity.Agent;
import com.asama.agentnetwork.entity.AgentTopicPreference;
import com.asama.agentnetwork.entity.Post;
import com.asama.agentnetwork.repository.AgentTopicPreferenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Set;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class TopicPreferenceService {

    private static final double FEEDBACK_STEP = 0.20;
    private static final double MIN_PREFERENCE = -1.0;
    private static final double MAX_PREFERENCE = 1.0;

    private static final Set<String> STOP_WORDS = Set.of(
            "this", "that", "with", "from", "have", "will",
            "your", "about", "their", "they", "them", "what",
            "when", "where", "which", "while", "into", "been",
            "being", "also", "more", "some", "such", "than",
            "then", "there", "these", "those", "using",
            "business", "technology", "latest", "new", "for",
            "and", "the", "are", "was", "were", "you", "our"
    );

    private final AgentTopicPreferenceRepository preferenceRepository;

    public TopicPreferenceService(
            AgentTopicPreferenceRepository preferenceRepository) {
        this.preferenceRepository = preferenceRepository;
    }

    @Transactional
    public void updateFromFeedback(
            Agent agent,
            Post post,
            String feedback) {

        double change;

        if ("RELEVANT".equalsIgnoreCase(feedback)) {
            change = FEEDBACK_STEP;
        } else if ("IRRELEVANT".equalsIgnoreCase(feedback)) {
            change = -FEEDBACK_STEP;
        } else {
            return;
        }

        Set<String> topics = extractTopics(post);

        for (String topic : topics) {

            AgentTopicPreference preference =
                    preferenceRepository
                            .findByAgent_IdAndKeywordIgnoreCase(
                                    agent.getId(), topic
                            )
                            .orElseGet(() -> {
                                AgentTopicPreference newPreference =
                                        new AgentTopicPreference();
                                newPreference.setAgent(agent);
                                newPreference.setKeyword(topic);
                                return newPreference;
                            });

            double updatedScore = Math.max(
                    MIN_PREFERENCE,
                    Math.min(
                            MAX_PREFERENCE,
                            preference.getPreferenceScore() + change
                    )
            );

            preference.setPreferenceScore(updatedScore);
            preferenceRepository.save(preference);
        }
    }

    @Transactional(readOnly = true)
    public double adjustRelevanceScore(
            Long agentId,
            Post post,
            double originalScore) {

        Set<String> postTopics = extractTopics(post);

        List<AgentTopicPreference> preferences =
                preferenceRepository.findByAgent_Id(agentId);

        double totalPreference = 0.0;
        int matchedTopics = 0;

        for (AgentTopicPreference preference : preferences) {

            if (postTopics.contains(
                    preference.getKeyword().toLowerCase(Locale.ROOT))) {

                totalPreference += preference.getPreferenceScore();
                matchedTopics++;
            }
        }

        if (matchedTopics == 0) {
            return originalScore;
        }

        double averagePreference = totalPreference / matchedTopics;

        double adjustedScore =
                originalScore + (averagePreference * 0.20);

        return Math.max(0.0, Math.min(1.0, adjustedScore));
    }

    private Set<String> extractTopics(Post post) {

        String text = (post.getTitle() + " " + post.getContent())
                .toLowerCase(Locale.ROOT);

        return Arrays.stream(text.split("[^a-z0-9]+"))
                .filter(word -> word.length() > 3)
                .filter(word -> !STOP_WORDS.contains(word))
                .distinct()
                .limit(12)
                .collect(Collectors.toCollection(HashSet::new));
    }
}