import api from "./api";

const reportService = {
  /**
   * Fetch active safeguarding report categories from GET /api/categories.
   */
  getCategories: async () => {
    const response = await api.get("/categories");
    return Array.isArray(response.data) ? response.data : [];
  },

  /**
   * Fetch paginated reports submitted by the authenticated user from GET /api/reports.
   */
  getMyReports: async ({ page = 0, size = 10 } = {}) => {
    const response = await api.get("/reports", {
      params: { page, size },
    });
    return response.data;
  },

  /**
   * Fetch a single report by UUID from GET /api/reports/{reportId}.
   */
  getReportById: async (reportId) => {
    const response = await api.get(`/reports/${encodeURIComponent(reportId)}`);
    return response.data;
  },

  /**
   * Submit a report as an authenticated user via POST /api/reports (SubmitReportRequest JSON).
   */
  submitAuthenticatedReport: async (reportPayload) => {
    const response = await api.post("/reports", {
      title: String(reportPayload?.title || "").trim(),
      description: String(reportPayload?.description || "").trim(),
      anonymous: Boolean(reportPayload?.anonymous),
      categoryId: reportPayload?.categoryId,
    });
    return response.data;
  },

  /**
   * Submit a public/anonymous report (with optional evidence files) via POST /api/reports/public.
   */
  submitPublicReport: async (reportPayload, files = []) => {
    if (files.length > 0) {
      const formData = new FormData();
      formData.append(
        "report",
        new Blob([JSON.stringify(reportPayload)], { type: "application/json" })
      );
      files.forEach((file) => {
        formData.append("files", file);
      });
      const response = await api.post("/reports/public", formData);
      return response.data;
    }

    const response = await api.post("/reports/public", reportPayload);
    return response.data;
  },

  /**
   * Unified submission helper:
   * - Authenticated without files -> POST /api/reports (matches ReportApiController.submitReport)
   * - Public or with evidence files -> POST /api/reports/public (matches SecurityConfig permitAll)
   */
  submitReport: async (reportPayload, files = [], options = {}) => {
    const { isAuthenticated = false } = options;

    if (isAuthenticated && files.length === 0 && reportPayload?.categoryId) {
      return reportService.submitAuthenticatedReport(reportPayload);
    }

    return reportService.submitPublicReport(reportPayload, files);
  },

  /**
   * Look up a report's public tracking status via POST /api/cases/track.
   * Supports the reporter's private tracking secret or a reference-bound verified email session.
   */
  trackCase: async (caseReference, trackingSecret = "", options = {}) => {
    const response = await api.post("/cases/track", {
      caseReference: String(caseReference || "").trim(),
      trackingSecret: String(trackingSecret || "").trim(),
      accessToken: options?.accessToken ? String(options.accessToken).trim() : "",
      emailSessionToken: options?.emailSessionToken
        ? String(options.emailSessionToken).trim()
        : "",
    });
    return response.data;
  },

  /**
   * Send an anonymous follow-up message from the reporter to the assigned officer.
   */
  sendFollowUpMessage: async (
    caseReference,
    trackingSecret = "",
    message = "",
    options = {}
  ) => {
    const response = await api.post("/cases/track/messages", {
      caseReference: String(caseReference || "").trim(),
      trackingSecret: String(trackingSecret || "").trim(),
      accessToken: options?.accessToken ? String(options.accessToken).trim() : "",
      emailSessionToken: options?.emailSessionToken
        ? String(options.emailSessionToken).trim()
        : "",
      message: String(message || "").trim(),
    });
    return response.data;
  },

  /**
   * Re-send the latest report status update to the reporter's registered email.
   */
  resendStatusEmail: async (caseReference, trackingSecret = "", options = {}) => {
    const response = await api.post("/cases/track/resend-email", {
      caseReference: String(caseReference || "").trim(),
      trackingSecret: String(trackingSecret || "").trim(),
      accessToken: options?.accessToken ? String(options.accessToken).trim() : "",
      emailSessionToken: options?.emailSessionToken
        ? String(options.emailSessionToken).trim()
        : "",
    });
    return response.data;
  },

  /**
   * Request a reference-bound 6-digit code without disclosing whether the reference exists.
   */
  requestEmailVerificationCode: async (caseReference, email) => {
    const response = await api.post("/cases/track/email/request-code", {
      caseReference: String(caseReference || "").trim(),
      email: String(email || "").trim(),
    });
    return response.data;
  },

  /**
   * Verify the code and return the verified session token + one approved report status response.
   */
  verifyEmailCode: async (caseReference, email, code) => {
    const response = await api.post("/cases/track/email/verify", {
      caseReference: String(caseReference || "").trim(),
      email: String(email || "").trim(),
      code: String(code || "").trim(),
    });
    return response.data;
  },

};

export default reportService;
