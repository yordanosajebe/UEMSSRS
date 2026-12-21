import { Link } from "react-router-dom";
import { BellRing, Check, Eye, X } from "lucide-react";
import { useNotifications } from "../context/NotificationContext";

function NotificationBanner({ audience, onSelectNotification }) {
  const { getNotificationsFor, markAsRead, markAllAsRead } = useNotifications();

  const unread = getNotificationsFor(audience).filter((item) => !item.read);
  if (unread.length === 0) return null;

  const latest = unread[0];

  return (
    <div className="ui-notif-banner" role="status" aria-live="polite">
      <div className="ui-notif-banner-left">
        <div className="ui-notif-banner-icon">
          <BellRing size={19} />
        </div>
        <div>
          <strong>
            {latest.title}
            {unread.length > 1 ? ` (${unread.length} unread)` : ""}
          </strong>
          <p>{latest.message}</p>
        </div>
      </div>

      <div className="ui-notif-banner-actions">
        {audience === "OFFICER" && latest.caseReference ? (
          <Link
            to={`/cases/${latest.caseReference}`}
            className="ui-notif-banner-btn primary"
            onClick={() => markAsRead(latest.id)}
          >
            <Eye size={15} />
            View Case
          </Link>
        ) : (
          onSelectNotification && (
            <button
              type="button"
              className="ui-notif-banner-btn primary"
              onClick={() => {
                markAsRead(latest.id);
                onSelectNotification(latest);
              }}
            >
              <Eye size={15} />
              Review
            </button>
          )
        )}

        <button
          type="button"
          className="ui-notif-banner-btn"
          onClick={() => markAllAsRead(audience)}
        >
          <Check size={15} />
          Mark all read
        </button>

        <button
          type="button"
          className="ui-notif-banner-dismiss"
          onClick={() => markAsRead(latest.id)}
          aria-label="Dismiss notification alert"
        >
          <X size={16} />
        </button>
      </div>
    </div>
  );
}

export default NotificationBanner;
