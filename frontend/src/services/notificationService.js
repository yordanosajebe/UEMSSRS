import api from "./api";

const notificationService = {
  getNotifications: async ({ page = 0, size = 20 } = {}) => {
    const response = await api.get("/notifications", {
      params: { page, size },
    });
    return response.data;
  },

  getUnreadCount: async () => {
    const response = await api.get("/notifications/unread-count");
    return response.data?.unreadCount ?? 0;
  },

  markAsRead: async (notificationId) => {
    const response = await api.post(
      `/notifications/${encodeURIComponent(notificationId)}/read`
    );
    return response.data;
  },

  archiveNotification: async (notificationId) => {
    const response = await api.post(
      `/notifications/${encodeURIComponent(notificationId)}/archive`
    );
    return response.data;
  },

  markAllAsRead: async (notificationIds = []) => {
    await Promise.all(
      notificationIds.map((id) =>
        api.post(`/notifications/${encodeURIComponent(id)}/read`)
      )
    );
    return { updated: notificationIds.length };
  },
};

export default notificationService;
