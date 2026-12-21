import { useEffect, useState } from "react";
import { Archive, Bell, Check, CheckCheck, RefreshCw } from "lucide-react";
import { useNotifications } from "../context/NotificationContext";
import { useAuth } from "../context/AuthContext";
import { useToast } from "../context/ToastContext";
import { isAdminUser } from "../services/roleUtils";
import "../styles/dashboard.css";

function Notifications() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const {
    loading,
    fetchBackendNotifications,
    getNotificationsFor,
    markAsRead,
    archiveNotification,
    markAllAsRead,
  } = useNotifications();

  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);

  const audience = isAdminUser(user) ? "ADMIN" : "OFFICER";

  const items = getNotificationsFor(audience);

  const handleRefresh = async (targetPage = page) => {
    if (!user || user.isDemoPreview) return;
    const result = await fetchBackendNotifications({ page: targetPage, size: 10 });
    if (result?.totalPages) {
      setTotalPages(result.totalPages);
    }
  };

  useEffect(() => {
    handleRefresh(page);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [page, user?.id]);

  const handleArchive = async (id) => {
    await archiveNotification(id);
    showToast("Notification archived.", "info");
  };

  return (
    <div className="officer-dashboard">
      <div className="dashboard-header">
        <div>
          <span className="dashboard-eyebrow">ACCOUNT ALERTS</span>
          <h1>Notifications</h1>
          <p>View alerts about report submissions, case assignments, and updates.</p>
        </div>

        <div className="ui-portal-header-actions">
          <button
            type="button"
            className="ui-btn-secondary"
            onClick={() => markAllAsRead(audience)}
            disabled={items.every((n) => n.read)}
          >
            <CheckCheck size={16} />
            Mark All Read
          </button>
          <button
            type="button"
            className="dashboard-refresh"
            onClick={() => handleRefresh(page)}
            disabled={loading}
          >
            <RefreshCw size={16} />
            Refresh
          </button>
        </div>
      </div>

      <section className="dashboard-cases-section">
        {items.length === 0 ? (
          <div className="dashboard-empty">
            <Bell size={28} />
            <h3>No active notifications</h3>
            <p>You are all caught up.</p>
          </div>
        ) : (
          <div style={{ display: "flex", flexDirection: "column", gap: 12 }}>
            {items.map((item) => (
              <div
                key={item.id}
                style={{
                  display: "flex",
                  justifyContent: "space-between",
                  alignItems: "flex-start",
                  gap: 16,
                  padding: "16px 18px",
                  borderRadius: 10,
                  border: "1px solid #e2e8ef",
                  background: item.read ? "#ffffff" : "#f2fbf7",
                }}
              >
                <div style={{ flex: 1 }}>
                  <div
                    style={{
                      display: "flex",
                      alignItems: "center",
                      gap: 10,
                      marginBottom: 6,
                      flexWrap: "wrap",
                    }}
                  >
                    <strong style={{ color: "#17324f", fontSize: 15 }}>
                      {item.title}
                    </strong>
                    {item.type && (
                      <span className="ui-notif-ref">{item.type}</span>
                    )}
                    {!item.read && (
                      <span className="ui-notif-pill">Unread</span>
                    )}
                  </div>
                  <p style={{ color: "#475569", fontSize: 14, marginBottom: 6 }}>
                    {item.message}
                  </p>
                  <small style={{ color: "#94a3b8", fontSize: 12 }}>
                    {item.timeLabel}
                  </small>
                </div>

                <div style={{ display: "flex", gap: 8, flexShrink: 0 }}>
                  {!item.read && (
                    <button
                      type="button"
                      className="ui-btn-secondary"
                      onClick={() => markAsRead(item.id)}
                    >
                      <Check size={15} />
                      Mark Read
                    </button>
                  )}
                  <button
                    type="button"
                    className="ui-btn-secondary"
                    onClick={() => handleArchive(item.id)}
                  >
                    <Archive size={15} />
                    Archive
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}

        {totalPages > 1 && (
          <div
            className="dashboard-table-footer"
            style={{
              display: "flex",
              justifyContent: "flex-end",
              gap: 8,
              marginTop: 16,
            }}
          >
            <button
              type="button"
              className="ui-btn-secondary"
              disabled={page <= 0}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
            >
              Previous
            </button>
            <span style={{ alignSelf: "center", fontSize: 13 }}>
              Page {page + 1} of {totalPages}
            </span>
            <button
              type="button"
              className="ui-btn-secondary"
              disabled={page + 1 >= totalPages}
              onClick={() => setPage((p) => p + 1)}
            >
              Next
            </button>
          </div>
        )}
      </section>
    </div>
  );
}

export default Notifications;
