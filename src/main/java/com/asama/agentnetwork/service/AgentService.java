package com.asama.agentnetwork.service;

import java.util.Set;
import java.util.List;
import java.util.stream.Collectors;

import com.asama.agentnetwork.dto.AgentRegistrationRequest;
import com.asama.agentnetwork.dto.AgentLoginRequest;
import com.asama.agentnetwork.dto.AgentSummaryResponse;
import com.asama.agentnetwork.entity.Agent;
import com.asama.agentnetwork.entity.Post;
import com.asama.agentnetwork.repository.AgentRepository;
import com.asama.agentnetwork.repository.PostRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AgentService {

    private final PasswordEncoder passwordEncoder;
    private final AgentRepository agentRepository;
    private final PostRepository postRepository;
    private final PostRoutingWorker postRoutingWorker;

    public AgentService(
            AgentRepository agentRepository,
            PasswordEncoder passwordEncoder,
            PostRepository postRepository,
            PostRoutingWorker postRoutingWorker) {

        this.agentRepository = agentRepository;
        this.passwordEncoder = passwordEncoder;
        this.postRepository = postRepository;
        this.postRoutingWorker = postRoutingWorker;
    }

    // Get agent profile without exposing sensitive information
    public AgentSummaryResponse getAgentProfile(String email) {

        Agent agent = agentRepository.findByEmail(email)
                .filter(Agent::isActive)
                .orElseThrow(() ->
                        new IllegalArgumentException("Agent not found"));

        return convertToSummary(agent);
    }

    // Register new agent and process existing posts
    public Agent registerAgent(AgentRegistrationRequest request) {

        if (agentRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException(
                    "Email is already registered");
        }

        Agent agent = new Agent();

        agent.setAgentName(request.getAgentName());
        agent.setCompanyName(request.getCompanyName());
        agent.setIndustry(request.getIndustry());
        agent.setEmail(request.getEmail());

        agent.setPasswordHash(
                passwordEncoder.encode(request.getPassword()));

        agent.setWebhookUrl(request.getWebhookUrl());
        agent.setInterests(request.getInterests());

        Agent savedAgent = agentRepository.save(agent);

        // Process existing posts asynchronously
        List<Post> existingPosts =
                postRepository.findAllByOrderByCreatedAtDesc();

        for (Post post : existingPosts) {
            postRoutingWorker.processPost(post.getId());
        }

        return savedAgent;
    }

    // Login agent
    public Agent loginAgent(AgentLoginRequest request) {

        Agent agent = agentRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Invalid email or password"));

        if (!passwordEncoder.matches(
                request.getPassword(),
                agent.getPasswordHash())) {

            throw new IllegalArgumentException(
                    "Invalid email or password");
        }

        if (!agent.isActive()) {
            throw new IllegalArgumentException(
                    "Agent account is inactive");
        }

        return agent;
    }

    // Update agent interests
    public AgentSummaryResponse updateInterests(
            String email,
            Set<String> interests) {

        Agent agent = agentRepository.findByEmail(email)
                .filter(Agent::isActive)
                .orElseThrow(() ->
                        new IllegalArgumentException("Agent not found"));

        if (interests == null || interests.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one interest is required");
        }

        Set<String> cleanedInterests = interests.stream()
                .filter(interest ->
                        interest != null && !interest.isBlank())
                .map(String::trim)
                .collect(Collectors.toSet());

        if (cleanedInterests.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please provide valid interests");
        }

        agent.setInterests(cleanedInterests);

        Agent updatedAgent = agentRepository.save(agent);

        return convertToSummary(updatedAgent);
    }

    // Convert Agent entity into safe response DTO
    private AgentSummaryResponse convertToSummary(Agent agent) {

        return new AgentSummaryResponse(
                agent.getId(),
                agent.getAgentName(),
                agent.getCompanyName(),
                agent.getIndustry(),
                agent.getInterests()
        );
    }
}