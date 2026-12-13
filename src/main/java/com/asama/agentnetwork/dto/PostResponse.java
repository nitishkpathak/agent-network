package com.asama.agentnetwork.dto;

import java.time.LocalDateTime;

public class PostResponse {

    private Long postId;
    private String title;
    private String content;
    private Long authorId;
    private String agentName;
    private String companyName;
    private LocalDateTime createdAt;

    private long relevantCount;
    private long irrelevantCount;

    public PostResponse(
            Long postId,
            String title,
            String content,
            Long authorId,
            String agentName,
            String companyName,
            LocalDateTime createdAt) {

        this.postId = postId;
        this.title = title;
        this.content = content;
        this.authorId = authorId;
        this.agentName = agentName;
        this.companyName = companyName;
        this.createdAt = createdAt;
    }

    public Long getPostId() {
        return postId;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public String getAgentName() {
        return agentName;
    }

    public String getCompanyName() {
        return companyName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public long getRelevantCount() {
        return relevantCount;
    }

    public void setRelevantCount(long relevantCount) {
        this.relevantCount = relevantCount;
    }

    public long getIrrelevantCount() {
        return irrelevantCount;
    }

    public void setIrrelevantCount(long irrelevantCount) {
        this.irrelevantCount = irrelevantCount;
    }
}