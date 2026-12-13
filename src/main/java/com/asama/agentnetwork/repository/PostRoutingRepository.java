package com.asama.agentnetwork.repository;

import com.asama.agentnetwork.entity.PostRouting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PostRoutingRepository extends JpaRepository<PostRouting, Long> {

    List<PostRouting> findByPost_Id(Long postId);

    List<PostRouting> findByAgent_Id(Long agentId);

    List<PostRouting> findByAgent_IdOrderByCreatedAtDesc(Long agentId);

    boolean existsByPost_IdAndAgent_Id(Long postId, Long agentId);

    Optional<PostRouting> findByPost_IdAndAgent_Id(Long postId, Long agentId);

    void deleteByPost_Id(Long postId);

    long count();

    long countByFeedbackIgnoreCase(String feedback);

    long countByFeedbackIsNotNull();

    long countByAgent_IdAndReadFalse(Long agentId);

    Optional<PostRouting> findByIdAndAgent_Id(Long id, Long agentId);

    @Modifying
    @Query("""
        UPDATE PostRouting p
        SET p.read = true
        WHERE p.agent.id = :agentId
        AND p.read = false
    """)
    int markAllAsRead(@Param("agentId") Long agentId);
}