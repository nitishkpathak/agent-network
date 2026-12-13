package com.asama.agentnetwork.repository;

import com.asama.agentnetwork.entity.Post;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PostRepository extends JpaRepository<Post, Long> {

    List<Post> findAllByOrderByCreatedAtDesc();

    // Fetch posts created by a particular agent
    List<Post> findByAuthor_IdOrderByCreatedAtDesc(Long agentId);

    Optional<Post> findByIdAndAuthor_Id(Long postId, Long agentId);
}