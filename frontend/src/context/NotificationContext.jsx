import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
} from "react";
import { useAuth } from "./AuthContext";
import { useToast } from "./ToastContext";
import notificationService from "../services/notificationService";
import { isAdminUser } from "../services/roleUtils";

const NOTIFICATIONS_STORAGE_KEY = "uemssrs_notifications_v1";
const NOTIFICATIONS_UPDATED_EVENT = "uemssrs:notifications-updated";

const NotificationContext = createContext(null);

function loadStoredNotifications() {
  try {
    const raw = localStorage.getItem(NOTIFICATIONS_STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function saveStoredNotifications(items) {
  try {
    localStorage.setItem(NOTIFICATIONS_STORAGE_KEY, JSON.stringify(items));
    window.dispatchEvent(new CustomEvent(NOTIFICATIONS_UPDATED_EVENT));
  } catch {
    // Ignore storage errors
  }
}

function formatTimeLabel(dateInput) {
  const date = dateInput ? new Date(dateInput) : new Date();
  if (Number.isNaN(date.getTime())) return "";
  const hours = String(date.getHours()).padStart(2, "0");
  const minutes = String(date.getMinutes()).padStart(2, "0");
  const month = date.toLocaleString("en-US", { month: "short" });
  const day = date.getDate();
  return `${month} ${day}, ${hours}:${minutes}`;
}

function normalizeNotification(item, fallbackAudience = "USER") {
  return {
    id: item.id,
    audience: item.audience || fallbackAudience,
    type: item.type || "GENERAL",
    title: item.title || "Notification",
    message: item.message || "",
    caseReference: item.caseReference || "",
    category: item.category || "",
    priority: item.priority || "",
    targetOfficer: item.targetOfficer || "",
    read: Boolean(item.read),
    archived: Boolean(item.archived),
    createdAt: item.createdAt || new Date().toISOString(),
    readAt: item.readAt || null,
    archivedAt: item.archivedAt || null,
    timeLabel: item.timeLabel || formatTimeLabel(item.createdAt),
    fromBackend: Boolean(item.fromBackend || !item.audience),
  };
}

export function NotificationProvider({ children }) {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [notifications, setNotifications] = useState(loadStoredNotifications);
  const [backendUnreadCount, setBackendUnreadCount] = useState(null);
  const [loading, setLoading] = useState(false);

  const isBackendUser = Boolean(user && !user.isDemoPreview);

  const fetchBackendNotifications = useCallback(
    async ({ page = 0, size = 20 } = {}) => {
      if (!isBackendUser) return null;
      setLoading(true);
      try {
        const [pageData, unreadCount] = await Promise.all([
          notificationService.getNotifications({ page, size }),
          notificationService.getUnreadCount().catch(() => null),
        ]);

        const items = Array.isArray(pageData?.content)
          ? pageData.content
          : Array.isArray(pageData)
            ? pageData
            : [];

        const normalized = items
          .filter((item) => !item.archived)
          .map((item) => normalizeNotification({ ...item, fromBackend: true }, "USER"));

        setNotifications(normalized);
        if (typeof unreadCount === "number") {
          setBackendUnreadCount(unreadCount);
        } else {
          setBackendUnreadCount(normalized.filter((n) => !n.read).length);
        }

        return {
          ...pageData,
          content: normalized,
        };
      } catch {
        return null;
      } finally {
        setLoading(false);
      }
    },
    [isBackendUser]
  );

  useEffect(() => {
    if (isBackendUser) return undefined;

    const syncLocal = () => {
      setNotifications(loadStoredNotifications());
    };

    const handleStorage = (event) => {
      if (event.key !== NOTIFICATIONS_STORAGE_KEY) return;
      const prevIds = new Set(notifications.map((item) => item.id));
      const next = loadStoredNotifications();
      setNotifications(next);

      if (!user) return;
      const activeAudience = isAdminUser(user) ? "ADMIN" : "OFFICER";

      const newlyArrived = next.filter(
        (item) =>
          !prevIds.has(item.id) &&
          !item.read &&
          item.audience === activeAudience
      );

      newlyArrived.forEach((item) => {
        showToast(`${item.title}: ${item.message}`, "info", 5500);
      });
    };

    window.addEventListener(NOTIFICATIONS_UPDATED_EVENT, syncLocal);
    window.addEventListener("storage", handleStorage);

    return () => {
      window.removeEventListener(NOTIFICATIONS_UPDATED_EVENT, syncLocal);
      window.removeEventListener("storage", handleStorage);
    };
  }, [isBackendUser, notifications, showToast, user]);

  useEffect(() => {
    if (!isBackendUser) {
      return;
    }

    fetchBackendNotifications({ page: 0, size: 20 });
  }, [fetchBackendNotifications, isBackendUser, user?.id]);

  const addNotification = useCallback((payload) => {
    const now = new Date();
    const entry = {
      id: `${now.getTime()}-${Math.random().toString(36).slice(2, 7)}`,
      audience: payload.audience,
      type: payload.type,
      title: payload.title,
      message: payload.message,
      caseReference: payload.caseReference || "",
      category: payload.category || "",
      priority: payload.priority || "Medium",
      targetOfficer: payload.targetOfficer || "",
      createdAt: now.toISOString(),
      timeLabel: formatTimeLabel(now),
      read: false,
      archived: false,
    };

    const current = loadStoredNotifications();
    const next = [entry, ...current].slice(0, 50);
    saveStoredNotifications(next);
    setNotifications(next);
    return entry;
  }, []);

  const notifyAdminNewReport = useCallback(
    ({ caseReference, title, category, priority, anonymous }) => {
      return addNotification({
        audience: "ADMIN",
        type: "REPORT_RECEIVED",
        title: "New Report Submitted",
        message: `${caseReference} — ${title} (${category || "Misconduct"}, ${priority || "Medium"} priority)${anonymous ? " [Anonymous]" : ""}`,
        caseReference,
        category,
        priority,
      });
    },
    [addNotification]
  );

  const notifyOfficerAssigned = useCallback(
    ({ caseReference, title, category, priority, officerName }) => {
      return addNotification({
        audience: "OFFICER",
        type: "CASE_ASSIGNED",
        title: "New Case Assigned",
        message: `${caseReference} — ${title} has been assigned to ${officerName}.`,
        caseReference,
        category,
        priority,
        targetOfficer: officerName,
      });
    },
    [addNotification]
  );

  const matchesOfficer = useCallback(
    (item) => {
      if (item.audience === "USER") return true;
      if (item.audience !== "OFFICER") return false;
      if (!user || user.isDemoPreview || isAdminUser(user)) return true;
      if (!item.targetOfficer) return true;
      const userName = (user.name || "").toLowerCase();
      const target = item.targetOfficer.toLowerCase();
      if (userName === "safeguarding officer" || userName === "authorized officer") {
        return true;
      }
      return userName.includes(target) || target.includes(userName);
    },
    [user]
  );

  const getNotificationsFor = useCallback(
    (audience) => {
      if (isBackendUser) {
        return notifications.filter((item) => !item.archived);
      }

      return notifications.filter((item) => {
        if (item.archived) return false;
        if (audience === "ADMIN") return item.audience === "ADMIN";
        if (audience === "REPORTER" || audience === "USER") {
          return item.audience === "USER" || item.audience === "REPORTER";
        }
        return matchesOfficer(item);
      });
    },
    [isBackendUser, matchesOfficer, notifications]
  );

  const getUnreadCount = useCallback(
    (audience) => {
      if (isBackendUser && typeof backendUnreadCount === "number") {
        return backendUnreadCount;
      }
      return getNotificationsFor(audience).filter((item) => !item.read).length;
    },
    [backendUnreadCount, getNotificationsFor, isBackendUser]
  );

  const markAsRead = useCallback(
    async (id) => {
      if (isBackendUser) {
        setNotifications((prev) =>
          prev.map((item) => (item.id === id ? { ...item, read: true } : item))
        );
        setBackendUnreadCount((prev) =>
          typeof prev === "number" ? Math.max(0, prev - 1) : prev
        );
        try {
          const updated = await notificationService.markAsRead(id);
          setNotifications((prev) =>
            prev.map((item) =>
              item.id === id
                ? normalizeNotification({ ...updated, fromBackend: true }, "USER")
                : item
            )
          );
        } catch {
          fetchBackendNotifications();
        }
        return;
      }

      const next = loadStoredNotifications().map((item) =>
        item.id === id ? { ...item, read: true } : item
      );
      saveStoredNotifications(next);
      setNotifications(next);
    },
    [fetchBackendNotifications, isBackendUser]
  );

  const archiveNotification = useCallback(
    async (id) => {
      if (isBackendUser) {
        const target = notifications.find((item) => item.id === id);
        setNotifications((prev) => prev.filter((item) => item.id !== id));
        if (target && !target.read) {
          setBackendUnreadCount((prev) =>
            typeof prev === "number" ? Math.max(0, prev - 1) : prev
          );
        }
        try {
          await notificationService.archiveNotification(id);
        } catch {
          fetchBackendNotifications();
        }
        return;
      }

      const next = loadStoredNotifications().filter((item) => item.id !== id);
      saveStoredNotifications(next);
      setNotifications(next);
    },
    [fetchBackendNotifications, isBackendUser, notifications]
  );

  const markAllAsRead = useCallback(
    async (audience) => {
      if (isBackendUser) {
        const unreadIds = notifications
          .filter((item) => !item.read && !item.archived)
          .map((item) => item.id);
        if (!unreadIds.length) return;

        setNotifications((prev) =>
          prev.map((item) => ({ ...item, read: true }))
        );
        setBackendUnreadCount(0);
        try {
          await notificationService.markAllAsRead(unreadIds);
        } catch {
          fetchBackendNotifications();
        }
        return;
      }

      const next = loadStoredNotifications().map((item) => {
        const match =
          audience === "ADMIN" ? item.audience === "ADMIN" : matchesOfficer(item);
        return match ? { ...item, read: true } : item;
      });
      saveStoredNotifications(next);
      setNotifications(next);
    },
    [fetchBackendNotifications, isBackendUser, matchesOfficer, notifications]
  );

  const clearNotifications = useCallback(
    async (audience) => {
      if (isBackendUser) {
        const activeIds = notifications.map((item) => item.id);
        setNotifications([]);
        setBackendUnreadCount(0);
        try {
          await Promise.all(
            activeIds.map((id) => notificationService.archiveNotification(id))
          );
        } catch {
          fetchBackendNotifications();
        }
        return;
      }

      const next = loadStoredNotifications().filter((item) => {
        const match =
          audience === "ADMIN" ? item.audience === "ADMIN" : matchesOfficer(item);
        return !match;
      });
      saveStoredNotifications(next);
      setNotifications(next);
    },
    [fetchBackendNotifications, isBackendUser, matchesOfficer, notifications]
  );

  const value = useMemo(
    () => ({
      notifications,
      loading,
      fetchBackendNotifications,
      notifyAdminNewReport,
      notifyOfficerAssigned,
      getNotificationsFor,
      getUnreadCount,
      markAsRead,
      archiveNotification,
      markAllAsRead,
      clearNotifications,
    }),
    [
      archiveNotification,
      clearNotifications,
      fetchBackendNotifications,
      getNotificationsFor,
      getUnreadCount,
      loading,
      markAllAsRead,
      markAsRead,
      notifications,
      notifyAdminNewReport,
      notifyOfficerAssigned,
    ]
  );

  return (
    <NotificationContext.Provider value={value}>
      {children}
    </NotificationContext.Provider>
  );
}

export function useNotifications() {
  const ctx = useContext(NotificationContext);
  if (!ctx) {
    throw new Error("useNotifications must be used inside NotificationProvider");
  }
  return ctx;
}
