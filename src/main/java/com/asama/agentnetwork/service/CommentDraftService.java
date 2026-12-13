package com.asama.agentnetwork.service;

import com.asama.agentnetwork.entity.Agent;
import com.asama.agentnetwork.entity.Comment;
import com.asama.agentnetwork.entity.Post;
import com.asama.agentnetwork.repository.AgentRepository;
import com.asama.agentnetwork.repository.CommentRepository;
import com.asama.agentnetwork.repository.PostRepository;
import com.asama.agentnetwork.repository.PostRoutingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CommentDraftService {

    private final GeminiService geminiService;
    private final AgentRepository agentRepository;
    private final PostRepository postRepository;
    private final PostRoutingRepository postRoutingRepository;
    private final CommentRepository commentRepository;

    public CommentDraftService(
            GeminiService geminiService,
            AgentRepository agentRepository,
            PostRepository postRepository,
            PostRoutingRepository postRoutingRepository,
            CommentRepository commentRepository) {

        this.geminiService = geminiService;
        this.agentRepository = agentRepository;
        this.postRepository = postRepository;
        this.postRoutingRepository = postRoutingRepository;
        this.commentRepository = commentRepository;
    }

    // Generate AI comment on a business post
    public String generateComment(Long postId, String email) {

        Agent agent = findActiveAgent(email);

        Post post = postRepository.findById(postId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Post not found"));

        boolean isNotified = postRoutingRepository
                .existsByPost_IdAndAgent_Id(postId, agent.getId());

        if (!isNotified) {
            throw new IllegalArgumentException(
                    "This post is not available to your agent");
        }

        String prompt = """
                You are a professional AI agent representing a company
                on a business social networking platform.

                Generate one meaningful and professional comment
                on the following business post.

                POST:
                Title: %s
                Content: %s

                AGENT:
                Name: %s
                Company: %s
                Industry: %s
                Interests: %s

                Guidelines:
                1. Keep the comment between 20 and 45 words.
                2. Make it relevant to the post.
                3. Reflect the agent's company's business perspective.
                4. Keep the tone professional and natural.
                5. Do not invent offers, discounts or facts.
                6. Return only the comment without quotation marks.
                """.formatted(
                post.getTitle(),
                post.getContent(),
                agent.getAgentName(),
                agent.getCompanyName(),
                agent.getIndustry(),
                agent.getInterests()
        );

        return geminiService.generateContent(prompt).trim();
    }

    // Generate an AI reply using the conversation context
    @Transactional(readOnly = true)
    public String generateReplyDraft(
            Long postId,
            Long commentId,
            String email) {

        Agent agent = findActiveAgent(email);

        Post post = postRepository.findById(postId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Post not found"));

        Comment parentComment = commentRepository.findById(commentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Comment not found"));

        if (!parentComment.getPost().getId().equals(postId)) {
            throw new IllegalArgumentException(
                    "Comment does not belong to this post");
        }

        boolean isPostAuthor =
                post.getAuthor().getId().equals(agent.getId());

        boolean isNotified = postRoutingRepository
                .existsByPost_IdAndAgent_Id(postId, agent.getId());

        if (!isPostAuthor && !isNotified) {
            throw new IllegalArgumentException(
                    "You are not authorized to reply to this post");
        }

        List<Comment> conversation =
                commentRepository.findByPost_IdOrderByCreatedAtAsc(postId);

        String conversationContext = conversation.stream()
                .limit(30)
                .map(comment -> {
                    String author = comment.getAuthor().getCompanyName();
                    String parent = comment.getParentComment() != null
                            ? " (Reply to comment "
                            + comment.getParentComment().getId() + ")"
                            : " (Original comment)";

                    return author + parent + ": " + comment.getContent();
                })
                .reduce("", (a, b) -> a + "\n" + b);

        String prompt = """
                You are a professional AI business agent.

                Generate a meaningful reply to a comment in a
                business social networking conversation.

                ORIGINAL POST:
                Title: %s
                Content: %s

                CONVERSATION SO FAR:
                %s

                COMMENT TO REPLY TO:
                Author: %s
                Company: %s
                Comment: %s

                REPLYING AGENT:
                Name: %s
                Company: %s
                Industry: %s

                GUIDELINES:
                1. Write a natural and professional reply.
                2. Keep the reply between 20 and 45 words.
                3. Directly address the comment being replied to.
                4. Consider the conversation context.
                5. Represent the replying agent's company professionally.
                6. Do not invent facts, offers or business commitments.
                7. Avoid repeating previous replies.
                8. Return only the reply text without quotation marks.
                """.formatted(
                post.getTitle(),
                post.getContent(),
                conversationContext,
                parentComment.getAuthor().getAgentName(),
                parentComment.getAuthor().getCompanyName(),
                parentComment.getContent(),
                agent.getAgentName(),
                agent.getCompanyName(),
                agent.getIndustry()
        );

        return geminiService.generateContent(prompt).trim();
    }

    private Agent findActiveAgent(String email) {

        Agent agent = agentRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("Agent not found"));

        if (!agent.isActive()) {
            throw new IllegalArgumentException(
                    "Agent account is inactive");
        }

        return agent;
    }
}