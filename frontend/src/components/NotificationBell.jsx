import { useEffect, useRef, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import {
  Bell,
  CheckCheck,
  FilePlus2,
  Trash2,
  UserCheck,
} from "lucide-react";
import { useNotifications } from "../context/NotificationContext";

function NotificationBell({ audience, onSelectNotification }) {
  const navigate = useNavigate();
  const {
    getNotificationsFor,
    getUnreadCount,
    markAsRead,
    markAllAsRead,
    clearNotifications,
  } = useNotifications();

  const [open, setOpen] = useState(false);
  const containerRef = useRef(null);

  const items = getNotificationsFor(audience);
  const unreadCount = getUnreadCount(audience);

  useEffect(() => {
    if (!open) return;

    const handleOutsideClick = (event) => {
      if (containerRef.current && !containerRef.current.contains(event.target)) {
        setOpen(false);
      }
    };

    const handleEscape = (event) => {
      if (event.key === "Escape") {
        setOpen(false);
      }
    };

    document.addEventListener("mousedown", handleOutsideClick);
    document.addEventListener("keydown", handleEscape);
    return () => {
      document.removeEventListener("mousedown", handleOutsideClick);
      document.removeEventListener("keydown", handleEscape);
    };
  }, [open]);

  const handleItemClick = (item) => {
    markAsRead(item.id);
    setOpen(false);

    if (onSelectNotification) {
      onSelectNotification(item);
      return;
    }

    if (audience === "OFFICER" && item.caseReference) {
      navigate(`/cases/${item.caseReference}`);
    } else if (audience === "ADMIN") {
      navigate("/admin/dashboard");
    } else {
      navigate("/notifications");
    }
  };

  return (
    <div className="ui-notif-wrapper" ref={containerRef}>
      <button
        type="button"
        className={`ui-notif-trigger ${unreadCount > 0 ? "has-unread" : ""}`}
        onClick={() => setOpen((prev) => !prev)}
        aria-label={`Notifications (${unreadCount} unread)`}
        aria-expanded={open}
      >
        <Bell size={19} />
        {unreadCount > 0 && (
          <span className="ui-notif-badge">
            {unreadCount > 9 ? "9+" : unreadCount}
          </span>
        )}
      </button>

      {open && (
        <div
          className="ui-notif-dropdown"
          role="dialog"
          aria-label="Notifications"
        >
          <div className="ui-notif-header">
            <div className="ui-notif-header-title">
              <strong>Notifications</strong>
              {unreadCount > 0 && (
                <span className="ui-notif-pill">{unreadCount} new</span>
              )}
            </div>

            {items.length > 0 && (
              <div className="ui-notif-header-actions">
                {unreadCount > 0 && (
                  <button
                    type="button"
                    onClick={() => markAllAsRead(audience)}
                    title="Mark all as read"
                  >
                    <CheckCheck size={14} />
                    Mark read
                  </button>
                )}
                <button
                  type="button"
                  onClick={() => clearNotifications(audience)}
                  title="Archive all notifications"
                >
                  <Trash2 size={14} />
                  Clear
                </button>
              </div>
            )}
          </div>

          <div className="ui-notif-list">
            {items.length === 0 ? (
              <div className="ui-notif-empty">
                <Bell size={24} />
                <p>No notifications yet</p>
                <span>
                  {audience === "ADMIN"
                    ? "Alerts appear here when a reporter submits a new report."
                    : "Alerts appear here when an administrator assigns a case to you."}
                </span>
              </div>
            ) : (
              items.map((item) => {
                const Icon =
                  item.type === "CASE_ASSIGNED" ? UserCheck : FilePlus2;
                return (
                  <button
                    type="button"
                    key={item.id}
                    className={`ui-notif-item ${!item.read ? "unread" : ""}`}
                    onClick={() => handleItemClick(item)}
                  >
                    <div
                      className={`ui-notif-item-icon ${
                        item.type === "CASE_ASSIGNED" ? "officer" : "admin"
                      }`}
                    >
                      <Icon size={17} />
                    </div>

                    <div className="ui-notif-item-body">
                      <div className="ui-notif-item-top">
                        <strong>{item.title}</strong>
                        <span>{item.timeLabel}</span>
                      </div>
                      <p>{item.message}</p>
                      <div className="ui-notif-item-meta">
                        {item.caseReference && (
                          <span className="ui-notif-ref">
                            {item.caseReference}
                          </span>
                        )}
                        {item.priority && (
                          <span
                            className={`ui-notif-priority ${item.priority.toLowerCase()}`}
                          >
                            {item.priority}
                          </span>
                        )}
                      </div>
                    </div>

                    {!item.read && <span className="ui-notif-dot" />}
                  </button>
                );
              })
            )}
          </div>

          <div
            style={{
              padding: "10px 16px",
              borderTop: "1px solid #edf2f7",
              textAlign: "center",
              background: "#f8fafd",
            }}
          >
            <Link
              to="/notifications"
              onClick={() => setOpen(false)}
              style={{
                fontSize: 12,
                fontWeight: 600,
                color: "#269b7c",
              }}
            >
              View All Notifications
            </Link>
          </div>
        </div>
      )}
    </div>
  );
}

export default NotificationBell;
