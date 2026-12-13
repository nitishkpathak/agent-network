import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";

function NotificationBell() {
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [open, setOpen] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const navigate = useNavigate();

  const API_URL = `${
    import.meta.env.VITE_API_URL || "http://localhost:8080"
  }/api/v1`;

  const fetchNotifications = async () => {
    try {
      const response = await fetch(`${API_URL}/notifications`, {
        headers: {
          Authorization: `Bearer ${localStorage.getItem("token")}`,
        },
      });

      if (!response.ok) {
        throw new Error("Unable to load notifications");
      }

      const data = await response.json();

      setNotifications(data.notifications || []);
      setUnreadCount(data.unreadCount || 0);
      setError("");
    } catch (err) {
      setError(err.message);
    }
  };

  useEffect(() => {
    fetchNotifications();
  }, []);

  // Mark single notification as read
  const handleMarkAsRead = async (notification) => {
    try {
      setLoading(true);

      const type = notification.notificationType;

      const response = await fetch(
        `${API_URL}/notifications/${notification.notificationId}/read?type=${encodeURIComponent(type)}`,
        {
          method: "PATCH",
          headers: {
            Authorization: `Bearer ${localStorage.getItem("token")}`,
          },
        }
      );

      if (!response.ok) {
        throw new Error("Unable to mark notification as read");
      }

      await fetchNotifications();
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  // Mark all notifications as read
  const handleMarkAllAsRead = async () => {
    try {
      setLoading(true);

      const response = await fetch(
        `${API_URL}/notifications/read-all`,
        {
          method: "PATCH",
          headers: {
            Authorization: `Bearer ${localStorage.getItem("token")}`,
          },
        }
      );

      if (!response.ok) {
        throw new Error("Unable to mark all notifications as read");
      }

      await fetchNotifications();
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleNotificationClick = async (notification) => {
    try {
      if (!notification.read) {
        const type = notification.notificationType;

        const response = await fetch(
          `${API_URL}/notifications/${notification.notificationId}/read?type=${encodeURIComponent(type)}`,
          {
            method: "PATCH",
            headers: {
              Authorization: `Bearer ${localStorage.getItem("token")}`,
            },
          }
        );

        if (!response.ok) {
          throw new Error("Unable to mark notification as read");
        }
      }

      setOpen(false);
      await fetchNotifications();

      navigate("/dashboard", {
        state: {
          postId: notification.postId,
          commentId: notification.commentId || null,
        },
      });
    } catch (err) {
      setError(err.message);
    }
  };

  const formatDate = (date) => {
    if (!date) return "";

    return new Date(date).toLocaleString("en-IN", {
      day: "numeric",
      month: "short",
      hour: "2-digit",
      minute: "2-digit",
    });
  };

  const getNotificationLabel = (notification) => {
    if (notification.notificationType === "POST_ROUTING") {
      return "New post recommendation";
    }

    switch (notification.type) {
      case "POST_COMMENT":
        return "New comment";

      case "COMMENT_REPLY":
        return "New reply";

      case "POST_FEEDBACK":
        return "Post feedback";

      default:
        return "New activity";
    }
  };

  return (
    <div className="relative">
      <button
        onClick={() => {
          setOpen(!open);

          if (!open) {
            fetchNotifications();
          }
        }}
        className="relative rounded-lg bg-slate-800 p-3 hover:bg-slate-700"
        aria-label="Notifications"
      >
        <span className="text-xl">🔔</span>

        {unreadCount > 0 && (
          <span className="absolute -right-1 -top-1 flex h-5 min-w-5 items-center justify-center rounded-full bg-red-500 px-1 text-xs font-bold text-white">
            {unreadCount > 99 ? "99+" : unreadCount}
          </span>
        )}
      </button>

      {open && (
        <div className="absolute right-0 z-50 mt-3 w-80 max-w-[90vw] rounded-xl border border-slate-200 bg-white text-slate-900 shadow-xl sm:w-96">

          <div className="flex items-center justify-between border-b p-4">
            <div>
              <h3 className="font-bold">Notifications</h3>

              <span className="text-sm text-slate-500">
                {unreadCount} unread
              </span>
            </div>

            {unreadCount > 0 && (
              <button
                onClick={handleMarkAllAsRead}
                disabled={loading}
                className="text-xs font-semibold text-blue-600 hover:underline disabled:opacity-50"
              >
                {loading ? "Please wait..." : "Mark All as Read"}
              </button>
            )}
          </div>

          {error && (
            <p className="p-3 text-sm text-red-600">{error}</p>
          )}

          <div className="max-h-96 overflow-y-auto">
            {notifications.length === 0 ? (
              <p className="p-6 text-center text-sm text-slate-500">
                No notifications yet.
              </p>
            ) : (
              notifications.map((notification) => (
                <div
                  key={`${notification.notificationType}-${notification.notificationId}`}
                  onClick={() => handleNotificationClick(notification)}
                  className={`cursor-pointer border-b p-4 transition hover:bg-blue-100 ${
                    notification.read ? "bg-white" : "bg-blue-50"
                  }`}
                >
                  <div className="flex items-start justify-between gap-2">
                    <p className="text-sm font-semibold">
                      {getNotificationLabel(notification)}
                    </p>

                    {!notification.read && (
                      <span className="mt-1 h-2 w-2 shrink-0 rounded-full bg-blue-600" />
                    )}
                  </div>

                  <p className="mt-2 text-sm text-slate-700">
                    {notification.message ||
                      notification.postTitle ||
                      "You have a new notification."}
                  </p>

                  {notification.actorName && (
                    <p className="mt-2 text-xs text-slate-500">
                      By {notification.actorName}
                    </p>
                  )}

                  {notification.postTitle && (
                    <p className="mt-1 text-xs text-slate-500">
                      Post: {notification.postTitle}
                    </p>
                  )}

                  {notification.notificationType === "POST_ROUTING" && (
                    <div className="mt-2 text-xs text-slate-500">
                      Relevance:{" "}
                      {(
                        (notification.relevanceScore || 0) * 100
                      ).toFixed(0)}
                      %
                    </div>
                  )}

                  <div className="mt-3 flex items-center justify-between">
                    <span className="text-xs text-slate-400">
                      {formatDate(notification.createdAt)}
                    </span>

                    {!notification.read && (
                      <button
                        disabled={loading}
                        onClick={(event) => {
                          event.stopPropagation();
                          handleMarkAsRead(notification);
                        }}
                        className="text-xs font-semibold text-blue-600 hover:underline disabled:opacity-50"
                      >
                        Mark as read
                      </button>
                    )}
                  </div>

                  {notification.status && (
                    <p className="mt-2 text-xs text-slate-400">
                      {notification.status}
                    </p>
                  )}
                </div>
              ))
            )}
          </div>

          <button
            onClick={() => setOpen(false)}
            className="w-full p-3 text-sm font-semibold text-blue-600 hover:bg-slate-50"
          >
            Close
          </button>
        </div>
      )}
    </div>
  );
}

export default NotificationBell;