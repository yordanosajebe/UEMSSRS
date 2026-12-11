let loadedReports = [];

document.addEventListener("DOMContentLoaded", () => {
  const allTbody = document.getElementById("allReportsTableBody");
  const accessBanner = document.getElementById("officerAccessBanner");

  if (allTbody) {
    initReportsPage(allTbody, accessBanner);
  }

  const createForm = document.getElementById("createReportForm");
  if (createForm) {
    initCreateReportPage(createForm);
  }

  const modal = document.getElementById("caseManageModal");
  if (modal) {
    modal.addEventListener("click", (e) => {
      if (e.target === modal) closeCaseModal();
    });
    document.addEventListener("keydown", (e) => {
      if (e.key === "Escape" && modal.classList.contains("open")) {
        closeCaseModal();
      }
    });
  }

  const passwordForm = document.getElementById("passwordChangeForm");
  if (passwordForm || document.getElementById("profUsername")) {
    initProfilePage(passwordForm);
  }
});

async function initReportsPage(allTbody, accessBanner) {
  const searchInput = document.getElementById("reportSearchInput");
  const statusFilter = document.getElementById("reportStatusFilter");

  const applyFilter = () => {
    const q = (searchInput?.value || "").toLowerCase().trim();
    const st = statusFilter?.value || "ALL";
    const list = loadedReports.filter(r => {
      const matchQ = !q ||
        String(r.id || "").toLowerCase().includes(q) ||
        String(r.title || "").toLowerCase().includes(q) ||
        String(r.categoryName || "").toLowerCase().includes(q);
      const matchS = st === "ALL" || r.status === st;
      return matchQ && matchS;
    });
    renderReportRows(allTbody, list);
  };

  searchInput?.addEventListener("input", applyFilter);
  statusFilter?.addEventListener("change", applyFilter);

  try {
    const user = await refreshCurrentUser();
    hydrateSessionUI(user);

    if (!user) {
      if (accessBanner) {
        accessBanner.innerHTML = `<strong>Sign In Required:</strong> Please <a href="login.html" style="text-decoration:underline;font-weight:700;">sign in</a> to view your submitted reports and notifications from the UEMSSRS server.`;
      }
      allTbody.innerHTML = `<tr><td colspan="6" style="text-align:center;color:var(--text-muted);padding:24px;">Sign in to load your UEMSSRS case records.</td></tr>`;
      renderNotifications([]);
      return;
    }

    if (accessBanner) {
      accessBanner.innerHTML = `<strong>Connected to UEMSSRS Backend:</strong> Showing live case records and notifications for <em>${escapeHtml(formatUserDisplayName(user))}</em> (<code>${escapeHtml(user.username)}</code>).`;
    }

    const [reportsPage, notificationsPage, unreadRes] = await Promise.all([
      apiFetch("/api/reports?page=0&size=25"),
      apiFetch("/api/notifications?page=0&size=15"),
      apiFetch("/api/notifications/unread-count")
    ]);

    loadedReports = Array.isArray(reportsPage?.content) ? reportsPage.content : [];
    applyFilter();
    renderNotifications(Array.isArray(notificationsPage?.content) ? notificationsPage.content : []);

    const unreadBadge = document.getElementById("unreadBadge");
    if (unreadBadge && unreadRes && typeof unreadRes.unreadCount === "number") {
      unreadBadge.textContent = `${unreadRes.unreadCount} Unread`;
    }
  } catch (err) {
    if (accessBanner) {
      accessBanner.innerHTML = `<strong>Backend Connection Notice:</strong> Unable to reach UEMSSRS API at <code>${escapeHtml(BDU_API_BASE || window.location.origin)}</code>. Ensure Spring Boot is running on port 8080.`;
    }
    allTbody.innerHTML = `<tr><td colspan="6" style="text-align:center;color:var(--text-muted);padding:24px;">${escapeHtml(err.message || "Failed to load reports.")}</td></tr>`;
  }
}

function renderReportRows(tbody, items) {
  if (!items.length) {
    tbody.innerHTML = `<tr><td colspan="6" style="text-align:center;color:var(--text-muted);padding:24px;">No report records match your filter.</td></tr>`;
    return;
  }
  tbody.innerHTML = items.map(r => `
    <tr>
      <td>
        <strong style="font-size:0.82rem;">${escapeHtml(String(r.id).slice(0, 8))}…</strong>
      </td>
      <td>
        <div style="font-weight:700;color:var(--bdu-navy);">${escapeHtml(r.title)}</div>
        <div style="font-size:0.8rem;color:var(--text-muted);">${escapeHtml(r.categoryName || "General")}</div>
      </td>
      <td>${r.anonymous ? "Anonymous" : "Confidential Identified"}</td>
      <td><span class="badge ${statusBadgeClass(r.status)}">${escapeHtml(formatStatusLabel(r.status))}</span></td>
      <td>${escapeHtml(formatDateTime(r.submittedAt))}</td>
      <td>
        <button type="button" class="btn btn-outline btn-sm" onclick="openCaseModal('${escapeHtml(r.id)}')">
          View Record
        </button>
      </td>
    </tr>
  `).join("");
}

async function openCaseModal(reportId) {
  const modal = document.getElementById("caseManageModal");
  if (!modal) return;

  try {
    const r = await apiFetch(`/api/reports/${encodeURIComponent(reportId)}`);
    document.getElementById("modalHeaderTitle").textContent = r.title || "Report Record";
    document.getElementById("modalCategoryInfo").textContent = r.categoryName || "Uncategorized";
    document.getElementById("modalReporterInfo").textContent = `${r.anonymous ? "Anonymous" : "Confidential Identified"} • ${formatStatusLabel(r.status)}`;
    document.getElementById("modalSubmittedAt").textContent = r.submittedAt ? new Date(r.submittedAt).toLocaleString() : "—";
    document.getElementById("modalCaseSummary").textContent = r.description || "";
    modal.classList.add("open");
  } catch (err) {
    showToast(err.message || "Unable to load report details.");
  }
}

function closeCaseModal() {
  document.getElementById("caseManageModal")?.classList.remove("open");
}

function renderNotifications(items) {
  const container = document.getElementById("notificationsList");
  if (!container) return;
  if (!items.length) {
    container.innerHTML = `<div class="audit-item"><span>No active notifications.</span></div>`;
    return;
  }
  container.innerHTML = items.map(n => `
    <div class="audit-item">
      <div>
        <strong style="color:var(--bdu-navy);">${escapeHtml(n.title)}</strong>
        ${n.read ? "" : `<span class="badge badge-submitted" style="margin-left:6px;">New</span>`}
        <div style="margin-top:4px;">${escapeHtml(n.message)}</div>
        <div style="font-size:0.78rem;color:var(--text-muted);margin-top:4px;">${escapeHtml(formatDateTime(n.createdAt))}</div>
      </div>
      <div style="display:flex;gap:6px;flex-shrink:0;">
        ${n.read ? "" : `<button type="button" class="btn btn-outline btn-sm" onclick="markNotificationRead('${escapeHtml(n.id)}')">Mark Read</button>`}
        <button type="button" class="btn btn-outline btn-sm" onclick="archiveNotificationItem('${escapeHtml(n.id)}')">Archive</button>
      </div>
    </div>
  `).join("");
}

async function markNotificationRead(id) {
  try {
    await apiFetch(`/api/notifications/${encodeURIComponent(id)}/read`, { method: "POST" });
    showToast("Notification marked as read.");
    const [notificationsPage, unreadRes] = await Promise.all([
      apiFetch("/api/notifications?page=0&size=15"),
      apiFetch("/api/notifications/unread-count")
    ]);
    renderNotifications(notificationsPage?.content || []);
    const unreadBadge = document.getElementById("unreadBadge");
    if (unreadBadge && unreadRes) unreadBadge.textContent = `${unreadRes.unreadCount} Unread`;
  } catch (err) {
    showToast(err.message || "Failed to update notification.");
  }
}

async function archiveNotificationItem(id) {
  try {
    await apiFetch(`/api/notifications/${encodeURIComponent(id)}/archive`, { method: "POST" });
    showToast("Notification archived.");
    const [notificationsPage, unreadRes] = await Promise.all([
      apiFetch("/api/notifications?page=0&size=15"),
      apiFetch("/api/notifications/unread-count")
    ]);
    renderNotifications(notificationsPage?.content || []);
    const unreadBadge = document.getElementById("unreadBadge");
    if (unreadBadge && unreadRes) unreadBadge.textContent = `${unreadRes.unreadCount} Unread`;
  } catch (err) {
    showToast(err.message || "Failed to archive notification.");
  }
}

async function initCreateReportPage(createForm) {
  const modeSelect = document.getElementById("reportingMode");
  const anonNotice = document.getElementById("anonymousNotice");
  const categorySelect = document.getElementById("reportCategory");
  const authBanner = document.getElementById("createReportAuthBanner");
  const errorBox = document.getElementById("reportFormError");
  const submitBtn = document.getElementById("submitReportBtn");

  const syncMode = () => {
    const isAnon = modeSelect?.value === "Anonymous";
    if (anonNotice) anonNotice.style.display = isAnon ? "block" : "none";
  };
  modeSelect?.addEventListener("change", syncMode);
  syncMode();

  try {
    const user = await refreshCurrentUser();
    hydrateSessionUI(user);
    if (!user) {
      if (authBanner) authBanner.style.display = "block";
      if (categorySelect) {
        categorySelect.innerHTML = `<option value="">Sign in required to load categories</option>`;
      }
      return;
    }

    const categories = await apiFetch("/api/categories");
    if (categorySelect && Array.isArray(categories) && categories.length) {
      categorySelect.innerHTML = categories
        .map(c => `<option value="${escapeHtml(c.id)}">${escapeHtml(c.name)}</option>`)
        .join("");
    }
  } catch (err) {
    if (errorBox) {
      errorBox.textContent = err.message || "Could not load categories from backend.";
      errorBox.style.display = "block";
    }
  }

  createForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (errorBox) {
      errorBox.style.display = "none";
      errorBox.textContent = "";
    }

    const title = document.getElementById("reportTitle")?.value.trim() || "";
    const categoryId = categorySelect?.value || "";
    const campus = document.getElementById("reportCampus")?.value || "";
    const severity = document.getElementById("reportSeverity")?.value || "";
    const rawDescription = document.getElementById("reportDescription")?.value.trim() || "";
    const anonymous = modeSelect?.value === "Anonymous";

    if (!title || !rawDescription || !categoryId) {
      if (errorBox) {
        errorBox.textContent = "Please sign in and complete title, category, and description.";
        errorBox.style.display = "block";
      }
      return;
    }

    const metaPrefix = `[Campus: ${campus} | Urgency: ${severity}]\n\n`;
    const description = `${metaPrefix}${rawDescription}`.slice(0, 5000);

    if (submitBtn) submitBtn.disabled = true;
    try {
      const created = await apiFetch("/api/reports", {
        method: "POST",
        body: { title, description, anonymous, categoryId }
      });
      showToast(`Report submitted! ID: ${String(created.id).slice(0, 8)}…`);
      setTimeout(() => {
        window.location.href = window.location.port === "8080" ? "/reports" : "reports.html";
      }, 650);
    } catch (err) {
      if (errorBox) {
        errorBox.textContent = err.status === 401
          ? "Please sign in before submitting a report."
          : (err.message || "Failed to submit report.");
        errorBox.style.display = "block";
      }
    } finally {
      if (submitBtn) submitBtn.disabled = false;
    }
  });
}

async function initProfilePage(passwordForm) {
  const authBanner = document.getElementById("profileAuthBanner");
  const errorBanner = document.getElementById("passwordErrorBanner");

  try {
    const user = await refreshCurrentUser();
    hydrateSessionUI(user);

    if (!user) {
      if (authBanner) authBanner.style.display = "block";
      return;
    }

    document.getElementById("profUsername").value = user.username || "";
    document.getElementById("profEmail").value = user.email || "";
    document.getElementById("profFirstName").value = user.firstName || "";
    document.getElementById("profLastName").value = user.lastName || "";
    document.getElementById("profCreatedAt").value = formatDateTime(user.createdAt);
  } catch {
    if (authBanner) authBanner.style.display = "block";
  }

  if (passwordForm) {
    passwordForm.addEventListener("submit", async (e) => {
      e.preventDefault();
      if (errorBanner) {
        errorBanner.style.display = "none";
        errorBanner.textContent = "";
      }

      const currentPassword = document.getElementById("currentPasswordInput")?.value || "";
      const newPassword = document.getElementById("newPasswordInput")?.value || "";
      const confirmNewPassword = document.getElementById("confirmNewPasswordInput")?.value || "";
      const btn = document.getElementById("savePasswordBtn");

      if (newPassword.length < 12) {
        if (errorBanner) {
          errorBanner.textContent = "New password must be at least 12 characters.";
          errorBanner.style.display = "block";
        }
        return;
      }
      if (newPassword !== confirmNewPassword) {
        if (errorBanner) {
          errorBanner.textContent = "New password and confirmation do not match.";
          errorBanner.style.display = "block";
        }
        return;
      }

      if (btn) btn.disabled = true;
      try {
        const res = await apiFetch("/api/users/me/password", {
          method: "POST",
          body: { currentPassword, newPassword, confirmNewPassword }
        });
        passwordForm.reset();
        showToast(res?.message || "Password updated successfully.");
      } catch (err) {
        if (errorBanner) {
          errorBanner.textContent = err.message || "Failed to update password.";
          errorBanner.style.display = "block";
        }
      } finally {
        if (btn) btn.disabled = false;
      }
    });
  }
}
