export const BACKEND_ROLES = {
  INTAKE_OFFICER: "INTAKE_OFFICER",
  CASE_MANAGER: "CASE_MANAGER",
  INVESTIGATOR: "INVESTIGATOR",
  DECISION_AUTHORITY: "DECISION_AUTHORITY",
  SYSTEM_ADMINISTRATOR: "SYSTEM_ADMINISTRATOR",
  AUDITOR: "AUDITOR",
};

export const ADMIN_ROLES = ["SYSTEM_ADMINISTRATOR", "ADMIN"];

export const STAFF_ROLES = [
  "SYSTEM_ADMINISTRATOR",
  "ADMIN",
  "INTAKE_OFFICER",
  "CASE_MANAGER",
  "INVESTIGATOR",
  "DECISION_AUTHORITY",
  "AUDITOR",
  "OFFICER",
  "SAFEGUARDING_OFFICER",
  "INVESTIGATION_OFFICER",
  "ETHICS_OFFICER",
];

const ROLE_ALIASES = {
  ADMIN: ["SYSTEM_ADMINISTRATOR", "ADMIN"],
  SYSTEM_ADMINISTRATOR: ["SYSTEM_ADMINISTRATOR", "ADMIN"],
  OFFICER: [
    "OFFICER",
    "INTAKE_OFFICER",
    "CASE_MANAGER",
    "INVESTIGATOR",
    "DECISION_AUTHORITY",
    "AUDITOR",
    "SAFEGUARDING_OFFICER",
    "INVESTIGATION_OFFICER",
    "ETHICS_OFFICER",
  ],
};

export function normalizeRole(role) {
  if (!role) return "";
  return String(role).replace(/^ROLE_/i, "").trim().toUpperCase();
}

export function formatRoleLabel(role) {
  const normalized = normalizeRole(role);
  const labels = {
    INTAKE_OFFICER: "Intake Officer",
    CASE_MANAGER: "Case Manager",
    INVESTIGATOR: "Investigator",
    DECISION_AUTHORITY: "Decision Authority",
    SYSTEM_ADMINISTRATOR: "System Administrator",
    AUDITOR: "Auditor",
    ADMIN: "System Administrator",
    OFFICER: "Safeguarding Officer",
  };
  return (
    labels[normalized] ||
    normalized
      .split("_")
      .map((part) => part.charAt(0) + part.slice(1).toLowerCase())
      .join(" ")
  );
}

export function userMatchesRoles(userRoles = [], allowedRoles = []) {
  if (!allowedRoles.length) return true;
  const normalizedUserRoles = userRoles.map(normalizeRole).filter(Boolean);
  if (!normalizedUserRoles.length) return false;

  return allowedRoles.some((allowed) => {
    const key = normalizeRole(allowed);
    const accepted = ROLE_ALIASES[key] || [key];
    return normalizedUserRoles.some((userRole) => accepted.includes(userRole));
  });
}

export function isAdminUser(user) {
  return userMatchesRoles(user?.roles || [], ADMIN_ROLES);
}

export function isStaffUser(user) {
  return userMatchesRoles(user?.roles || [], STAFF_ROLES);
}

export function getDefaultHomeForUser(user) {
  if (!user) return "/login";
  if (isAdminUser(user)) return "/admin/dashboard";
  if (isStaffUser(user)) return "/dashboard";
  return "/";
}
