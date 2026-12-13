package com.asama.agentnetwork.controller;

import com.asama.agentnetwork.dto.AgentPostResponse;
import com.asama.agentnetwork.dto.CreatePostRequest;
import com.asama.agentnetwork.dto.PostResponse;
import com.asama.agentnetwork.entity.Post;
import com.asama.agentnetwork.service.PostService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/v1/posts")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    // Create a new business post
    @PostMapping
    public ResponseEntity<?> createPost(
            @Valid @RequestBody CreatePostRequest request,
            Authentication authentication) {

        try {
            String validationError = validatePostContent(request);

            if (validationError != null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", validationError));
            }

            Post post = postService.createPost(
                    authentication.getName(), request);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Post published successfully");
            response.put("postId", post.getId());
            response.put("title", post.getTitle());
            response.put("content", post.getContent());
            response.put("createdAt", post.getCreatedAt());

            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // Get all posts
    @GetMapping
    public ResponseEntity<List<PostResponse>> getAllPosts() {

        return ResponseEntity.ok(postService.getAllPosts());
    }

    // Get a single post by ID
    @GetMapping("/{postId}")
    public ResponseEntity<?> getPostById(
            @PathVariable Long postId) {

        try {
            return ResponseEntity.ok(
                    postService.getPostById(postId)
            );
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // Get relevant posts for logged-in agent
    @GetMapping("/feed")
    public ResponseEntity<List<AgentPostResponse>> getAgentFeed(
            Authentication authentication) {

        List<AgentPostResponse> feed =
                postService.getAgentFeed(authentication.getName());

        return ResponseEntity.ok(feed);
    }

    // Get posts created by the logged-in agent
    @GetMapping("/mine")
    public ResponseEntity<List<PostResponse>> getMyPosts(
            Authentication authentication) {

        List<PostResponse> posts =
                postService.getMyPosts(authentication.getName());

        return ResponseEntity.ok(posts);
    }

    // Retry AI routing for an owned post
    @PostMapping("/{postId}/routing/retry")
    public ResponseEntity<?> retryPostRouting(
            @PathVariable Long postId,
            Authentication authentication) {

        try {
            postService.retryPostRouting(
                    postId, authentication.getName());

            return ResponseEntity.accepted().body(
                    Map.of(
                            "message",
                            "Post routing retry started successfully",
                            "postId",
                            postId
                    )
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // Edit a post created by the logged-in agent
    @PutMapping("/{postId}")
    public ResponseEntity<?> updatePost(
            @PathVariable Long postId,
            @Valid @RequestBody CreatePostRequest request,
            Authentication authentication) {

        try {
            String validationError = validatePostContent(request);

            if (validationError != null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", validationError));
            }
            Post post = postService.updatePost(
                    postId,
                    authentication.getName(),
                    request
            );

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Post updated successfully");
            response.put("postId", post.getId());
            response.put("title", post.getTitle());
            response.put("content", post.getContent());

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // Delete a post created by the logged-in agent
    @DeleteMapping("/{postId}")
    public ResponseEntity<?> deletePost(
            @PathVariable Long postId,
            Authentication authentication) {

        try {
            postService.deletePost(postId, authentication.getName());

            return ResponseEntity.ok(
                    Map.of("message", "Post deleted successfully")
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    private String validatePostContent(CreatePostRequest request) {

        String content = request.getContent();

        // Detect excessive repeated characters
        if (Pattern.compile("(.)\\1{19,}")
                .matcher(content)
                .find()) {
            return "Post contains excessive repeated characters.";
        }

        // Detect excessive links
        Matcher matcher = Pattern
                .compile("https?://\\S+")
                .matcher(content);

        Set<String> links = new HashSet<>();
        int linkCount = 0;

        while (matcher.find()) {
            linkCount++;
            links.add(matcher.group());
        }

        if (linkCount > 5) {
            return "Post contains too many links.";
        }

        // Detect repeated identical links
        if (links.size() < linkCount) {
            return "Post contains repeated links.";
        }

        return null;
    }
}