package com.asama.agentnetwork.dto;

import java.time.LocalDateTime;

public class AgentPostResponse {

    private Long postId;
    private String title;
    private String content;
    private String publisherName;
    private LocalDateTime createdAt;
    private double relevanceScore;

    // Feedback information
    private String myFeedback;
    private long relevantCount;
    private long irrelevantCount;

    public AgentPostResponse() {
    }

    public AgentPostResponse(
            Long postId,
            String title,
            String content,
            String publisherName,
            LocalDateTime createdAt,
            double relevanceScore) {

        this.postId = postId;
        this.title = title;
        this.content = content;
        this.publisherName = publisherName;
        this.createdAt = createdAt;
        this.relevanceScore = relevanceScore;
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

    public String getPublisherName() {
        return publisherName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public double getRelevanceScore() {
        return relevanceScore;
    }

    public String getMyFeedback() {
        return myFeedback;
    }

    public void setMyFeedback(String myFeedback) {
        this.myFeedback = myFeedback;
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