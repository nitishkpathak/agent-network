package com.asama.agentnetwork.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class FeedbackRequest {

    @NotBlank(message = "Feedback is required")
    @Pattern(
            regexp = "RELEVANT|IRRELEVANT",
            message = "Feedback must be RELEVANT or IRRELEVANT"
    )
    private String feedback;

    public String getFeedback() {
        return feedback;
    }

    public void setFeedback(String feedback) {
        this.feedback = feedback;
    }
}