package com.asama.agentnetwork.repository;

import com.asama.agentnetwork.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    List<Comment> findByPost_IdAndParentCommentIsNullOrderByCreatedAtAsc(
            Long postId);

    List<Comment> findByParentComment_IdOrderByCreatedAtAsc(
            Long parentCommentId);

    List<Comment> findByPost_IdOrderByCreatedAtAsc(Long postId);

    void deleteByPost_Id(Long postId);

    // Total comments linked to notifications
    long countByNotificationIsNotNull();

    // Unique notifications that resulted in at least one comment
    @Query("""
            SELECT COUNT(DISTINCT c.notification.id)
            FROM Comment c
            WHERE c.notification IS NOT NULL
            """)
    long countNotificationsThatLedToComments();
}