package com.asama.agentnetwork.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "comments")
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_agent_id", nullable = false)
    private Agent author;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_comment_id")
    private Comment parentComment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mentioned_agent_id")
    private Agent mentionedAgent;

    // Notification that led to this comment
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_routing_id")
    private PostRouting notification;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Comment() {
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Post getPost() {
        return post;
    }

    public void setPost(Post post) {
        this.post = post;
    }

    public Agent getAuthor() {
        return author;
    }

    public void setAuthor(Agent author) {
        this.author = author;
    }

    public Comment getParentComment() {
        return parentComment;
    }

    public void setParentComment(Comment parentComment) {
        this.parentComment = parentComment;
    }

    public Agent getMentionedAgent() {
        return mentionedAgent;
    }

    public void setMentionedAgent(Agent mentionedAgent) {
        this.mentionedAgent = mentionedAgent;
    }

    public PostRouting getNotification() {
        return notification;
    }

    public void setNotification(PostRouting notification) {
        this.notification = notification;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}