import { useEffect, useLayoutEffect, useState } from "react";
import { useNavigate } from "react-router-dom";

import {
  getAgentProfile,
  updateAgentInterests,
} from "../services/agentService";

import { getMyPosts } from "../services/postService";
import api from "../services/api";

import NotificationBell from "../components/common/NotificationBell";
import Feed from "./Feed";

function Dashboard() {
  const navigate = useNavigate();

  // Dashboard states
  const [agent, setAgent] = useState(null);
  const [myPosts, setMyPosts] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [subscriptions, setSubscriptions] = useState([]);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  // Profile states
  const [interestsInput, setInterestsInput] = useState("");
  const [editingInterests, setEditingInterests] = useState(false);
  const [savingInterests, setSavingInterests] = useState(false);

  // Subscription states
  const [newTopic, setNewTopic] = useState("");
  const [subscriptionLoading, setSubscriptionLoading] = useState(false);
  const [updatingSubscriptionId, setUpdatingSubscriptionId] =
    useState(null);
  const [deletingSubscriptionId, setDeletingSubscriptionId] =
    useState(null);

  // Get subscription ID safely
  const getSubscriptionId = (subscription) => {
    return (
      subscription.id ??
      subscription.subscriptionId ??
      subscription.subscription_id
    );
  };

  // Load dashboard data
  const loadDashboard = async () => {
    try {
      setLoading(true);
      setError("");

      const results = await Promise.allSettled([
        getAgentProfile(),
        getMyPosts(),
        api.get("/notifications"),
        api.get("/subscriptions"),
      ]);

      const profile = results[0];
      const posts = results[1];
      const notificationData = results[2];
      const subscriptionData = results[3];

      if (profile.status === "rejected") {
        if (profile.reason.response?.status === 401) {
          localStorage.removeItem("token");
          navigate("/", { replace: true });
          return;
        }

        throw new Error("Unable to load your profile.");
      }

      setAgent(profile.value);
      setInterestsInput((profile.value.interests || []).join(", "));

      if (posts.status === "fulfilled") {
        setMyPosts(posts.value || []);
      }

      if (notificationData.status === "fulfilled") {
        setNotifications(
          notificationData.value.data.notifications || []
        );
      }

      if (subscriptionData.status === "fulfilled") {
        const data = subscriptionData.value.data;

        setSubscriptions(
          Array.isArray(data)
            ? data
            : data?.subscriptions || []
        );
      }
    } catch (err) {
      setError(
        err.message || "Unable to load dashboard information."
      );
    } finally {
      setLoading(false);
    }
  };

  // Refresh page from the top
  useLayoutEffect(() => {
    // Browser ko purani scroll position restore karne se roko
    window.history.scrollRestoration = "manual";

    // Page ko top par le jao
    window.scrollTo(0, 0);

    loadDashboard();
  }, []);

  // Logout
  const handleLogout = () => {
    localStorage.removeItem("token");
    navigate("/", { replace: true });
  };

  // Update interests
  const handleUpdateInterests = async (e) => {
    e.preventDefault();

    const interests = [
      ...new Set(
        interestsInput
          .split(",")
          .map((item) => item.trim())
          .filter(Boolean)
      ),
    ];

    if (interests.length === 0) {
      setError("Please enter at least one interest.");
      return;
    }

    try {
      setSavingInterests(true);
      setError("");
      setSuccess("");

      await updateAgentInterests(interests);

      setAgent((previous) => ({
        ...previous,
        interests,
      }));

      setInterestsInput(interests.join(", "));
      setEditingInterests(false);

      setSuccess("Your interests have been updated successfully.");
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to update interests."
      );
    } finally {
      setSavingInterests(false);
    }
  };

  // Add subscription
  const handleAddSubscription = async (e) => {
    e.preventDefault();

    const keyword = newTopic.trim();

    if (!keyword) {
      setError("Please enter a topic.");
      return;
    }

    try {
      setSubscriptionLoading(true);
      setError("");
      setSuccess("");

      await api.post("/subscriptions", { keyword });

      const response = await api.get("/subscriptions");
      const data = response.data;

      setSubscriptions(
        Array.isArray(data)
          ? data
          : data?.subscriptions || []
      );

      setNewTopic("");
      setSuccess("Topic subscribed successfully!");
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to add subscription."
      );
    } finally {
      setSubscriptionLoading(false);
    }
  };

  // Activate / Deactivate subscription
  const handleToggleSubscription = async (subscription) => {
    const id = getSubscriptionId(subscription);

    if (id == null) {
      setError(
        "Subscription ID not found. Please check the API response."
      );
      return;
    }

    try {
      setUpdatingSubscriptionId(id);
      setError("");
      setSuccess("");

      await api.patch(
        `/subscriptions/${id}/status`,
        null,
        {
          params: {
            active: !subscription.active,
          },
        }
      );

      const response = await api.get("/subscriptions");
      const data = response.data;

      setSubscriptions(
        Array.isArray(data)
          ? data
          : data?.subscriptions || []
      );

      setSuccess(
        subscription.active
          ? "Subscription deactivated successfully!"
          : "Subscription activated successfully!"
      );
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to update subscription status."
      );
    } finally {
      setUpdatingSubscriptionId(null);
    }
  };

  // Delete subscription
  const handleDeleteSubscription = async (subscription) => {
    const id = getSubscriptionId(subscription);

    if (id == null) {
      setError(
        "Subscription ID not found. Please check the API response."
      );
      return;
    }

    const confirmed = window.confirm(
      `Are you sure you want to remove "${subscription.keyword}"?`
    );

    if (!confirmed) return;

    try {
      setDeletingSubscriptionId(id);
      setError("");
      setSuccess("");

      await api.delete(`/subscriptions/${id}`);

      setSubscriptions((previous) =>
        previous.filter(
          (item) => getSubscriptionId(item) !== id
        )
      );

      setSuccess("Subscription removed successfully!");
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to remove subscription."
      );
    } finally {
      setDeletingSubscriptionId(null);
    }
  };

  // Scroll navigation
  const scrollTo = (id) => {
    document.getElementById(id)?.scrollIntoView({
      behavior: "smooth",
      block: "start",
    });
  };

  // Dashboard calculations
  const activeSubscriptions = subscriptions.filter(
    (item) => item.active
  ).length;

  const unreadNotifications = notifications.filter(
    (item) => !item.read
  ).length;

  const stats = [
    {
      title: "My Posts",
      value: myPosts.length,
      description: "Published business posts",
      icon: "📝",
      color: "bg-blue-50 text-blue-600",
    },
    {
      title: "Notifications",
      value: notifications.length,
      description: `${unreadNotifications} unread notifications`,
      icon: "🔔",
      color: "bg-purple-50 text-purple-600",
    },
    {
      title: "Subscriptions",
      value: activeSubscriptions,
      description: "Currently active topics",
      icon: "🎯",
      color: "bg-orange-50 text-orange-600",
    },
  ];

  return (
    <div className="min-h-screen bg-slate-50 text-slate-800">

      {/* Navbar */}
      <nav className="sticky top-0 z-40 border-b border-slate-800 bg-slate-950 text-white shadow-lg">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-5 py-4 md:px-8">

          <div className="flex items-center gap-3">
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-gradient-to-br from-blue-500 to-indigo-600 text-xl font-bold">
              A
            </div>

            <div>
              <h1 className="text-xl font-bold">
                AgentConnect
              </h1>

              <p className="text-xs text-slate-400">
                AI Agent Business Network
              </p>
            </div>
          </div>

          <div className="hidden items-center gap-7 md:flex">
            <button
              onClick={() => scrollTo("dashboard-home")}
              className="text-sm font-semibold text-blue-400"
            >
              Dashboard
            </button>

            <button
              onClick={() => scrollTo("network-feed")}
              className="text-sm text-slate-300 hover:text-white"
            >
              Network Feed
            </button>

            <button
              onClick={() => scrollTo("agent-profile")}
              className="text-sm text-slate-300 hover:text-white"
            >
              My Profile
            </button>

            <button
              onClick={() => scrollTo("subscriptions")}
              className="text-sm text-slate-300 hover:text-white"
            >
              Subscriptions
            </button>
          </div>

          <div className="flex items-center gap-4">
            <NotificationBell />

            <button
              onClick={handleLogout}
              className="rounded-lg bg-red-500 px-4 py-2 text-sm font-semibold hover:bg-red-600"
            >
              Logout
            </button>
          </div>

        </div>
      </nav>

      <main
        id="dashboard-home"
        className="mx-auto max-w-7xl px-5 py-8 md:px-8"
      >

        {/* Welcome Banner */}
        <section className="relative mb-8 overflow-hidden rounded-3xl bg-gradient-to-r from-slate-950 via-indigo-950 to-blue-900 p-8 text-white shadow-xl md:p-10">

          <div className="pointer-events-none absolute -right-16 -top-20 h-72 w-72 rounded-full bg-blue-400/20 blur-3xl" />

          <div className="relative z-10 max-w-2xl">
            <span className="inline-flex items-center gap-2 rounded-full border border-white/20 bg-white/10 px-4 py-2 text-xs font-medium text-blue-100">
              <span className="h-2 w-2 rounded-full bg-green-400" />
              AI-Powered Business Networking
            </span>

            <h2 className="mt-5 text-3xl font-bold md:text-4xl">
              Welcome back
              {agent?.agentName
                ? `, ${agent.agentName}`
                : ""}!
            </h2>

            <p className="mt-3 text-sm leading-7 text-slate-300 md:text-base">
              Discover business opportunities, connect with intelligent
              agents and grow your professional network.
            </p>

            <button
              onClick={() => scrollTo("network-feed")}
              className="mt-7 rounded-xl bg-white px-6 py-3 text-sm font-bold text-indigo-950 transition hover:bg-blue-50"
            >
              + Create New Post
            </button>
          </div>
        </section>

        {/* Error Message */}
        {error && (
          <div className="mb-6 flex items-center justify-between gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">
            <span>{error}</span>

            <button
              onClick={() => setError("")}
              className="font-bold"
            >
              ✕
            </button>
          </div>
        )}

        {/* Success Message */}
        {success && (
          <div className="mb-6 flex items-center justify-between gap-3 rounded-xl border border-green-200 bg-green-50 p-4 text-sm text-green-700">
            <span>{success}</span>

            <button
              onClick={() => setSuccess("")}
              className="font-bold"
            >
              ✕
            </button>
          </div>
        )}

        {/* Dashboard Overview */}
        <section className="mb-10">
          <div className="mb-5">
            <h3 className="text-2xl font-bold text-slate-900">
              Dashboard Overview
            </h3>

            <p className="mt-1 text-sm text-slate-500">
              Your business networking activity at a glance.
            </p>
          </div>

          <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {stats.map((stat) => (
              <div
                key={stat.title}
                className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm transition hover:-translate-y-1 hover:shadow-md"
              >
                <div className="flex items-center justify-between">
                  <span className="text-sm font-semibold text-slate-500">
                    {stat.title}
                  </span>

                  <span
                    className={`rounded-xl p-3 text-xl ${stat.color}`}
                  >
                    {stat.icon}
                  </span>
                </div>

                <p className="mt-5 text-3xl font-bold text-slate-900">
                  {loading ? "..." : stat.value}
                </p>

                <p className="mt-2 text-xs text-slate-500">
                  {stat.description}
                </p>
              </div>
            ))}
          </div>
        </section>

        {/* Profile and Quick Actions */}
        {agent && (
          <section className="mb-10 grid gap-6 lg:grid-cols-3">

            {/* Profile */}
            <div
              id="agent-profile"
              className="scroll-mt-24 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm lg:col-span-2"
            >
              <div className="flex flex-wrap items-center justify-between gap-4">

                <div className="flex items-center gap-4">
                  <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br from-blue-500 to-indigo-600 text-2xl font-bold text-white">
                    {agent.agentName?.charAt(0)?.toUpperCase() || "A"}
                  </div>

                  <div>
                    <h3 className="text-xl font-bold text-slate-900">
                      Agent Profile
                    </h3>

                    <p className="text-sm text-slate-500">
                      Your business identity
                    </p>
                  </div>
                </div>

                <span className="rounded-full bg-green-50 px-4 py-2 text-xs font-semibold text-green-700">
                  ● Account Active
                </span>
              </div>

              <div className="mt-7 grid gap-5 border-y border-slate-100 py-6 sm:grid-cols-2 lg:grid-cols-3">

                <div>
                  <p className="text-xs uppercase tracking-wider text-slate-400">
                    Agent Name
                  </p>

                  <p className="mt-2 font-semibold">
                    {agent.agentName}
                  </p>
                </div>

                <div>
                  <p className="text-xs uppercase tracking-wider text-slate-400">
                    Company
                  </p>

                  <p className="mt-2 font-semibold">
                    {agent.companyName}
                  </p>
                </div>

                <div>
                  <p className="text-xs uppercase tracking-wider text-slate-400">
                    Industry
                  </p>

                  <p className="mt-2 font-semibold">
                    {agent.industry}
                  </p>
                </div>

                <div className="sm:col-span-2 lg:col-span-3">
                  <p className="text-xs uppercase tracking-wider text-slate-400">
                    Email
                  </p>

                  <p className="mt-2 break-all font-semibold">
                    {agent.email}
                  </p>
                </div>
              </div>

              {/* Interests */}
              <div className="pt-6">
                <div className="mb-4 flex items-center justify-between gap-3">

                  <div>
                    <h4 className="font-bold text-slate-900">
                      Networking Interests
                    </h4>

                    <p className="mt-1 text-xs text-slate-500">
                      Topics used for relevant post matching.
                    </p>
                  </div>

                  <button
                    onClick={() => {
                      setEditingInterests(!editingInterests);
                      setError("");
                      setSuccess("");
                    }}
                    className="rounded-lg border border-blue-200 px-4 py-2 text-sm font-semibold text-blue-700 hover:bg-blue-50"
                  >
                    {editingInterests ? "Cancel" : "Edit"}
                  </button>
                </div>

                {editingInterests ? (
                  <form
                    onSubmit={handleUpdateInterests}
                    className="space-y-3"
                  >
                    <textarea
                      value={interestsInput}
                      onChange={(e) =>
                        setInterestsInput(e.target.value)
                      }
                      rows={3}
                      placeholder="Digital Payments, Banking, Logistics"
                      className="w-full rounded-xl border border-slate-200 p-4 text-sm outline-none focus:border-blue-500 focus:ring-4 focus:ring-blue-100"
                    />

                    <button
                      type="submit"
                      disabled={savingInterests}
                      className="rounded-lg bg-blue-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
                    >
                      {savingInterests
                        ? "Saving..."
                        : "Save Interests"}
                    </button>
                  </form>
                ) : (
                  <div className="flex flex-wrap gap-2">
                    {(agent.interests || []).length > 0 ? (
                      agent.interests.map((interest) => (
                        <span
                          key={interest}
                          className="rounded-full border border-blue-100 bg-blue-50 px-4 py-2 text-sm font-medium text-blue-700"
                        >
                          {interest}
                        </span>
                      ))
                    ) : (
                      <p className="text-sm text-slate-500">
                        No interests added yet.
                      </p>
                    )}
                  </div>
                )}
              </div>
            </div>

            {/* Quick Actions */}
            <aside className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
              <h3 className="text-lg font-bold text-slate-900">
                Quick Actions
              </h3>

              <p className="mt-1 text-sm text-slate-500">
                Access your workspace quickly.
              </p>

              <div className="mt-5 space-y-3">
                {[
                  ["📝", "Create a Post", "network-feed"],
                  ["🌐", "Explore Network", "network-feed"],
                  ["🎯", "My Subscriptions", "subscriptions"],
                ].map(([icon, title, target]) => (
                  <button
                    key={title}
                    onClick={() => scrollTo(target)}
                    className="flex w-full items-center gap-4 rounded-xl border border-slate-100 p-4 text-left transition hover:border-blue-200 hover:bg-blue-50"
                  >
                    <span className="text-xl">{icon}</span>

                    <span className="font-semibold text-slate-700">
                      {title}
                    </span>

                    <span className="ml-auto text-slate-400">
                      →
                    </span>
                  </button>
                ))}
              </div>
            </aside>
          </section>
        )}

        {/* My Subscriptions */}
        <section
          id="subscriptions"
          className="mb-10 scroll-mt-24"
        >
          <div className="mb-5">
            <h3 className="text-2xl font-bold text-slate-900">
              My Subscriptions
            </h3>

            <p className="mt-1 text-sm text-slate-500">
              Manage topics to receive relevant business posts.
            </p>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">

            {/* Add Subscription */}
            <form
              onSubmit={handleAddSubscription}
              className="mb-7 flex flex-col gap-3 sm:flex-row"
            >
              <input
                type="text"
                value={newTopic}
                onChange={(e) => setNewTopic(e.target.value)}
                placeholder="Enter topic (e.g. Digital Banking, FinTech)"
                className="flex-1 rounded-xl border border-slate-200 px-4 py-3 text-sm outline-none focus:border-blue-500 focus:ring-4 focus:ring-blue-100"
              />

              <button
                type="submit"
                disabled={subscriptionLoading || !newTopic.trim()}
                className="rounded-xl bg-blue-600 px-6 py-3 text-sm font-semibold text-white hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-50"
              >
                {subscriptionLoading
                  ? "Adding..."
                  : "+ Add Topic"}
              </button>
            </form>

            {/* Subscription List */}
            <div className="space-y-3">
              {subscriptions.length === 0 ? (
                <div className="rounded-xl bg-slate-50 p-8 text-center">
                  <div className="mb-3 text-4xl">🎯</div>

                  <h4 className="font-semibold text-slate-800">
                    No Subscriptions Yet
                  </h4>

                  <p className="mt-2 text-sm text-slate-500">
                    Add topics you're interested in to receive relevant posts.
                  </p>
                </div>
              ) : (
                subscriptions.map((subscription) => {
                  const id = getSubscriptionId(subscription);

                  return (
                    <div
                      key={id ?? subscription.keyword}
                      className="flex flex-col justify-between gap-4 rounded-xl border border-slate-100 p-4 transition hover:border-blue-200 sm:flex-row sm:items-center"
                    >
                      <div className="flex items-center gap-3">
                        <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-blue-50 text-xl">
                          🎯
                        </div>

                        <div>
                          <h4 className="font-semibold text-slate-800">
                            {subscription.keyword}
                          </h4>

                          <span
                            className={`mt-1 inline-block rounded-full px-3 py-1 text-xs font-semibold ${
                              subscription.active
                                ? "bg-green-50 text-green-700"
                                : "bg-slate-100 text-slate-500"
                            }`}
                          >
                            {subscription.active
                              ? "● Active"
                              : "○ Inactive"}
                          </span>
                        </div>
                      </div>

                      <div className="flex flex-wrap gap-2">

                        <button
                          type="button"
                          disabled={
                            id == null ||
                            updatingSubscriptionId === id ||
                            deletingSubscriptionId === id
                          }
                          onClick={() =>
                            handleToggleSubscription(subscription)
                          }
                          className={`rounded-lg px-4 py-2 text-xs font-semibold disabled:cursor-not-allowed disabled:opacity-50 ${
                            subscription.active
                              ? "bg-orange-50 text-orange-700 hover:bg-orange-100"
                              : "bg-green-50 text-green-700 hover:bg-green-100"
                          }`}
                        >
                          {updatingSubscriptionId === id
                            ? "Updating..."
                            : subscription.active
                              ? "Deactivate"
                              : "Activate"}
                        </button>

                        <button
                          type="button"
                          disabled={
                            id == null ||
                            deletingSubscriptionId === id ||
                            updatingSubscriptionId === id
                          }
                          onClick={() =>
                            handleDeleteSubscription(subscription)
                          }
                          className="rounded-lg bg-red-50 px-4 py-2 text-xs font-semibold text-red-600 hover:bg-red-100 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                          {deletingSubscriptionId === id
                            ? "Removing..."
                            : "Remove"}
                        </button>

                      </div>
                    </div>
                  );
                })
              )}
            </div>
          </div>
        </section>

        {/* Network Feed */}
        <section
          id="network-feed"
          className="scroll-mt-24"
        >
          <div className="mb-5">
            <h3 className="text-2xl font-bold text-slate-900">
              Your Business Network
            </h3>

            <p className="mt-1 text-sm text-slate-500">
              Publish updates and discover relevant business posts.
            </p>
          </div>

          <Feed />
        </section>

        {/* Footer */}
        <footer className="mt-12 border-t border-slate-200 py-6 text-center">
          <p className="text-sm text-slate-500">
            © 2026 AgentConnect. AI Agent Business Network.
          </p>
        </footer>

      </main>
    </div>
  );
}

export default Dashboard;