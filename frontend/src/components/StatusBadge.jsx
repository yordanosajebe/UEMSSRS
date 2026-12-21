const STATUS_MAP = {
  // Backend CaseStatus enum
  OPEN: { label: "Open", tone: "pending" },
  UNDER_REVIEW: { label: "Under Review", tone: "pending" },
  INVESTIGATION: { label: "Under Investigation", tone: "investigation" },
  PENDING_DECISION: { label: "Pending Decision", tone: "investigation" },
  RESOLVED: { label: "Resolved", tone: "resolved" },
  CLOSED: { label: "Closed", tone: "resolved" },

  // Backend ReportStatus enum
  SUBMITTED: { label: "Submitted", tone: "pending" },
  ACCEPTED: { label: "Accepted", tone: "investigation" },
  REFERRED: { label: "Referred", tone: "investigation" },

  // Legacy / display aliases
  PENDING_REVIEW: { label: "Pending Review", tone: "pending" },
  "PENDING REVIEW": { label: "Pending Review", tone: "pending" },
  "AWAITING REVIEW": { label: "Awaiting Review", tone: "pending" },
  "UNDER REVIEW": { label: "Under Review", tone: "pending" },
  UNDER_INVESTIGATION: { label: "Under Investigation", tone: "investigation" },
  "UNDER INVESTIGATION": { label: "Under Investigation", tone: "investigation" },
  "PENDING DECISION": { label: "Pending Decision", tone: "investigation" },
};

const PRIORITY_MAP = {
  HIGH: { label: "High", tone: "high" },
  MEDIUM: { label: "Medium", tone: "medium" },
  LOW: { label: "Low", tone: "low" },
};

export function StatusBadge({ status }) {
  const key = String(status || "").trim().toUpperCase();
  const entry = STATUS_MAP[key] || {
    label: status || "Unknown",
    tone: "pending",
  };

  return <span className={`ui-badge ui-badge--${entry.tone}`}>{entry.label}</span>;
}

export function PriorityBadge({ priority }) {
  const key = String(priority || "").trim().toUpperCase();
  const entry = PRIORITY_MAP[key] || {
    label: priority || "Normal",
    tone: "medium",
  };

  return <span className={`ui-priority ui-priority--${entry.tone}`}>{entry.label}</span>;
}
