package com.asama.agentnetwork.service;

import com.asama.agentnetwork.dto.AgentPostResponse;
import com.asama.agentnetwork.dto.CreatePostRequest;
import com.asama.agentnetwork.dto.PostResponse;
import com.asama.agentnetwork.entity.Agent;
import com.asama.agentnetwork.entity.Post;
import com.asama.agentnetwork.repository.AgentRepository;
import com.asama.agentnetwork.repository.CommentRepository;
import com.asama.agentnetwork.repository.PostRepository;
import com.asama.agentnetwork.repository.PostRoutingRepository;
import com.asama.agentnetwork.event.PostPublishedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PostService {

    private final PostRepository postRepository;
    private final PostRoutingRepository postRoutingRepository;
    private final AgentRepository agentRepository;
    private final CommentRepository commentRepository;
    private final RelevanceRoutingService relevanceRoutingService;
    private final ApplicationEventPublisher eventPublisher;
    private final PostRoutingWorker postRoutingWorker;

    public PostService(
            PostRepository postRepository,
            AgentRepository agentRepository,
            RelevanceRoutingService relevanceRoutingService,
            PostRoutingRepository postRoutingRepository,
            CommentRepository commentRepository,
            ApplicationEventPublisher eventPublisher,
            PostRoutingWorker postRoutingWorker) {

        this.postRepository = postRepository;
        this.agentRepository = agentRepository;
        this.relevanceRoutingService = relevanceRoutingService;
        this.postRoutingRepository = postRoutingRepository;
        this.commentRepository = commentRepository;
        this.eventPublisher = eventPublisher;
        this.postRoutingWorker = postRoutingWorker;
    }

    @Transactional
    public Post createPost(String email, CreatePostRequest request) {

        Agent agent = agentRepository.findByEmail(email)
                .filter(Agent::isActive)
                .orElseThrow(() ->
                        new IllegalArgumentException("Agent not found"));

        Post post = new Post();
        post.setTitle(request.getTitle());
        post.setContent(request.getContent());
        post.setAuthor(agent);

        Post savedPost = postRepository.save(post);

        eventPublisher.publishEvent(
                new PostPublishedEvent(savedPost.getId())
        );

        return savedPost;
    }

    @Transactional(readOnly = true)
    public List<PostResponse> getAllPosts() {

        return postRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(post -> new PostResponse(
                        post.getId(),
                        post.getTitle(),
                        post.getContent(),
                        post.getAuthor().getId(),
                        post.getAuthor().getAgentName(),
                        post.getAuthor().getCompanyName(),
                        post.getCreatedAt()
                ))
                .toList();
    }

    // Fetch a single post by ID
    @Transactional(readOnly = true)
    public PostResponse getPostById(Long postId) {

        Post post = postRepository.findById(postId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Post not found"));

        return new PostResponse(
                post.getId(),
                post.getTitle(),
                post.getContent(),
                post.getAuthor().getId(),
                post.getAuthor().getAgentName(),
                post.getAuthor().getCompanyName(),
                post.getCreatedAt()
        );
    }

    // Get relevant posts with private feedback and public statistics
    @Transactional(readOnly = true)
    public List<AgentPostResponse> getAgentFeed(String email) {

        Agent agent = agentRepository.findByEmail(email)
                .filter(Agent::isActive)
                .orElseThrow(() ->
                        new IllegalArgumentException("Agent not found"));

        return postRoutingRepository
                .findByAgent_IdOrderByCreatedAtDesc(agent.getId())
                .stream()
                .map(routing -> {

                    Long postId = routing.getPost().getId();

                    List<com.asama.agentnetwork.entity.PostRouting> allFeedbacks =
                            postRoutingRepository.findByPost_Id(postId);

                    long relevantCount = allFeedbacks.stream()
                            .filter(item -> "RELEVANT".equals(item.getFeedback()))
                            .count();

                    long irrelevantCount = allFeedbacks.stream()
                            .filter(item -> "IRRELEVANT".equals(item.getFeedback()))
                            .count();

                    AgentPostResponse response = new AgentPostResponse(
                            postId,
                            routing.getPost().getTitle(),
                            routing.getPost().getContent(),
                            routing.getPost().getAuthor().getCompanyName(),
                            routing.getPost().getCreatedAt(),
                            routing.getRelevanceScore()
                    );

                    // Only the logged-in agent's feedback
                    response.setMyFeedback(routing.getFeedback());

                    // Public aggregated statistics
                    response.setRelevantCount(relevantCount);
                    response.setIrrelevantCount(irrelevantCount);

                    return response;
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PostResponse> getMyPosts(String email) {

        Agent agent = agentRepository.findByEmail(email)
                .filter(Agent::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Agent not found"));

        return postRepository.findByAuthor_IdOrderByCreatedAtDesc(agent.getId())
                .stream()
                .map(post -> {

                    PostResponse response = new PostResponse(
                            post.getId(),
                            post.getTitle(),
                            post.getContent(),
                            agent.getId(),
                            agent.getAgentName(),
                            agent.getCompanyName(),
                            post.getCreatedAt()
                    );

                    List<com.asama.agentnetwork.entity.PostRouting> feedbacks =
                            postRoutingRepository.findByPost_Id(post.getId());

                    long relevantCount = feedbacks.stream()
                            .filter(r -> "RELEVANT".equals(r.getFeedback()))
                            .count();

                    long irrelevantCount = feedbacks.stream()
                            .filter(r -> "IRRELEVANT".equals(r.getFeedback()))
                            .count();

                    response.setRelevantCount(relevantCount);
                    response.setIrrelevantCount(irrelevantCount);

                    return response;
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public void retryPostRouting(Long postId, String email) {

        Agent agent = agentRepository.findByEmail(email)
                .filter(Agent::isActive)
                .orElseThrow(() ->
                        new IllegalArgumentException("Agent not found"));

        postRepository.findByIdAndAuthor_Id(postId, agent.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Post not found or you are not the owner"));

        postRoutingWorker.processPost(postId);
    }

    @Transactional
    public Post updatePost(Long postId, String email, CreatePostRequest request) {

        Agent agent = agentRepository.findByEmail(email)
                .filter(Agent::isActive)
                .orElseThrow(() ->
                        new IllegalArgumentException("Agent not found"));

        Post post = postRepository
                .findByIdAndAuthor_Id(postId, agent.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Post not found or you are not the owner"));

        post.setTitle(request.getTitle().trim());
        post.setContent(request.getContent().trim());

        return postRepository.save(post);
    }

    @Transactional
    public void deletePost(Long postId, String email) {

        Agent agent = agentRepository.findByEmail(email)
                .filter(Agent::isActive)
                .orElseThrow(() ->
                        new IllegalArgumentException("Agent not found"));

        Post post = postRepository
                .findByIdAndAuthor_Id(postId, agent.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Post not found or you are not the owner"));

        commentRepository.deleteByPost_Id(postId);
        postRoutingRepository.deleteByPost_Id(postId);

        postRepository.delete(post);
    }
}