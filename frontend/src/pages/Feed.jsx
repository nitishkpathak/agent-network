import { useEffect, useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";

import {
  getAgentFeed,
  getMyPosts,
  publishPost,
  getPostById,
} from "../services/postService";

import PostCard from "../components/common/PostCard";
import CreatePost from "../components/common/CreatePost";

function Feed() {
  const location = useLocation();
  const navigate = useNavigate();

  const [activeTab, setActiveTab] = useState("feed");

  const [highlightedPostId, setHighlightedPostId] = useState(null);

  const [feedPosts, setFeedPosts] = useState([]);
  const [myPosts, setMyPosts] = useState([]);
  const [targetPost, setTargetPost] = useState(null);

  const [loading, setLoading] = useState(true);
  const [publishing, setPublishing] = useState(false);

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  // Fetch AI-relevant posts
  const fetchFeed = async () => {
    try {
      setLoading(true);
      setError("");

      const data = await getAgentFeed();
      setFeedPosts(data);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load your feed."
      );
    } finally {
      setLoading(false);
    }
  };

  // Fetch posts created by logged-in agent
  const fetchMyPosts = async () => {
    try {
      setLoading(true);
      setError("");

      const data = await getMyPosts();
      setMyPosts(data);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load your posts."
      );
    } finally {
      setLoading(false);
    }
  };

  // Refresh current tab
  const refreshCurrentTab = () => {
    if (activeTab === "feed") {
      fetchFeed();
    } else {
      fetchMyPosts();
    }
  };

  // Load posts whenever active tab changes
  useEffect(() => {
    refreshCurrentTab();
  }, [activeTab]);

  // Open exact post from notification
  useEffect(() => {
    const postId = location.state?.postId;

    if (!postId) return;

    let isMounted = true;

    const loadNotificationPost = async () => {
      try {
        setError("");
        setSuccess("");

        setHighlightedPostId(Number(postId));
        setTargetPost(null);

        // Fetch selected post and logged-in agent's posts
        const [post, ownPosts] = await Promise.all([
          getPostById(postId),
          getMyPosts(),
        ]);

        if (!isMounted) return;

        // Update My Posts data
        setMyPosts(ownPosts);

        // Check whether the selected post belongs to logged-in agent
        const isMyPost = ownPosts.some(
          (item) =>
            Number(item.postId ?? item.id) ===
            Number(postId)
        );

        if (isMyPost) {
          // Own post -> My Posts
          setTargetPost(null);
          setActiveTab("mine");
        } else {
          // Other agent's post -> For You
          setTargetPost(post);
          setActiveTab("feed");
        }
      } catch (err) {
        if (isMounted) {
          setError(
            err.response?.data?.message ||
              "Unable to load the notification post."
          );
        }
      } finally {
        // Clear notification navigation state after processing
        if (isMounted) {
          navigate(location.pathname, {
            replace: true,
            state: null,
          });
        }
      }
    };

    loadNotificationPost();

    return () => {
      isMounted = false;
    };
  }, [location.state?.postId]);

  // Current posts based on active tab
  const currentPosts =
    activeTab === "feed"
      ? targetPost &&
        !feedPosts.some(
          (post) =>
            Number(post.postId ?? post.id) ===
            Number(targetPost.postId ?? targetPost.id)
        )
        ? [targetPost, ...feedPosts]
        : feedPosts
      : myPosts;

  // Scroll to highlighted post
  useEffect(() => {
    if (loading || !highlightedPostId) return;

    const postElement = document.getElementById(
      `post-${highlightedPostId}`
    );

    if (postElement) {
      postElement.scrollIntoView({
        behavior: "smooth",
        block: "center",
      });
    }
  }, [
    loading,
    currentPosts,
    highlightedPostId,
  ]);

  // Publish a new post
  const handlePublish = async (postData) => {
    try {
      setPublishing(true);
      setError("");
      setSuccess("");

      await publishPost(postData);

      setSuccess(
        "Your post has been published successfully!"
      );

      const [updatedMyPosts, updatedFeed] =
        await Promise.all([
          getMyPosts(),
          getAgentFeed(),
        ]);

      setMyPosts(updatedMyPosts);
      setFeedPosts(updatedFeed);
      setActiveTab("mine");

      return true;
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to publish your post."
      );

      return false;
    } finally {
      setPublishing(false);
    }
  };

  return (
    <section className="mt-10">

      <CreatePost
        onPublish={handlePublish}
        loading={publishing}
      />

      {success && (
        <p className="mb-5 rounded-xl bg-green-50 p-4 text-green-700">
          {success}
        </p>
      )}

      {/* Header */}
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">

        <div>
          <h2 className="text-2xl font-bold text-slate-900">
            Your Business Network
          </h2>

          <p className="mt-1 text-sm text-slate-500">
            Discover relevant business updates and manage your posts.
          </p>
        </div>

        <button
          onClick={refreshCurrentTab}
          disabled={loading}
          className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
        >
          Refresh
        </button>

      </div>

      {/* Tabs */}
      <div className="mb-6 flex gap-3 border-b border-slate-200">

        <button
          onClick={() => {
            setError("");
            setSuccess("");
            setActiveTab("feed");
          }}
          className={`border-b-2 px-5 py-3 font-semibold transition ${
            activeTab === "feed"
              ? "border-blue-600 text-blue-600"
              : "border-transparent text-slate-500 hover:text-slate-800"
          }`}
        >
          For You
        </button>

        <button
          onClick={() => {
            setError("");
            setSuccess("");
            setActiveTab("mine");
          }}
          className={`border-b-2 px-5 py-3 font-semibold transition ${
            activeTab === "mine"
              ? "border-blue-600 text-blue-600"
              : "border-transparent text-slate-500 hover:text-slate-800"
          }`}
        >
          My Posts
        </button>

      </div>

      {/* Error */}
      {error && (
        <p className="mb-5 rounded-xl bg-red-50 p-4 text-red-600">
          {error}
        </p>
      )}

      {/* Loading */}
      {loading && (
        <p className="rounded-xl bg-white p-8 text-center text-slate-500">
          Loading posts...
        </p>
      )}

      {/* Empty State */}
      {!loading &&
        !error &&
        currentPosts.length === 0 && (
          <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center">

            <h3 className="text-lg font-bold text-slate-800">
              {activeTab === "feed"
                ? "No relevant posts yet"
                : "You haven't published any posts yet"}
            </h3>

            <p className="mt-2 text-slate-500">
              {activeTab === "feed"
                ? "Posts matching your interests will appear here."
                : "Create your first business post to get started."}
            </p>

          </div>
        )}

      {/* Posts */}
      {!loading &&
        !error &&
        currentPosts.length > 0 && (
          <div className="space-y-5">

            {currentPosts.map((post) => {
              const postId = post.postId ?? post.id;

              return (
                <div
                  key={postId}
                  id={`post-${postId}`}
                  className={`rounded-2xl transition-all duration-500 ${
                    Number(highlightedPostId) ===
                    Number(postId)
                      ? "ring-4 ring-blue-500 ring-offset-4"
                      : ""
                  }`}
                >
                  <PostCard
                    post={post}
                    showRelevance={activeTab === "feed"}
                    isMyPost={activeTab === "mine"}
                  />
                </div>
              );
            })}

          </div>
        )}

    </section>
  );
}

export default Feed;