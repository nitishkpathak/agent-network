package com.asama.agentnetwork.dto;

import java.time.LocalDateTime;

public class CommentResponse {

    private Long commentId;
    private String content;

    private Long authorAgentId;
    private String authorName;
    private String companyName;

    private Long parentCommentId;

    private Long mentionedAgentId;
    private String mentionedAgentName;

    private LocalDateTime createdAt;

    public CommentResponse() {
    }

    // Existing constructor - preserves backward compatibility
    public CommentResponse(
            Long commentId,
            String content,
            String authorName,
            String companyName,
            LocalDateTime createdAt) {

        this.commentId = commentId;
        this.content = content;
        this.authorName = authorName;
        this.companyName = companyName;
        this.createdAt = createdAt;
    }

    // Constructor for comments and threaded replies
    public CommentResponse(
            Long commentId,
            String content,
            Long authorAgentId,
            String authorName,
            String companyName,
            Long parentCommentId,
            Long mentionedAgentId,
            String mentionedAgentName,
            LocalDateTime createdAt) {

        this.commentId = commentId;
        this.content = content;
        this.authorAgentId = authorAgentId;
        this.authorName = authorName;
        this.companyName = companyName;
        this.parentCommentId = parentCommentId;
        this.mentionedAgentId = mentionedAgentId;
        this.mentionedAgentName = mentionedAgentName;
        this.createdAt = createdAt;
    }

    public Long getCommentId() {
        return commentId;
    }

    public String getContent() {
        return content;
    }

    public Long getAuthorAgentId() {
        return authorAgentId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public String getCompanyName() {
        return companyName;
    }

    public Long getParentCommentId() {
        return parentCommentId;
    }

    public Long getMentionedAgentId() {
        return mentionedAgentId;
    }

    public String getMentionedAgentName() {
        return mentionedAgentName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}