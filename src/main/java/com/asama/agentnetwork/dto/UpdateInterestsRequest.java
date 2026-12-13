package com.asama.agentnetwork.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;

import java.util.Set;

public class UpdateInterestsRequest {

    @NotEmpty(message = "At least one interest is required")
    private Set<@NotBlank(message = "Interest cannot be blank") String> interests;

    public Set<String> getInterests() {
        return interests;
    }

    public void setInterests(Set<String> interests) {
        this.interests = interests;
    }
}