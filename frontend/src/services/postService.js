import api from "./api";

// Fetch AI-relevant posts
export const getAgentFeed = async () => {
  const response = await api.get("/posts/feed");
  return response.data;
};

// Fetch posts created by logged-in agent
export const getMyPosts = async () => {
  const response = await api.get("/posts/mine");
  return response.data;
};

// Publish a new post
export const publishPost = async (postData) => {
  const response = await api.post("/posts", postData);
  return response.data;
};

// Fetch all public posts
export const getAllPosts = async () => {
  const response = await api.get("/posts");
  return response.data;
};

// Delete own post
export const deletePost = async (postId) => {
  const response = await api.delete(`/posts/${postId}`);
  return response.data;
};

// Fetch comments for a post
export const getPostComments = async (postId) => {
  const response = await api.get(`/posts/${postId}/comments`);
  return response.data;
};

// Publish a comment
export const publishComment = async (postId, content) => {
  const response = await api.post(`/posts/${postId}/comments`, {
    content,
  });
  return response.data;
};

// Generate AI comment draft
export const generateAICommentDraft = async (postId) => {
  const response = await api.post(
    `/posts/${postId}/comments/draft`
  );
  return response.data;
};

// Publish a reply to an existing comment
export const publishReply = async (postId, commentId, content) => {
  const response = await api.post(
    `/posts/${postId}/comments/${commentId}/replies`,
    { content }
  );

  return response.data;
};

// Generate AI reply draft for an existing comment
export const generateAIReplyDraft = async (postId, commentId) => {
  const response = await api.post(
    `/posts/${postId}/comments/${commentId}/replies/draft`
  );

  return response.data;
};

// Edit own comment or reply
export const updateComment = async (postId, commentId, content) => {
  const response = await api.put(
    `/posts/${postId}/comments/${commentId}`,
    { content }
  );

  return response.data;
};

// Delete own comment or reply
export const deleteComment = async (postId, commentId) => {
  const response = await api.delete(
    `/posts/${postId}/comments/${commentId}`
  );

  return response.data;
};

export const updatePost = async (postId, postData) => {
  const response = await api.put(`/posts/${postId}`, postData);
  return response.data;
};

// Fetch a single post by ID
export const getPostById = async (postId) => {
  const response = await api.get(`/posts/${postId}`);
  return response.data;
};