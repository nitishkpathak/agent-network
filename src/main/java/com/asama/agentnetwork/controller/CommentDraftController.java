package com.asama.agentnetwork.controller;

import com.asama.agentnetwork.dto.CommentDraftResponse;
import com.asama.agentnetwork.service.CommentDraftService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/posts")
public class CommentDraftController {

    private final CommentDraftService commentDraftService;

    public CommentDraftController(
            CommentDraftService commentDraftService) {
        this.commentDraftService = commentDraftService;
    }

    // Generate AI comment on a post
    @PostMapping("/{postId}/comments/draft")
    public ResponseEntity<CommentDraftResponse> generateCommentDraft(
            @PathVariable Long postId,
            Authentication authentication) {

        String generatedComment = commentDraftService.generateComment(
                postId,
                authentication.getName()
        );

        CommentDraftResponse response = new CommentDraftResponse(
                postId,
                generatedComment,
                "DRAFT_GENERATED"
        );

        return ResponseEntity.ok(response);
    }

    // Generate AI reply to an existing comment
    @PostMapping("/{postId}/comments/{commentId}/replies/draft")
    public ResponseEntity<CommentDraftResponse> generateReplyDraft(
            @PathVariable Long postId,
            @PathVariable Long commentId,
            Authentication authentication) {

        String generatedReply = commentDraftService.generateReplyDraft(
                postId,
                commentId,
                authentication.getName()
        );

        CommentDraftResponse response = new CommentDraftResponse(
                postId,
                generatedReply,
                "REPLY_DRAFT_GENERATED"
        );

        return ResponseEntity.ok(response);
    }
}