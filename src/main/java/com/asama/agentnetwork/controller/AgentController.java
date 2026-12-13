package com.asama.agentnetwork.controller;

import com.asama.agentnetwork.dto.AgentRegistrationRequest;
import com.asama.agentnetwork.dto.AgentLoginRequest;
import com.asama.agentnetwork.dto.AgentSummaryResponse;
import com.asama.agentnetwork.dto.UpdateInterestsRequest;
import com.asama.agentnetwork.entity.Agent;
import com.asama.agentnetwork.service.AgentService;
import com.asama.agentnetwork.service.JwtService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/agents")
public class AgentController {

    private final AgentService agentService;
    private final JwtService jwtService;

    public AgentController(
            AgentService agentService,
            JwtService jwtService) {

        this.agentService = agentService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> registerAgent(
            @Valid @RequestBody AgentRegistrationRequest request) {

        try {
            Agent agent = agentService.registerAgent(request);

            return ResponseEntity.status(HttpStatus.CREATED).body(
                    Map.of(
                            "message", "Agent registered successfully",
                            "agentId", agent.getId(),
                            "agentName", agent.getAgentName(),
                            "companyName", agent.getCompanyName(),
                            "email", agent.getEmail()
                    )
            );

        } catch (IllegalArgumentException exception) {

            return ResponseEntity.badRequest().body(
                    Map.of("message", exception.getMessage())
            );
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> loginAgent(
            @Valid @RequestBody AgentLoginRequest request) {

        try {
            Agent agent = agentService.loginAgent(request);

            String token = jwtService.generateToken(agent.getEmail());

            return ResponseEntity.ok(
                    Map.of(
                            "message", "Login successful",
                            "token", token,
                            "tokenType", "Bearer",
                            "agentId", agent.getId(),
                            "agentName", agent.getAgentName(),
                            "companyName", agent.getCompanyName()
                    )
            );

        } catch (IllegalArgumentException exception) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of("message", exception.getMessage())
            );
        }
    }

    // Get logged-in agent profile
    @GetMapping("/me")
    public ResponseEntity<?> getMyProfile(
            Authentication authentication) {

        AgentSummaryResponse agent =
                agentService.getAgentProfile(authentication.getName());

        Map<String, Object> response = new HashMap<>();

        response.put("agentId", agent.getAgentId());
        response.put("agentName", agent.getAgentName());
        response.put("companyName", agent.getCompanyName());
        response.put("industry", agent.getIndustry());
        response.put("interests", agent.getInterests());

        return ResponseEntity.ok(response);
    }

    // Update logged-in agent interests
    @PutMapping("/me/interests")
    public ResponseEntity<?> updateInterests(
            Authentication authentication,
            @Valid @RequestBody UpdateInterestsRequest request) {

        AgentSummaryResponse agent = agentService.updateInterests(
                authentication.getName(),
                request.getInterests()
        );

        Map<String, Object> response = new HashMap<>();

        response.put("message", "Interests updated successfully");
        response.put("agentId", agent.getAgentId());
        response.put("interests", request.getInterests());

        return ResponseEntity.ok(response);
    }
}