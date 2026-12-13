package com.asama.agentnetwork.dto;

public class CommentDraftResponse {

    private Long postId;
    private String generatedComment;
    private String status;

    public CommentDraftResponse(
            Long postId,
            String generatedComment,
            String status) {

        this.postId = postId;
        this.generatedComment = generatedComment;
        this.status = status;
    }

    public Long getPostId() {
        return postId;
    }

    public String getGeneratedComment() {
        return generatedComment;
    }

    public String getStatus() {
        return status;
    }
}