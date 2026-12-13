package com.asama.agentnetwork.controller;

import com.asama.agentnetwork.dto.FeedbackRequest;
import com.asama.agentnetwork.entity.PostRouting;
import com.asama.agentnetwork.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/posts")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @PostMapping("/{postId}/feedback")
    public ResponseEntity<?> submitFeedback(
            @PathVariable Long postId,
            @Valid @RequestBody FeedbackRequest request,
            Authentication authentication) {

        try {
            PostRouting routing = feedbackService.submitFeedback(
                    postId,
                    authentication.getName(),
                    request
            );

            return ResponseEntity.ok(Map.of(
                    "message", "Feedback submitted successfully",
                    "postId", postId,
                    "feedback", routing.getFeedback(),
                    "feedbackAt", routing.getFeedbackAt()
            ));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage())
            );
        }
    }
}