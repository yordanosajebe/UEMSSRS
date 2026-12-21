import api from "./api";

const adminService = {
  getDashboardSummary: async () => {
    const response = await api.get("/admin/dashboard");
    return response.data;
  },

  getAllReports: async (params = {}) => {
    const response = await api.get("/admin/reports", { params });
    return response.data;
  },

  updateReportStatus: async (reportId, newStatus, changeReason = "") => {
    const response = await api.patch(
      `/admin/reports/${encodeURIComponent(reportId)}/status`,
      {
        newStatus,
        changeReason,
      }
    );
    return response.data;
  },

  getCategories: async () => {
    const response = await api.get("/admin/categories");
    return response.data;
  },

  createCategory: async ({ name, description }) => {
    const response = await api.post("/admin/categories", { name, description });
    return response.data;
  },

  updateCategory: async (categoryId, { name, description }) => {
    const response = await api.put(
      `/admin/categories/${encodeURIComponent(categoryId)}`,
      { name, description }
    );
    return response.data;
  },

  getOfficers: async (params = {}) => {
    const response = await api.get("/admin/officers", { params });
    return response.data;
  },

  createOfficer: async (payload) => {
    const response = await api.post("/admin/officers", payload);
    return response.data;
  },

  toggleOfficerStatus: async (id, enabled) => {
    const response = await api.patch(
      `/admin/officers/${encodeURIComponent(id)}/status`,
      { enabled, active: enabled }
    );
    return response.data;
  },

  updateOfficer: async (id, payload) => {
    const response = await api.put(
      `/admin/officers/${encodeURIComponent(id)}`,
      payload
    );
    return response.data;
  },

  deleteOfficer: async (id) => {
    const response = await api.delete(
      `/admin/officers/${encodeURIComponent(id)}`
    );
    return response.data;
  },

  getUsers: async (params = {}) => {
    const response = await api.get("/admin/users", { params });
    return response.data;
  },

  createUser: async (payload) => {
    const response = await api.post("/admin/users", payload);
    return response.data;
  },

  toggleUserStatus: async (id, enabled) => {
    const response = await api.patch(
      `/admin/users/${encodeURIComponent(id)}/status`,
      { enabled, active: enabled }
    );
    return response.data;
  },

  updateUser: async (id, payload) => {
    const response = await api.put(
      `/admin/users/${encodeURIComponent(id)}`,
      payload
    );
    return response.data;
  },

  deleteUser: async (id) => {
    const response = await api.delete(
      `/admin/users/${encodeURIComponent(id)}`
    );
    return response.data;
  },

  getRoles: async () => {
    const response = await api.get("/admin/roles");
    return response.data;
  },

  getUserRoles: async (userId) => {
    const response = await api.get(
      `/admin/users/${encodeURIComponent(userId)}/roles`
    );
    return response.data;
  },

  assignRole: async ({ userId, roleId, assignedById, assignmentReason }) => {
    const response = await api.post("/admin/user-roles", {
      userId,
      roleId,
      assignedById,
      assignmentReason,
    });
    return response.data;
  },

  revokeRole: async (userRoleId, revocationReason) => {
    const response = await api.post(
      `/admin/user-roles/${encodeURIComponent(userRoleId)}/revoke`,
      { revocationReason }
    );
    return response.data;
  },

  updateRolePermissions: async (roleId, permissions) => {
    const response = await api.put(
      `/admin/roles/${encodeURIComponent(roleId)}/permissions`,
      { permissions }
    );
    return response.data;
  },

  getAuditLogs: async (params = {}) => {
    const response = await api.get("/admin/audit-logs", { params });
    return response.data;
  },

  getPublicSettings: async () => {
    const response = await api.get("/settings/public");
    return response.data;
  },

  getSettings: async () => {
    const response = await api.get("/admin/settings");
    return response.data;
  },

  updateSettings: async (payload) => {
    const response = await api.put("/admin/settings", payload);
    return response.data;
  },

  sendTestEmail: async (recipientEmail) => {
    const response = await api.post("/admin/settings/test-email", {
      recipientEmail,
    });
    return response.data;
  },
};

export default adminService;
