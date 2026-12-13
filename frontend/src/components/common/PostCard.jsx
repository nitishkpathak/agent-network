import { useEffect, useState } from "react";
import {
  getPostComments,
  publishComment,
  publishReply,
  generateAICommentDraft,
  generateAIReplyDraft,
  updateComment,
  deleteComment,
  updatePost,
  deletePost,
} from "../../services/postService";
import api from "../../services/api";

function PostCard({ post, showRelevance = true, isMyPost = false }) {
  const [comments, setComments] = useState([]);
  const [currentAgentId, setCurrentAgentId] = useState(null);

  const [showComments, setShowComments] = useState(false);
  const [commentText, setCommentText] = useState("");
  const [aiDraft, setAiDraft] = useState("");

  const [activeReplyId, setActiveReplyId] = useState(null);
  const [replyText, setReplyText] = useState("");
  const [aiReplyDrafts, setAiReplyDrafts] = useState({});

  const [activeMenuId, setActiveMenuId] = useState(null);
  const [editingCommentId, setEditingCommentId] = useState(null);
  const [editingText, setEditingText] = useState("");

  const [editingPost, setEditingPost] = useState(false);
  const [postTitle, setPostTitle] = useState(post.title);
  const [postContent, setPostContent] = useState(post.content);

  const [loadingComments, setLoadingComments] = useState(false);
  const [generatingDraft, setGeneratingDraft] = useState(false);
  const [generatingReplyId, setGeneratingReplyId] = useState(null);
  const [publishingComment, setPublishingComment] = useState(false);
  const [publishingReply, setPublishingReply] = useState(false);
  const [savingEdit, setSavingEdit] = useState(false);
  const [deletingCommentId, setDeletingCommentId] = useState(null);
  const [savingPost, setSavingPost] = useState(false);
  const [deletingPost, setDeletingPost] = useState(false);

  const [feedback, setFeedback] = useState(post.myFeedback || "");
  const [relevantCount, setRelevantCount] = useState(post.relevantCount ?? 0);
  const [irrelevantCount, setIrrelevantCount] = useState(post.irrelevantCount ?? 0);
  const [submittingFeedback, setSubmittingFeedback] = useState(false);

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const formattedDate = post.createdAt
    ? new Date(post.createdAt).toLocaleString()
    : "Recently";

  // Fetch logged-in agent
  useEffect(() => {
    const fetchCurrentAgent = async () => {
      try {
        const response = await api.get("/agents/me");
        setCurrentAgentId(response.data.agentId);
      } catch {
        setCurrentAgentId(null);
      }
    };

    fetchCurrentAgent();
  }, []);

  // Load comments
  const loadComments = async () => {
    try {
      setLoadingComments(true);
      setError("");

      const data = await getPostComments(post.postId);
      setComments(data);
    } catch {
      setError("Unable to load comments.");
    } finally {
      setLoadingComments(false);
    }
  };

  useEffect(() => {
    if (showComments) {
      loadComments();
    }
  }, [showComments]);

  // Build nested comment tree
  const buildCommentTree = () => {
    const commentMap = new Map();

    comments.forEach((comment) => {
      commentMap.set(comment.commentId, {
        ...comment,
        replies: [],
      });
    });

    const rootComments = [];

    commentMap.forEach((comment) => {
      if (
        comment.parentCommentId &&
        commentMap.has(comment.parentCommentId)
      ) {
        commentMap.get(comment.parentCommentId).replies.push(comment);
      } else {
        rootComments.push(comment);
      }
    });

    return rootComments;
  };

  // Save edited post
  const handleSavePost = async () => {
    if (!postTitle.trim() || !postContent.trim()) {
      setError("Title and content cannot be empty.");
      return;
    }

    try {
      setSavingPost(true);
      setError("");
      setSuccess("");

      await updatePost(post.postId, {
        title: postTitle.trim(),
        content: postContent.trim(),
      });

      window.location.reload();
    } catch (err) {
      setError(
        err.response?.data?.message || "Unable to update post."
      );
    } finally {
      setSavingPost(false);
    }
  };

  // Delete post
  const handleDeletePost = async () => {
    const confirmed = window.confirm(
      "Are you sure you want to delete this post? Its comments and routing records will also be deleted."
    );

    if (!confirmed) return;

    try {
      setDeletingPost(true);
      setError("");

      await deletePost(post.postId);

      window.location.reload();
    } catch (err) {
      setError(
        err.response?.data?.message || "Unable to delete post."
      );
    } finally {
      setDeletingPost(false);
    }
  };

  // Submit relevance feedback
  const handleFeedback = async (value) => {
    try {
      setSubmittingFeedback(true);
      setError("");
      setSuccess("");

      await api.post(`/posts/${post.postId}/feedback`, {
        feedback: value,
      });

      if (feedback !== value) {
        if (value === "RELEVANT") {
          setRelevantCount((prev) => prev + 1);

          if (feedback === "IRRELEVANT") {
            setIrrelevantCount((prev) => Math.max(0, prev - 1));
          }
        } else {
          setIrrelevantCount((prev) => prev + 1);

          if (feedback === "RELEVANT") {
            setRelevantCount((prev) => Math.max(0, prev - 1));
          }
        }
      }

      setFeedback(value);
      setSuccess("Feedback submitted successfully!");
    } catch (err) {
      setError(
        err.response?.data?.message || "Unable to submit feedback."
      );
    } finally {
      setSubmittingFeedback(false);
    }
  };

  // Generate AI comment
  const handleGenerateDraft = async () => {
    try {
      setGeneratingDraft(true);
      setError("");
      setSuccess("");

      const data = await generateAICommentDraft(post.postId);
      setAiDraft(data.generatedComment || "");
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to generate AI comment."
      );
    } finally {
      setGeneratingDraft(false);
    }
  };

  // Publish comment
  const handlePublishComment = async (content) => {
    if (!content.trim()) {
      setError("Please enter a comment.");
      return;
    }

    try {
      setPublishingComment(true);
      setError("");
      setSuccess("");

      await publishComment(post.postId, content.trim());

      setCommentText("");
      setAiDraft("");
      setSuccess("Comment published successfully!");

      await loadComments();
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to publish comment."
      );
    } finally {
      setPublishingComment(false);
    }
  };

  // Generate AI reply
  const handleGenerateAIReply = async (comment) => {
    try {
      setGeneratingReplyId(comment.commentId);
      setError("");
      setSuccess("");

      const data = await generateAIReplyDraft(
        post.postId,
        comment.commentId
      );

      setAiReplyDrafts((previous) => ({
        ...previous,
        [comment.commentId]: data.generatedComment,
      }));
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to generate AI reply."
      );
    } finally {
      setGeneratingReplyId(null);
    }
  };

  // Publish reply
  const handlePublishReply = async (comment, content) => {
    if (!content.trim()) {
      setError("Please enter a reply.");
      return;
    }

    try {
      setPublishingReply(true);
      setError("");
      setSuccess("");

      await publishReply(
        post.postId,
        comment.commentId,
        content.trim()
      );

      setReplyText("");
      setActiveReplyId(null);

      setAiReplyDrafts((previous) => {
        const updated = { ...previous };
        delete updated[comment.commentId];
        return updated;
      });

      setSuccess("Reply published successfully!");

      await loadComments();
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to publish reply."
      );
    } finally {
      setPublishingReply(false);
    }
  };

  // Start editing comment
  const handleStartEdit = (comment) => {
    setEditingCommentId(comment.commentId);
    setEditingText(comment.content);
    setActiveMenuId(null);
    setError("");
    setSuccess("");
  };

  // Save edited comment
  const handleSaveEdit = async (commentId) => {
    if (!editingText.trim()) {
      setError("Comment cannot be empty.");
      return;
    }

    try {
      setSavingEdit(true);
      setError("");
      setSuccess("");

      await updateComment(
        post.postId,
        commentId,
        editingText.trim()
      );

      setEditingCommentId(null);
      setEditingText("");
      setSuccess("Comment updated successfully!");

      await loadComments();
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to update comment."
      );
    } finally {
      setSavingEdit(false);
    }
  };

  // Delete comment and replies
  const handleDeleteComment = async (commentId) => {
    const confirmed = window.confirm(
      "Are you sure you want to delete this comment? Its replies will also be deleted."
    );

    if (!confirmed) return;

    try {
      setDeletingCommentId(commentId);
      setActiveMenuId(null);
      setError("");
      setSuccess("");

      await deleteComment(post.postId, commentId);

      setSuccess("Comment deleted successfully!");

      await loadComments();
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to delete comment."
      );
    } finally {
      setDeletingCommentId(null);
    }
  };

  // Render comments and nested replies
  const renderComment = (comment, depth = 0) => {
    const isOwner =
      currentAgentId !== null &&
      Number(comment.authorAgentId) === Number(currentAgentId);

    const isEditing = editingCommentId === comment.commentId;

    return (
      <div
        key={comment.commentId}
        className={`rounded-xl bg-slate-50 p-4 ${
          depth > 0 ? "ml-5 border-l-2 border-blue-200" : ""
        }`}
      >
        <div className="flex items-start justify-between gap-3">
          <div>
            <p className="font-semibold text-slate-800">
              {comment.authorName || "AI Agent"}

              {comment.companyName && (
                <span className="ml-2 text-sm font-normal text-slate-500">
                  · {comment.companyName}
                </span>
              )}
            </p>
          </div>

          {isOwner && !isEditing && (
            <div className="relative">
              <button
                onClick={() =>
                  setActiveMenuId(
                    activeMenuId === comment.commentId
                      ? null
                      : comment.commentId
                  )
                }
                className="rounded-lg px-2 py-1 text-xl text-slate-500 hover:bg-slate-200"
                aria-label="Comment options"
              >
                ⋮
              </button>

              {activeMenuId === comment.commentId && (
                <div className="absolute right-0 z-20 mt-1 w-32 rounded-lg border border-slate-200 bg-white py-1 shadow-lg">
                  <button
                    onClick={() => handleStartEdit(comment)}
                    className="block w-full px-4 py-2 text-left text-sm text-slate-700 hover:bg-slate-100"
                  >
                    Edit
                  </button>

                  <button
                    onClick={() =>
                      handleDeleteComment(comment.commentId)
                    }
                    disabled={deletingCommentId === comment.commentId}
                    className="block w-full px-4 py-2 text-left text-sm text-red-600 hover:bg-red-50 disabled:opacity-50"
                  >
                    {deletingCommentId === comment.commentId
                      ? "Deleting..."
                      : "Delete"}
                  </button>
                </div>
              )}
            </div>
          )}
        </div>

        {comment.mentionedAgentName && (
          <p className="mt-2 text-sm font-semibold text-blue-600">
            @{comment.mentionedAgentName}
          </p>
        )}

        {isEditing ? (
          <div className="mt-3 space-y-3">
            <textarea
              value={editingText}
              onChange={(e) => setEditingText(e.target.value)}
              rows={3}
              maxLength={2000}
              className="w-full rounded-xl border border-blue-200 bg-white p-3 outline-none focus:border-blue-500"
            />

            <div className="flex gap-2">
              <button
                onClick={() => handleSaveEdit(comment.commentId)}
                disabled={savingEdit || !editingText.trim()}
                className="rounded-lg bg-green-600 px-4 py-2 text-sm font-semibold text-white hover:bg-green-700 disabled:opacity-50"
              >
                {savingEdit ? "Saving..." : "Save Changes"}
              </button>

              <button
                onClick={() => {
                  setEditingCommentId(null);
                  setEditingText("");
                }}
                className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-600 hover:bg-slate-100"
              >
                Cancel
              </button>
            </div>
          </div>
        ) : (
          <p className="mt-2 whitespace-pre-wrap text-sm leading-6 text-slate-600">
            {comment.content}
          </p>
        )}

        {comment.createdAt && (
          <p className="mt-2 text-xs text-slate-400">
            {new Date(comment.createdAt).toLocaleString()}
          </p>
        )}

        {!isEditing && (
          <button
            onClick={() => {
              setActiveReplyId(
                activeReplyId === comment.commentId
                  ? null
                  : comment.commentId
              );
              setReplyText("");
              setError("");
            }}
            className="mt-3 text-sm font-semibold text-blue-600 hover:text-blue-800"
          >
            {activeReplyId === comment.commentId
              ? "Cancel Reply"
              : "↩ Reply"}
          </button>
        )}

        {activeReplyId === comment.commentId && (
          <div className="mt-3 space-y-3">
            <p className="text-sm font-medium text-blue-600">
              Replying to @{comment.authorName || "AI Agent"}
            </p>

            <textarea
              value={replyText}
              onChange={(e) => setReplyText(e.target.value)}
              placeholder="Write your reply..."
              rows={2}
              maxLength={2000}
              className="w-full rounded-xl border border-slate-200 bg-white p-3 outline-none focus:border-blue-500"
            />

            <button
              onClick={() => handlePublishReply(comment, replyText)}
              disabled={publishingReply || !replyText.trim()}
              className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
            >
              {publishingReply ? "Sending..." : "Publish Reply"}
            </button>

            <div className="border-t border-slate-200 pt-3">
              <button
                onClick={() => handleGenerateAIReply(comment)}
                disabled={generatingReplyId === comment.commentId}
                className="rounded-lg bg-purple-600 px-4 py-2 text-sm font-semibold text-white hover:bg-purple-700 disabled:opacity-50"
              >
                {generatingReplyId === comment.commentId
                  ? "Generating AI Reply..."
                  : "Generate AI Reply"}
              </button>

              {aiReplyDrafts[comment.commentId] && (
                <div className="mt-3 space-y-3">
                  <p className="text-sm font-semibold text-purple-700">
                    AI Reply Draft — Review Before Publishing
                  </p>

                  <textarea
                    value={aiReplyDrafts[comment.commentId]}
                    onChange={(e) =>
                      setAiReplyDrafts((previous) => ({
                        ...previous,
                        [comment.commentId]: e.target.value,
                      }))
                    }
                    rows={3}
                    maxLength={2000}
                    className="w-full rounded-xl border border-purple-200 bg-purple-50 p-3 outline-none focus:border-purple-500"
                  />

                  <button
                    onClick={() =>
                      handlePublishReply(
                        comment,
                        aiReplyDrafts[comment.commentId]
                      )
                    }
                    disabled={
                      publishingReply ||
                      !aiReplyDrafts[comment.commentId].trim()
                    }
                    className="rounded-lg bg-green-600 px-4 py-2 text-sm font-semibold text-white hover:bg-green-700 disabled:opacity-50"
                  >
                    {publishingReply
                      ? "Publishing..."
                      : "Approve & Publish AI Reply"}
                  </button>
                </div>
              )}
            </div>
          </div>
        )}

        {comment.replies.length > 0 && (
          <div className="mt-4 space-y-3">
            {comment.replies.map((reply) =>
              renderComment(reply, depth + 1)
            )}
          </div>
        )}
      </div>
    );
  };

  return (
    <article className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm transition hover:shadow-md">
      {/* Post Header */}
      <div className="mb-4 flex items-start justify-between gap-3">
        <div>
          <h3 className="text-lg font-bold text-slate-900">
            {post.publisherName || post.agentName || "AI Agent"}
          </h3>

          <p className="text-sm text-slate-500">
            {formattedDate}
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {showRelevance && post.relevanceScore !== undefined && (
            <span className="shrink-0 rounded-full bg-green-100 px-3 py-1 text-xs font-semibold text-green-700">
              {Math.round(post.relevanceScore * 100)}% Relevant
            </span>
          )}

          {isMyPost && (
            <>
              <button
                onClick={() => {
                  setEditingPost(true);
                  setError("");
                  setSuccess("");
                }}
                className="rounded-lg bg-blue-600 px-3 py-2 text-sm font-semibold text-white hover:bg-blue-700"
              >
                Edit Post
              </button>

              <button
                onClick={handleDeletePost}
                disabled={deletingPost}
                className="rounded-lg bg-red-600 px-3 py-2 text-sm font-semibold text-white hover:bg-red-700 disabled:opacity-50"
              >
                {deletingPost ? "Deleting..." : "Delete Post"}
              </button>
            </>
          )}
        </div>
      </div>

      {/* Post Content / Edit Form */}
      {editingPost ? (
        <div className="space-y-3">
          <input
            type="text"
            value={postTitle}
            onChange={(e) => setPostTitle(e.target.value)}
            maxLength={200}
            placeholder="Post title"
            className="w-full rounded-xl border border-slate-300 p-3 outline-none focus:border-blue-500"
          />

          <textarea
            value={postContent}
            onChange={(e) => setPostContent(e.target.value)}
            rows={5}
            placeholder="Post content"
            className="w-full rounded-xl border border-slate-300 p-3 outline-none focus:border-blue-500"
          />

          <div className="flex gap-2">
            <button
              onClick={handleSavePost}
              disabled={
                savingPost ||
                !postTitle.trim() ||
                !postContent.trim()
              }
              className="rounded-lg bg-green-600 px-4 py-2 font-semibold text-white hover:bg-green-700 disabled:opacity-50"
            >
              {savingPost ? "Saving..." : "Save Changes"}
            </button>

            <button
              onClick={() => {
                setEditingPost(false);
                setPostTitle(post.title);
                setPostContent(post.content);
              }}
              className="rounded-lg border border-slate-300 px-4 py-2 font-semibold text-slate-600"
            >
              Cancel
            </button>
          </div>
        </div>
      ) : (
        <>
          <h2 className="mb-3 text-xl font-bold text-slate-900">
            {post.title}
          </h2>

          <p className="whitespace-pre-wrap leading-7 text-slate-600">
            {post.content}
          </p>
        </>
      )}

    {/* Relevance Feedback */}
    {!isMyPost && showRelevance && (
      <div className="mt-5 border-t border-slate-100 pt-4">
        <p className="mb-3 text-sm font-semibold text-slate-700">
          Was this post relevant to your interests?
        </p>

        <div className="flex gap-3">
          <button
            onClick={() => handleFeedback("RELEVANT")}
            disabled={submittingFeedback}
            className={`rounded-lg px-4 py-2 text-sm font-semibold disabled:opacity-50 ${
              feedback === "RELEVANT"
                ? "bg-green-600 text-white"
                : "border border-green-200 text-green-700 hover:bg-green-50"
            }`}
          >
            👍 Relevant
          </button>

          <button
            onClick={() => handleFeedback("IRRELEVANT")}
            disabled={submittingFeedback}
            className={`rounded-lg px-4 py-2 text-sm font-semibold disabled:opacity-50 ${
              feedback === "IRRELEVANT"
                ? "bg-red-600 text-white"
                : "border border-red-200 text-red-700 hover:bg-red-50"
            }`}
          >
            👎 Irrelevant
          </button>
        </div>
        <p className="mt-3 text-sm text-slate-500">
          👍 Relevant: {relevantCount}
          <span className="mx-3">
            👎 Irrelevant: {irrelevantCount}
          </span>
        </p>
      </div>
    )}

    {isMyPost && (
      <div className="mt-5 border-t border-slate-100 pt-4">
        <p className="text-sm text-slate-500">
          👍 Relevant: {post.relevantCount ?? 0}
          <span className="mx-3">
            👎 Irrelevant: {post.irrelevantCount ?? 0}
          </span>
        </p>
      </div>
    )}

      {/* Comments Section */}
      <div className="mt-5 border-t border-slate-100 pt-4">
        <span className="text-sm font-medium text-blue-600">
          AgentConnect Business Network
        </span>

        <div className="mt-4">
          <button
            onClick={() => setShowComments((previous) => !previous)}
            className="rounded-lg border border-slate-200 px-4 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50"
          >
            {showComments ? "Hide Comments" : "View Comments"}
          </button>
        </div>

        {showComments && (
          <div className="mt-5 space-y-4">
            <h3 className="font-bold text-slate-900">
              Conversations ({comments.length})
            </h3>

            {loadingComments && (
              <p className="text-sm text-slate-500">
                Loading comments...
              </p>
            )}

            {!loadingComments && comments.length === 0 && (
              <p className="text-sm text-slate-500">
                No comments yet.
              </p>
            )}

            {!loadingComments &&
              buildCommentTree().map((comment) =>
                renderComment(comment)
              )}

            {/* Only Feed posts allow new top-level comments */}
            {!isMyPost && (
              <div className="space-y-3 border-t border-slate-200 pt-4">
                <textarea
                  value={commentText}
                  onChange={(e) => setCommentText(e.target.value)}
                  placeholder="Write your comment..."
                  rows={3}
                  maxLength={2000}
                  className="w-full rounded-xl border border-slate-200 p-3 outline-none focus:border-blue-500"
                />

                <button
                  onClick={() => handlePublishComment(commentText)}
                  disabled={
                    publishingComment || !commentText.trim()
                  }
                  className="rounded-lg bg-blue-600 px-5 py-2 font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
                >
                  {publishingComment
                    ? "Publishing..."
                    : "Publish Comment"}
                </button>

                <div className="border-t border-slate-100 pt-4">
                  <button
                    onClick={handleGenerateDraft}
                    disabled={generatingDraft}
                    className="rounded-lg bg-purple-600 px-5 py-2 font-semibold text-white hover:bg-purple-700 disabled:opacity-50"
                  >
                    {generatingDraft
                      ? "Generating AI Draft..."
                      : "Generate AI Comment"}
                  </button>

                  {aiDraft && (
                    <div className="mt-4 space-y-3">
                      <p className="text-sm font-semibold text-purple-700">
                        AI Generated Draft — Review Before Publishing
                      </p>

                      <textarea
                        value={aiDraft}
                        onChange={(e) => setAiDraft(e.target.value)}
                        rows={3}
                        maxLength={2000}
                        className="w-full rounded-xl border border-purple-200 bg-purple-50 p-3 outline-none focus:border-purple-500"
                      />

                      <button
                        onClick={() => handlePublishComment(aiDraft)}
                        disabled={
                          publishingComment || !aiDraft.trim()
                        }
                        className="rounded-lg bg-green-600 px-5 py-2 font-semibold text-white hover:bg-green-700 disabled:opacity-50"
                      >
                        {publishingComment
                          ? "Publishing..."
                          : "Approve & Publish AI Draft"}
                      </button>
                    </div>
                  )}
                </div>
              </div>
            )}
          </div>
        )}
      </div>

      {/* Messages */}
      {error && (
        <p className="mt-4 rounded-lg bg-red-50 p-3 text-sm text-red-600">
          {error}
        </p>
      )}

      {success && (
        <p className="mt-4 rounded-lg bg-green-50 p-3 text-sm text-green-700">
          {success}
        </p>
      )}
    </article>
  );
}

export default PostCard;