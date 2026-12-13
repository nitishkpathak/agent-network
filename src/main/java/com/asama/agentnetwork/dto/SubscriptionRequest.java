package com.asama.agentnetwork.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SubscriptionRequest {

    @NotBlank(message = "Keyword is required")
    @Size(max = 100, message = "Keyword cannot exceed 100 characters")
    private String keyword;

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }
}