const BDU_API_BASE = (() => {
  if (typeof window !== "undefined" && window.UEMSSRS_API_BASE) {
    return String(window.UEMSSRS_API_BASE).replace(/\/+$/, "");
  }
  if (typeof window !== "undefined" && window.location.protocol.startsWith("http") && window.location.port === "8080") {
    return "";
  }
  return "http://localhost:8080";
})();

const BDU_ETHICS_KEYS = {
  USER: "bdu_uemssrs_user",
  AUTHORITIES: "bdu_uemssrs_authorities"
};

let cachedCsrf = null;

function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, ch => ({
    "&": "&amp;",
    "<": "&lt;",
    ">": "&gt;",
    '"': "&quot;",
    "'": "&#39;"
  }[ch]));
}

function clearCsrfToken() {
  cachedCsrf = null;
}

async function getCsrfToken(forceRefresh = false) {
  if (cachedCsrf && !forceRefresh) {
    return cachedCsrf;
  }
  const res = await fetch(`${BDU_API_BASE}/api/auth/csrf`, {
    method: "GET",
    credentials: "include",
    headers: { Accept: "application/json" }
  });
  if (!res.ok) {
    throw new Error("Unable to obtain CSRF security token from backend.");
  }
  cachedCsrf = await res.json();
  return cachedCsrf;
}

async function apiFetch(path, options = {}, retriedCsrf = false) {
  const method = (options.method || "GET").toUpperCase();
  const headers = new Headers(options.headers || {});
  if (!headers.has("Accept")) {
    headers.set("Accept", "application/json");
  }

  let body = options.body;
  if (body && typeof body === "object" && !(body instanceof FormData)) {
    if (!headers.has("Content-Type")) {
      headers.set("Content-Type", "application/json");
    }
    body = JSON.stringify(body);
  }

  if (!["GET", "HEAD", "OPTIONS"].includes(method)) {
    const csrf = await getCsrfToken();
    headers.set(csrf.headerName || "X-CSRF-TOKEN", csrf.token);
  }

  const res = await fetch(`${BDU_API_BASE}${path}`, {
    ...options,
    method,
    headers,
    body,
    credentials: "include"
  });

  if (res.status === 403 && !retriedCsrf && !["GET", "HEAD", "OPTIONS"].includes(method)) {
    await getCsrfToken(true);
    return apiFetch(path, options, true);
  }

  const text = await res.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = { message: text };
    }
  }

  if (!res.ok) {
    const err = new Error((data && data.message) || `Request failed (${res.status})`);
    err.status = res.status;
    err.data = data;
    err.fieldErrors = data && data.fieldErrors ? data.fieldErrors : null;
    throw err;
  }

  return data;
}

function getCurrentUser() {
  try {
    return JSON.parse(sessionStorage.getItem(BDU_ETHICS_KEYS.USER)) || null;
  } catch {
    return null;
  }
}

function getCurrentAuthorities() {
  try {
    const raw = JSON.parse(sessionStorage.getItem(BDU_ETHICS_KEYS.AUTHORITIES));
    return Array.isArray(raw) ? raw : [];
  } catch {
    return [];
  }
}

function setCurrentUser(user, authorities = null) {
  if (!user) {
    sessionStorage.removeItem(BDU_ETHICS_KEYS.USER);
    sessionStorage.removeItem(BDU_ETHICS_KEYS.AUTHORITIES);
    return;
  }
  sessionStorage.setItem(BDU_ETHICS_KEYS.USER, JSON.stringify(user));
  if (Array.isArray(authorities)) {
    sessionStorage.setItem(BDU_ETHICS_KEYS.AUTHORITIES, JSON.stringify(authorities));
  }
}

async function refreshCurrentUser() {
  try {
    const user = await apiFetch("/api/users/me");
    setCurrentUser(user);
    return user;
  } catch (err) {
    if (err.status === 401) {
      setCurrentUser(null);
      return null;
    }
    throw err;
  }
}

function isSafeguardingOfficer() {
  const staffRoles = new Set([
    "ROLE_INTAKE_OFFICER",
    "ROLE_CASE_MANAGER",
    "ROLE_INVESTIGATOR",
    "ROLE_DECISION_AUTHORITY",
    "ROLE_SYSTEM_ADMINISTRATOR",
    "ROLE_AUDITOR"
  ]);
  return getCurrentAuthorities().some(a => staffRoles.has(a));
}

async function logoutUser() {
  try {
    await apiFetch("/api/auth/logout", { method: "POST" });
  } catch {
    // Clear client state even if session already expired
  }
  clearCsrfToken();
  setCurrentUser(null);
  showToast("Signed out of Bahir Dar University UEMSSRS Portal.");
  setTimeout(() => {
    window.location.href = window.location.port === "8080" ? "/login?logout" : "login.html";
  }, 450);
}

function showToast(msg) {
  let box = document.querySelector(".toast-container");
  if (!box) {
    box = document.createElement("div");
    box.className = "toast-container";
    document.body.appendChild(box);
  }
  const el = document.createElement("div");
  el.className = "toast";
  el.textContent = msg;
  box.appendChild(el);
  setTimeout(() => {
    el.style.opacity = "0";
    setTimeout(() => el.remove(), 220);
  }, 3200);
}

function formatStatusLabel(status) {
  if (!status) return "Submitted";
  return String(status)
    .toLowerCase()
    .split("_")
    .map(w => w.charAt(0).toUpperCase() + w.slice(1))
    .join(" ");
}

function formatDateTime(iso) {
  if (!iso) return "—";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return String(iso);
  return d.toLocaleDateString(undefined, {
    year: "numeric",
    month: "short",
    day: "numeric"
  });
}

function statusBadgeClass(status) {
  const s = (status || "").toUpperCase();
  if (s === "CLOSED" || s === "ACCEPTED" || s.includes("RESOLV")) return "badge-resolved";
  if (s === "UNDER_REVIEW" || s === "REFERRED" || s.includes("INVESTIGAT") || s.includes("REVIEW")) return "badge-review";
  return "badge-submitted";
}

function formatUserDisplayName(user) {
  if (!user) return "Guest Visitor";
  const full = [user.firstName, user.lastName].filter(Boolean).join(" ").trim();
  return full || user.username || "UEMSSRS Member";
}

function hydrateSessionUI(userOverride = undefined) {
  const user = userOverride === undefined ? getCurrentUser() : userOverride;
  const displayName = formatUserDisplayName(user);
  const authorities = getCurrentAuthorities();
  const roleLabel = authorities.length
    ? authorities.map(a => a.replace(/^ROLE_/, "").replace(/_/g, " ")).join(", ")
    : "Bahir Dar University";

  document.querySelectorAll("[data-user-name]").forEach(el => {
    el.textContent = displayName;
  });
  document.querySelectorAll("[data-user-role]").forEach(el => {
    el.textContent = user ? `${user.username} • ${roleLabel}` : "Sign in to access portal";
  });
  document.querySelectorAll("[data-auth-only]").forEach(el => {
    el.style.display = user ? "" : "none";
  });
  document.querySelectorAll("[data-guest-only]").forEach(el => {
    el.style.display = user ? "none" : "";
  });
}

function syncActiveNavLink() {
  const currentPath = window.location.pathname.toLowerCase();
  const currentPage = (currentPath.split("/").pop() || "home.html").toLowerCase();
  document.querySelectorAll(".nav-links a[href]").forEach(link => {
    const href = (link.getAttribute("href") || "").split("?")[0].split("#")[0].toLowerCase();
    const targetFile = href.split("/").pop();
    const isMatch = href === currentPath || (targetFile && targetFile === currentPage);
    link.classList.toggle("active", Boolean(isMatch));
    if (isMatch) {
      link.setAttribute("aria-current", "page");
    } else {
      link.removeAttribute("aria-current");
    }
  });
}

function initNavbar() {
  const toggle = document.querySelector(".nav-toggle");
  const nav = document.querySelector(".nav-links");
  const header = document.querySelector(".site-header");
  if (!toggle || !nav) return;

  const setOpen = (open) => {
    nav.classList.toggle("open", open);
    toggle.classList.toggle("is-open", open);
    toggle.setAttribute("aria-expanded", open ? "true" : "false");
  };

  toggle.addEventListener("click", (e) => {
    e.stopPropagation();
    setOpen(!nav.classList.contains("open"));
  });

  nav.querySelectorAll("a, button").forEach(item => {
    item.addEventListener("click", () => setOpen(false));
  });

  document.addEventListener("click", (e) => {
    if (nav.classList.contains("open") && header && !header.contains(e.target)) {
      setOpen(false);
    }
  });

  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape" && nav.classList.contains("open")) {
      setOpen(false);
      toggle.focus();
    }
  });

  window.addEventListener("resize", () => {
    if (window.innerWidth > 980 && nav.classList.contains("open")) {
      setOpen(false);
    }
  });
}

document.addEventListener("DOMContentLoaded", () => {
  hydrateSessionUI();
  syncActiveNavLink();
  initNavbar();

  document.querySelectorAll("[data-logout]").forEach(btn => {
    btn.addEventListener("click", (e) => {
      e.preventDefault();
      logoutUser();
    });
  });

  // Sync live session with Spring Boot backend in the background
  refreshCurrentUser()
    .then(user => {
      hydrateSessionUI(user);
      document.dispatchEvent(new CustomEvent("uemssrs:session", { detail: { user } }));
    })
    .catch(() => {
      // Backend unreachable or offline; keep current UI state without breaking public pages
    });
});
