const CASES_STORAGE_KEY = "uemssrs_shared_cases_v2";
const OFFICERS_STORAGE_KEY = "uemssrs_shared_officers_v2";
export const CASES_UPDATED_EVENT = "uemssrs:cases-updated";
export const OFFICERS_UPDATED_EVENT = "uemssrs:officers-updated";

export const OFFICER_ROLE_OPTIONS = [
  { value: "SAFEGUARDING_OFFICER", label: "Safeguarding Officer" },
  { value: "INVESTIGATION_OFFICER", label: "Investigation Officer" },
  { value: "ETHICS_OFFICER", label: "Ethics Officer" },
];

export const INITIAL_DEMO_OFFICERS = [
  {
    id: "off-1",
    username: "abebe.safeguarding",
    firstName: "Abebe",
    lastName: "Kebede",
    name: "Abebe Kebede",
    email: "abebe@bdu.edu.et",
    role: "SAFEGUARDING_OFFICER",
    enabled: true,
    status: "Active",
    cases: 1,
    mustChangePassword: false,
  },
  {
    id: "off-2",
    username: "mekdes.investigation",
    firstName: "Mekdes",
    lastName: "Alemu",
    name: "Mekdes Alemu",
    email: "mekdes@bdu.edu.et",
    role: "INVESTIGATION_OFFICER",
    enabled: true,
    status: "Active",
    cases: 1,
    mustChangePassword: false,
  },
  {
    id: "off-3",
    username: "dawit.ethics",
    firstName: "Dawit",
    lastName: "Tadesse",
    name: "Dawit Tadesse",
    email: "dawit@bdu.edu.et",
    role: "ETHICS_OFFICER",
    enabled: true,
    status: "Active",
    cases: 1,
    mustChangePassword: false,
  },
];

export const INITIAL_DEMO_CASES = [
  {
    id: "BDU-2026-001",
    reference: "BDU-2026-001",
    title: "Academic misconduct report",
    category: "Academic Integrity",
    priority: "High",
    status: "INVESTIGATION",
    officer: "Mekdes Alemu",
    date: "2026-12-01",
    location: "Main Campus — Registrar Building",
    anonymous: true,
    description: "A reported academic misconduct incident requiring investigation.",
    evidence: [
      {
        id: "ev-1",
        originalFileName: "exam_irregularity_statement.pdf",
        fileSize: 430080,
        uploadedAt: "2026-12-01",
      },
    ],
    activities: [],
    decision: null,
  },
  {
    id: "BDU-2026-002",
    reference: "BDU-2026-002",
    title: "Workplace harassment report",
    category: "Harassment and Discrimination",
    priority: "High",
    status: "OPEN",
    officer: "Unassigned",
    date: "2026-12-02",
    location: "Poly Campus — Engineering Block",
    anonymous: false,
    reporter: {
      name: "Confidential Reporter",
      role: "Academic Staff",
      email: "staff.member@bdu.edu.et",
      phone: "+251 91 000 0000",
    },
    description: "A workplace harassment complaint requiring investigation.",
    evidence: [],
    activities: [],
    decision: null,
  },
  {
    id: "BDU-2026-003",
    reference: "BDU-2026-003",
    title: "Misuse of university resources",
    category: "Financial or Procurement Misconduct",
    priority: "Medium",
    status: "INVESTIGATION",
    officer: "Dawit Tadesse",
    date: "2026-12-03",
    location: "Peda Campus — Procurement Office",
    anonymous: true,
    description: "A report concerning possible misuse of university resources.",
    evidence: [],
    activities: [],
    decision: null,
  },
  {
    id: "BDU-2026-004",
    reference: "BDU-2026-004",
    title: "Safeguarding concern",
    category: "Safeguarding and Welfare",
    priority: "Low",
    status: "RESOLVED",
    officer: "Abebe Kebede",
    date: "2026-12-04",
    location: "Zenzelma Campus",
    anonymous: true,
    description: "A safeguarding concern reviewed and resolved by authorized staff.",
    evidence: [
      {
        id: "ev-4",
        originalFileName: "incident_timeline.pdf",
        fileSize: 189440,
        uploadedAt: "2026-12-04",
      },
    ],
    activities: [],
    decision: {
      decisionType: "RESOLVED",
      decisionReference: "DEC-2026-004",
      rationale:
        "Investigation verified the safeguarding concern. Immediate support measures and formal disciplinary referral were completed.",
      administrativeNotes:
        "Referred to Ethics Committee & protective measures enacted.",
      decidedAt: "2026-12-06",
      decidedByUsername: "Abebe Kebede",
    },
  },
  {
    id: "BDU-2026-005",
    reference: "BDU-2026-005",
    title: "Unethical conduct report",
    category: "Other Ethical Concern",
    priority: "Medium",
    status: "UNDER_REVIEW",
    officer: "Unassigned",
    date: "2026-12-05",
    location: "Main Campus",
    anonymous: true,
    description: "A report concerning potential violation of university ethics.",
    evidence: [],
    activities: [],
    decision: null,
  },
];

const STATUS_TO_CODE = {
  Open: "OPEN",
  "Pending Review": "OPEN",
  "Awaiting Review": "UNDER_REVIEW",
  "Under Review": "UNDER_REVIEW",
  "Under Investigation": "INVESTIGATION",
  "Pending Decision": "PENDING_DECISION",
  Resolved: "RESOLVED",
  Closed: "CLOSED",
  PENDING_REVIEW: "OPEN",
  UNDER_INVESTIGATION: "INVESTIGATION",
};

const CODE_TO_STATUS = {
  OPEN: "Open",
  PENDING_REVIEW: "Pending Review",
  UNDER_REVIEW: "Under Review",
  INVESTIGATION: "Under Investigation",
  UNDER_INVESTIGATION: "Under Investigation",
  PENDING_DECISION: "Pending Decision",
  RESOLVED: "Resolved",
  CLOSED: "Closed",
};

export function toStatusCode(status) {
  return STATUS_TO_CODE[status] || String(status || "OPEN").toUpperCase();
}

export function toDisplayStatus(status) {
  return CODE_TO_STATUS[status] || status || "Open";
}

export function loadSharedOfficers() {
  try {
    const raw = localStorage.getItem(OFFICERS_STORAGE_KEY);
    if (!raw) {
      localStorage.setItem(
        OFFICERS_STORAGE_KEY,
        JSON.stringify(INITIAL_DEMO_OFFICERS)
      );
      return INITIAL_DEMO_OFFICERS;
    }
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) && parsed.length > 0
      ? parsed
      : INITIAL_DEMO_OFFICERS;
  } catch {
    return INITIAL_DEMO_OFFICERS;
  }
}

export function saveSharedOfficers(officers) {
  try {
    localStorage.setItem(OFFICERS_STORAGE_KEY, JSON.stringify(officers));
    window.dispatchEvent(new CustomEvent(OFFICERS_UPDATED_EVENT));
  } catch {
    // Ignore storage quota errors
  }
}

export function loadSharedCases() {
  try {
    const raw = localStorage.getItem(CASES_STORAGE_KEY);
    if (!raw) {
      localStorage.setItem(CASES_STORAGE_KEY, JSON.stringify(INITIAL_DEMO_CASES));
      return INITIAL_DEMO_CASES;
    }
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) && parsed.length > 0 ? parsed : INITIAL_DEMO_CASES;
  } catch {
    return INITIAL_DEMO_CASES;
  }
}

export function saveSharedCases(cases) {
  try {
    localStorage.setItem(CASES_STORAGE_KEY, JSON.stringify(cases));
    window.dispatchEvent(new CustomEvent(CASES_UPDATED_EVENT));
  } catch {
    // Ignore storage quota errors in restricted environments
  }
}

export function findSharedCase(referenceOrId) {
  const existing = loadSharedCases();
  return (
    existing.find(
      (item) =>
        String(item.id) === String(referenceOrId) ||
        String(item.reference) === String(referenceOrId)
    ) || null
  );
}

export function saveSharedCaseDetails(referenceOrId, updates) {
  const existing = loadSharedCases();
  let updatedItem = null;

  const updated = existing.map((item) => {
    const matches =
      String(item.id) === String(referenceOrId) ||
      String(item.reference) === String(referenceOrId);
    if (!matches) return item;

    updatedItem = {
      ...item,
      ...updates,
    };
    return updatedItem;
  });

  if (updatedItem) {
    saveSharedCases(updated);
  }
  return updatedItem;
}

export function addSubmittedCase({
  caseReference,
  title,
  category,
  priority,
  description,
  date,
  location,
  anonymous,
  reporter,
}) {
  const existing = loadSharedCases();
  const nextNumber = existing.length + 1;
  const reference =
    caseReference || `BDU-2026-${String(nextNumber).padStart(3, "0")}`;

  const alreadyExists = existing.some((item) => item.reference === reference);
  if (alreadyExists) return existing;

  const newCase = {
    id: reference,
    reference,
    title: title || "New Confidential Report",
    category: category || "Other Ethical Concern",
    priority: priority || "Medium",
    status: "OPEN",
    officer: "Unassigned",
    date: date || new Date().toISOString().split("T")[0],
    location: location || "",
    anonymous: anonymous !== false,
    reporter: anonymous === false ? reporter || null : null,
    description: description || "Newly submitted confidential report awaiting review.",
    evidence: [],
    activities: [],
    decision: null,
  };

  const updated = [newCase, ...existing];
  saveSharedCases(updated);
  return updated;
}

export function assignCaseOfficer(referenceOrId, officerName) {
  const existing = loadSharedCases();
  let updatedItem = null;

  const updated = existing.map((item) => {
    const matches =
      String(item.id) === String(referenceOrId) ||
      String(item.reference) === String(referenceOrId);
    if (!matches) return item;

    const code = toStatusCode(item.status);
    const nextStatus =
      officerName &&
      officerName !== "Unassigned" &&
      (code === "OPEN" || code === "UNDER_REVIEW")
        ? "INVESTIGATION"
        : item.status;

    updatedItem = {
      ...item,
      officer: officerName,
      status: nextStatus,
    };
    return updatedItem;
  });

  saveSharedCases(updated);
  return { cases: updated, updatedItem };
}

export function updateSharedCaseStatus(referenceOrId, status) {
  const existing = loadSharedCases();
  const normalizedCode = toStatusCode(status);

  const updated = existing.map((item) =>
    String(item.id) === String(referenceOrId) ||
    String(item.reference) === String(referenceOrId)
      ? { ...item, status: normalizedCode }
      : item
  );

  saveSharedCases(updated);
  return updated;
}

export { CASES_STORAGE_KEY, OFFICERS_STORAGE_KEY };
