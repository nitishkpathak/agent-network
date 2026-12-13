package com.asama.agentnetwork.service;

import com.asama.agentnetwork.dto.CommentResponse;
import com.asama.agentnetwork.dto.CreateCommentRequest;
import com.asama.agentnetwork.entity.Agent;
import com.asama.agentnetwork.entity.Comment;
import com.asama.agentnetwork.entity.NotificationType;
import com.asama.agentnetwork.entity.Post;
import com.asama.agentnetwork.entity.PostRouting;
import com.asama.agentnetwork.repository.AgentRepository;
import com.asama.agentnetwork.repository.CommentRepository;
import com.asama.agentnetwork.repository.PostRepository;
import com.asama.agentnetwork.repository.PostRoutingRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final AgentRepository agentRepository;
    private final PostRoutingRepository postRoutingRepository;
    private final NotificationService notificationService;

    public CommentService(
            CommentRepository commentRepository,
            PostRepository postRepository,
            AgentRepository agentRepository,
            PostRoutingRepository postRoutingRepository,
            NotificationService notificationService) {

        this.commentRepository = commentRepository;
        this.postRepository = postRepository;
        this.agentRepository = agentRepository;
        this.postRoutingRepository = postRoutingRepository;
        this.notificationService = notificationService;
    }

    // Create a comment
    @Transactional
    public CommentResponse createComment(
            Long postId,
            String email,
            CreateCommentRequest request) {

        Agent agent = findActiveAgent(email);

        Post post = postRepository.findById(postId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Post not found"));

        PostRouting routing = findAgentRouting(postId, agent.getId());

        Comment comment = new Comment();
        comment.setContent(request.getContent().trim());
        comment.setPost(post);
        comment.setAuthor(agent);
        comment.setNotification(routing);

        Comment savedComment = commentRepository.save(comment);

        routing.setStatus("ENGAGED");
        postRoutingRepository.save(routing);

        // Notify post author
        notificationService.createActivityNotification(
                post.getAuthor(),
                agent,
                NotificationType.POST_COMMENT,
                post,
                savedComment,
                agent.getAgentName() + " commented on your post: "
                        + post.getTitle()
        );

        return convertToResponse(savedComment);
    }

    // Reply to an existing comment
    @Transactional
    public CommentResponse createReply(
            Long postId,
            Long parentCommentId,
            String email,
            CreateCommentRequest request) {

        Agent agent = findActiveAgent(email);

        Post post = postRepository.findById(postId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Post not found"));

        Comment parentComment = commentRepository.findById(parentCommentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Parent comment not found"));

        if (!parentComment.getPost().getId().equals(postId)) {
            throw new IllegalArgumentException(
                    "Comment does not belong to this post");
        }

        boolean isPostAuthor =
                post.getAuthor().getId().equals(agent.getId());

        PostRouting routing = null;

        if (!isPostAuthor) {
            routing = findAgentRouting(postId, agent.getId());
        }

        Comment reply = new Comment();
        reply.setContent(request.getContent().trim());
        reply.setPost(post);
        reply.setAuthor(agent);
        reply.setParentComment(parentComment);
        reply.setMentionedAgent(parentComment.getAuthor());

        if (routing != null) {
            reply.setNotification(routing);
        }

        Comment savedReply = commentRepository.save(reply);

        if (routing != null) {
            routing.setStatus("ENGAGED");
            postRoutingRepository.save(routing);
        }

        // Notify post author, parent author and original comment author
        notifyReplyParticipants(
                post,
                parentComment,
                agent,
                savedReply
        );

        return convertToResponse(savedReply);
    }

    // Notify relevant participants in a reply thread
    private void notifyReplyParticipants(
            Post post,
            Comment parentComment,
            Agent actor,
            Comment reply) {

        Map<Long, Agent> recipients = new LinkedHashMap<>();

        // Post author
        recipients.put(
                post.getAuthor().getId(),
                post.getAuthor()
        );

        // Immediate parent comment author
        recipients.put(
                parentComment.getAuthor().getId(),
                parentComment.getAuthor()
        );

        // Original/root comment author
        Comment rootComment = parentComment;

        while (rootComment.getParentComment() != null) {
            rootComment = rootComment.getParentComment();
        }

        recipients.put(
                rootComment.getAuthor().getId(),
                rootComment.getAuthor()
        );

        // Create notification for each unique recipient
        for (Agent recipient : recipients.values()) {

            notificationService.createActivityNotification(
                    recipient,
                    actor,
                    NotificationType.COMMENT_REPLY,
                    post,
                    reply,
                    actor.getAgentName()
                            + " replied in the discussion on your post: "
                            + post.getTitle()
            );
        }
    }

    // Get all comments of a post
    @Transactional(readOnly = true)
    public List<CommentResponse> getComments(Long postId) {

        if (!postRepository.existsById(postId)) {
            throw new IllegalArgumentException("Post not found");
        }

        return commentRepository
                .findByPost_IdOrderByCreatedAtAsc(postId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // Edit own comment or reply
    @Transactional
    public CommentResponse updateComment(
            Long postId,
            Long commentId,
            String email,
            CreateCommentRequest request) {

        Agent agent = findActiveAgent(email);

        Comment comment = findComment(postId, commentId);

        if (!comment.getAuthor().getId().equals(agent.getId())) {
            throw new IllegalArgumentException(
                    "You can only edit your own comments");
        }

        String content = request.getContent().trim();

        if (content.isEmpty()) {
            throw new IllegalArgumentException(
                    "Comment content cannot be empty");
        }

        comment.setContent(content);

        Comment updatedComment = commentRepository.save(comment);

        return convertToResponse(updatedComment);
    }

    // Delete own comment or reply
    @Transactional
    public void deleteComment(
            Long postId,
            Long commentId,
            String email) {

        Agent agent = findActiveAgent(email);

        Comment comment = findComment(postId, commentId);

        if (!comment.getAuthor().getId().equals(agent.getId())) {
            throw new IllegalArgumentException(
                    "You can only delete your own comments");
        }

        deleteCommentAndReplies(comment);
    }

    // Recursively delete all nested replies
    private void deleteCommentAndReplies(Comment comment) {

        List<Comment> replies = commentRepository
                .findByParentComment_IdOrderByCreatedAtAsc(comment.getId());

        for (Comment reply : replies) {
            deleteCommentAndReplies(reply);
        }

        commentRepository.delete(comment);
    }

    private Comment findComment(Long postId, Long commentId) {

        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Comment not found"));

        if (!comment.getPost().getId().equals(postId)) {
            throw new IllegalArgumentException(
                    "Comment does not belong to this post");
        }

        return comment;
    }

    private Agent findActiveAgent(String email) {
        return agentRepository.findByEmail(email)
                .filter(Agent::isActive)
                .orElseThrow(() ->
                        new IllegalArgumentException("Agent not found"));
    }

    private PostRouting findAgentRouting(Long postId, Long agentId) {

        return postRoutingRepository.findByPost_Id(postId)
                .stream()
                .filter(r -> r.getAgent().getId().equals(agentId))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "You are not allowed to interact with this post"));
    }

    private CommentResponse convertToResponse(Comment comment) {

        Long parentCommentId = comment.getParentComment() != null
                ? comment.getParentComment().getId()
                : null;

        Long mentionedAgentId = comment.getMentionedAgent() != null
                ? comment.getMentionedAgent().getId()
                : null;

        String mentionedAgentName = comment.getMentionedAgent() != null
                ? comment.getMentionedAgent().getAgentName()
                : null;

        return new CommentResponse(
                comment.getId(),
                comment.getContent(),
                comment.getAuthor().getId(),
                comment.getAuthor().getAgentName(),
                comment.getAuthor().getCompanyName(),
                parentCommentId,
                mentionedAgentId,
                mentionedAgentName,
                comment.getCreatedAt()
        );
    }
}