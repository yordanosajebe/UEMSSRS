import api from "./api";

export const CASE_STATUSES = [
  "OPEN",
  "UNDER_REVIEW",
  "INVESTIGATION",
  "PENDING_DECISION",
  "RESOLVED",
  "CLOSED",
];

export const INVESTIGATION_ACTIVITY_TYPES = [
  { value: "DOCUMENT_REVIEW", label: "Document Review" },
  { value: "INTERVIEW", label: "Interview" },
  { value: "EVIDENCE_REVIEW", label: "Evidence Review" },
  { value: "CASE_ASSESSMENT", label: "Case Assessment" },
  { value: "INFORMATION_REQUEST", label: "Information Request" },
  { value: "FOLLOW_UP", label: "Follow Up" },
  { value: "OTHER", label: "Other" },
];

export const DECISION_TYPES = [
  { value: "NO_FURTHER_ACTION", label: "No Further Action" },
  { value: "REFERRED_FOR_FURTHER_REVIEW", label: "Referred for Further Review" },
  { value: "POLICY_ACTION_REQUIRED", label: "Policy Action Required" },
  { value: "RESOLVED", label: "Resolved" },
  { value: "OTHER", label: "Other" },
];

export function formatCaseDate(value) {
  if (!value) return "";
  const str = String(value);
  if (/^\d{4}-\d{2}-\d{2}$/.test(str)) return str;
  const parsed = new Date(str);
  if (Number.isNaN(parsed.getTime())) return str;
  return parsed.toISOString().split("T")[0];
}

export function normalizeCaseRecord(raw) {
  if (!raw) return null;
  const reference = raw.caseReference || raw.reference || String(raw.id || "");
  return {
    ...raw,
    id: raw.id || reference,
    caseReference: reference,
    reference,
    title: raw.title || "Untitled Case",
    summary: raw.summary || raw.description || "",
    description: raw.description || raw.summary || "",
    category: raw.categoryName || raw.category || "General",
    categoryName: raw.categoryName || raw.category || "General",
    priority: raw.priority || "Medium",
    status: raw.status || "OPEN",
    officer:
      raw.assignedOfficerName ||
      raw.assignedUsername ||
      raw.officer ||
      "Unassigned",
    date: formatCaseDate(raw.createdAt || raw.submittedAt || raw.date),
    createdAt: raw.createdAt || null,
    updatedAt: raw.updatedAt || null,
  };
}

const caseService = {
  getAllCases: async (params = {}) => {
    const response = await api.get("/cases", { params });
    return response.data;
  },

  getAssignedCases: async (params = {}) => {
    const response = await api.get("/cases/my-assigned", { params });
    return response.data;
  },

  getCaseById: async (id) => {
    const response = await api.get(`/cases/${encodeURIComponent(id)}`);
    return response.data;
  },

  createCase: async ({ caseReference, title, summary }) => {
    const response = await api.post("/cases", {
      caseReference,
      title,
      summary,
    });
    return response.data;
  },

  updateCase: async (caseId, { title, summary }) => {
    const response = await api.put(`/cases/${encodeURIComponent(caseId)}`, {
      title,
      summary,
    });
    return response.data;
  },

  getAssignments: async (caseId) => {
    const response = await api.get(`/cases/${encodeURIComponent(caseId)}/assignments`);
    return Array.isArray(response.data) ? response.data : [];
  },

  assignOfficer: async (caseId, payloadOrOfficerId) => {
    const body =
      typeof payloadOrOfficerId === "object" && payloadOrOfficerId !== null
        ? {
            assignedUserId:
              payloadOrOfficerId.assignedUserId || payloadOrOfficerId.officerId,
            roleId: payloadOrOfficerId.roleId || null,
            assignmentNotes: payloadOrOfficerId.assignmentNotes || "",
            assignmentReason:
              payloadOrOfficerId.assignmentReason || "Assigned for safeguarding review",
          }
        : {
            assignedUserId: payloadOrOfficerId,
            assignmentReason: "Assigned for safeguarding review",
          };

    const response = await api.post(
      `/cases/${encodeURIComponent(caseId)}/assignments`,
      body
    );
    return response.data;
  },

  endAssignment: async (caseId, assignmentId, reason) => {
    const response = await api.post(
      `/cases/${encodeURIComponent(caseId)}/assignments/${encodeURIComponent(assignmentId)}/end`,
      { reason }
    );
    return response.data;
  },

  getStatusHistory: async (caseId) => {
    const response = await api.get(
      `/cases/${encodeURIComponent(caseId)}/status-history`
    );
    return Array.isArray(response.data) ? response.data : [];
  },

  updateStatus: async (caseId, newStatus, changeReason = "Status updated via portal") => {
    const response = await api.patch(`/cases/${encodeURIComponent(caseId)}/status`, {
      newStatus,
      changeReason,
    });
    return response.data;
  },

  getLinkedReports: async (caseId) => {
    const response = await api.get(`/cases/${encodeURIComponent(caseId)}/reports`);
    return Array.isArray(response.data) ? response.data : [];
  },

  linkReport: async (caseId, reportId, linkingReason) => {
    const response = await api.post(
      `/cases/${encodeURIComponent(caseId)}/reports/${encodeURIComponent(reportId)}`,
      { linkingReason }
    );
    return response.data;
  },

  getActivities: async (caseId) => {
    const response = await api.get(`/cases/${encodeURIComponent(caseId)}/activities`);
    return Array.isArray(response.data) ? response.data : [];
  },

  recordActivity: async (caseId, payload) => {
    const response = await api.post(`/cases/${encodeURIComponent(caseId)}/activities`, {
      activityType: payload.activityType || "FOLLOW_UP",
      description: String(payload.description || payload.text || "").trim(),
      activityDate: payload.activityDate || new Date().toISOString(),
      outcomeNotes: payload.outcomeNotes ? payload.outcomeNotes.trim() : undefined,
    });
    return response.data;
  },

  addNote: async (caseId, textOrPayload) => {
    const payload =
      typeof textOrPayload === "string"
        ? { activityType: "FOLLOW_UP", description: textOrPayload }
        : textOrPayload;
    return caseService.recordActivity(caseId, payload);
  },

  getDecisions: async (caseId) => {
    const response = await api.get(`/cases/${encodeURIComponent(caseId)}/decisions`);
    return Array.isArray(response.data) ? response.data : [];
  },

  recordDecision: async (caseId, payload) => {
    const response = await api.post(`/cases/${encodeURIComponent(caseId)}/decisions`, {
      decisionType: payload.decisionType || "RESOLVED",
      rationale: String(payload.rationale || payload.summary || "").trim(),
      decisionReference: String(
        payload.decisionReference || payload.actionTaken || ""
      ).trim(),
      administrativeNotes: payload.administrativeNotes
        ? payload.administrativeNotes.trim()
        : undefined,
    });
    return response.data;
  },

  submitResolution: async (caseId, resolution) => {
    return caseService.recordDecision(caseId, {
      decisionType: resolution.decisionType || "RESOLVED",
      rationale: resolution.rationale || resolution.summary,
      decisionReference: resolution.decisionReference || resolution.actionTaken,
      administrativeNotes: resolution.administrativeNotes,
    });
  },

  getCommunications: async (caseId) => {
    const response = await api.get(
      `/cases/${encodeURIComponent(caseId)}/communications`
    );
    return Array.isArray(response.data) ? response.data : [];
  },

  sendCommunication: async (caseId, { recipientId, message, confidential = true }) => {
    const response = await api.post(
      `/cases/${encodeURIComponent(caseId)}/communications`,
      {
        recipientId,
        message: String(message || "").trim(),
        confidential: Boolean(confidential),
      }
    );
    return response.data;
  },

  getEvidence: async (caseId) => {
    const response = await api.get(`/cases/${encodeURIComponent(caseId)}/evidence`);
    return Array.isArray(response.data) ? response.data : [];
  },

  uploadEvidence: async (caseId, file, description = "") => {
    const formData = new FormData();
    formData.append("file", file);
    if (description) {
      formData.append("description", description);
    }
    const response = await api.post(
      `/cases/${encodeURIComponent(caseId)}/evidence`,
      formData
    );
    return response.data;
  },

  downloadEvidence: async (caseId, evidenceId, filename = "evidence") => {
    const response = await api.get(
      `/cases/${encodeURIComponent(caseId)}/evidence/${encodeURIComponent(evidenceId)}`,
      { responseType: "blob" }
    );

    const blobUrl = window.URL.createObjectURL(new Blob([response.data]));
    const link = document.createElement("a");
    link.href = blobUrl;
    link.setAttribute("download", filename);
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(blobUrl);
  },

  getEmailLogs: async (caseId) => {
    const response = await api.get(
      `/cases/${encodeURIComponent(caseId)}/email-logs`
    );
    return Array.isArray(response.data) ? response.data : [];
  },
};

export default caseService;
