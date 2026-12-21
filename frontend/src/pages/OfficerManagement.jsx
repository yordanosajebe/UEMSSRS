import { useCallback, useEffect, useState } from "react";
import {
  Users, UserPlus, Search, ShieldCheck, UserCheck, UserX,
  X, RefreshCw, Copy, CheckCircle, KeyRound, Eye, EyeOff,
  Pencil, Trash2, ToggleLeft, ToggleRight, AlertTriangle,
} from "lucide-react";
import AdminSidebar from "../components/AdminSidebar";
import adminService from "../services/adminService";
import { extractApiError } from "../services/api";
import { formatRoleLabel } from "../services/roleUtils";
import { OFFICER_ROLE_OPTIONS } from "../services/demoStore";
import "../styles/officer-management.css";

const OFFICER_ROLES = OFFICER_ROLE_OPTIONS.map((r) => r.value);

function generateTemporaryPassword() {
  const chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789@#$!";
  const vals = new Uint32Array(16);
  window.crypto.getRandomValues(vals);
  return Array.from(vals, (v) => chars[v % chars.length]).join("");
}

function normalizeOfficer(off) {
  const fullName =
    off.name ||
    [off.firstName, off.lastName].filter(Boolean).join(" ").trim() ||
    off.username;
  const enabled = off.enabled !== undefined ? Boolean(off.enabled) : off.status === "Active";
  return {
    ...off,
    name: fullName,
    enabled,
    status: enabled ? "Active" : "Inactive",
    role: off.role || "SAFEGUARDING_OFFICER",
    cases: off.cases ?? 0,
  };
}

/* ── Confirm Delete Modal ─────────────────────────────── */
function ConfirmDeleteModal({ officer, onConfirm, onCancel, deleting }) {
  return (
    <div style={overlay}>
      <div style={modalBox}>
        <div style={{ display: "flex", alignItems: "center", gap: 12, marginBottom: 16 }}>
          <div style={{ background: "#fef2f2", borderRadius: 8, padding: 10 }}>
            <Trash2 size={22} color="#dc2626" />
          </div>
          <div>
            <h3 style={{ margin: 0, fontSize: 16, color: "#111827" }}>Delete Officer Account</h3>
            <p style={{ margin: 0, fontSize: 13, color: "#6b7280" }}>This action cannot be undone.</p>
          </div>
        </div>
        <p style={{ fontSize: 14, color: "#374151", marginBottom: 20 }}>
          Are you sure you want to permanently delete <strong>{officer.name}</strong>'s account?
          All associated role assignments will be removed.
        </p>
        <div style={{ display: "flex", gap: 10, justifyContent: "flex-end" }}>
          <button onClick={onCancel} style={btnSecondary} disabled={deleting}>Cancel</button>
          <button onClick={onConfirm} style={btnDanger} disabled={deleting}>
            {deleting ? "Deleting…" : "Delete Account"}
          </button>
        </div>
      </div>
    </div>
  );
}

/* ── Edit Officer Modal ───────────────────────────────── */
function EditOfficerModal({ officer, onSave, onCancel, saving }) {
  const [form, setForm] = useState({
    firstName: officer.firstName || officer.name?.split(" ")[0] || "",
    lastName:  officer.lastName  || officer.name?.split(" ").slice(1).join(" ") || "",
    email:     officer.email || "",
    role:      officer.role || "SAFEGUARDING_OFFICER",
  });

  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm((p) => ({ ...p, [name]: value }));
  };

  return (
    <div style={overlay}>
      <div style={{ ...modalBox, maxWidth: 520 }}>
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", marginBottom: 20 }}>
          <div>
            <h3 style={{ margin: 0, fontSize: 16, color: "#111827" }}>Edit Officer Account</h3>
            <p style={{ margin: 0, fontSize: 13, color: "#6b7280" }}>{officer.username}</p>
          </div>
          <button onClick={onCancel} style={{ background: "none", border: "none", cursor: "pointer" }} aria-label="Close">
            <X size={20} color="#6b7280" />
          </button>
        </div>

        <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 14 }}>
          <label style={labelStyle}>
            First Name
            <input style={inputStyle} name="firstName" value={form.firstName} onChange={handleChange} maxLength={100} required />
          </label>
          <label style={labelStyle}>
            Last Name
            <input style={inputStyle} name="lastName" value={form.lastName} onChange={handleChange} maxLength={100} required />
          </label>
          <label style={{ ...labelStyle, gridColumn: "span 2" }}>
            Email Address
            <input style={inputStyle} name="email" type="email" value={form.email} onChange={handleChange} maxLength={150} required />
          </label>
          <label style={{ ...labelStyle, gridColumn: "span 2" }}>
            Officer Role
            <select style={inputStyle} name="role" value={form.role} onChange={handleChange}>
              {OFFICER_ROLE_OPTIONS.map((o) => (
                <option key={o.value} value={o.value}>{o.label}</option>
              ))}
            </select>
          </label>
        </div>

        <div style={{ display: "flex", gap: 10, justifyContent: "flex-end", marginTop: 20 }}>
          <button onClick={onCancel} style={btnSecondary} disabled={saving}>Cancel</button>
          <button onClick={() => onSave(form)} style={btnPrimary} disabled={saving}>
            {saving ? "Saving..." : "Save Changes"}
          </button>
        </div>
      </div>
    </div>
  );
}

/* ── Main Component ───────────────────────────────────── */
export default function OfficerManagement() {
  const [officers,     setOfficers]     = useState([]);
  const [loading,      setLoading]      = useState(true);
  const [error,        setError]        = useState("");
  const [message,      setMessage]      = useState({ type: "", text: "" });
  const [search,       setSearch]       = useState("");
  const [roleFilter,   setRoleFilter]   = useState("All");

  /* create form */
  const [showForm,     setShowForm]     = useState(false);
  const [credentials,  setCredentials]  = useState(null);
  const [showPassword, setShowPassword] = useState(false);
  const [copied,       setCopied]       = useState(false);
  const [formData,     setFormData]     = useState({
    username: "", firstName: "", lastName: "", email: "", role: "SAFEGUARDING_OFFICER",
  });

  /* edit modal */
  const [editTarget,   setEditTarget]   = useState(null);
  const [editSaving,   setEditSaving]   = useState(false);

  /* delete modal */
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting,     setDeleting]     = useState(false);

  /* ── Load ──────────────────────────────────────────── */
  const loadOfficers = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const data = await adminService.getOfficers();
      const list = Array.isArray(data?.content) ? data.content : Array.isArray(data) ? data : [];
      setOfficers(list.map(normalizeOfficer));
    } catch {
      setError("Failed to load officers. Please check your connection.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { loadOfficers(); }, [loadOfficers]);

  /* ── Helpers ───────────────────────────────────────── */
  const notify = (text, type = "success") => setMessage({ type, text });
  const clearMsg = () => setMessage({ type: "", text: "" });

  const activeCount   = officers.filter((o) => o.enabled).length;
  const inactiveCount = officers.length - activeCount;

  const filteredOfficers = officers.filter((o) => {
    const q = search.toLowerCase();
    return (
      (o.name.toLowerCase().includes(q) ||
       o.email.toLowerCase().includes(q) ||
       (o.username || "").toLowerCase().includes(q)) &&
      (roleFilter === "All" || o.role === roleFilter)
    );
  });

  /* ── Create ────────────────────────────────────────── */
  const handleCreate = async (e) => {
    e.preventDefault();
    clearMsg();
    setCredentials(null);
    const { username, firstName, lastName, email, role } = formData;
    if (username.trim().length < 3)                       { notify("Username must be at least 3 characters.", "error"); return; }
    if (!firstName.trim() || !lastName.trim())            { notify("First and last name are required.", "error"); return; }
    if (!/^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/.test(email.trim())) {
      notify("Please enter a valid email address.", "error"); return;
    }
    if (!OFFICER_ROLES.includes(role))                    { notify("Please select a valid officer role.", "error"); return; }

    const temporaryPassword = generateTemporaryPassword();
    try {
      const created = await adminService.createOfficer({
        username: username.trim(), firstName: firstName.trim(), lastName: lastName.trim(),
        email: email.trim().toLowerCase(), password: temporaryPassword, role,
      });
      setOfficers((prev) => [...prev, normalizeOfficer({ ...created, role })]);
      setCredentials({ name: normalizeOfficer(created).name, email: created.email, password: created?.temporaryPassword || temporaryPassword });
      setFormData({ username: "", firstName: "", lastName: "", email: "", role: "SAFEGUARDING_OFFICER" });
      setShowForm(false);
      notify("Officer account created successfully.");
    } catch (err) {
      notify(extractApiError(err, "Failed to create officer account.").message, "error");
    }
  };

  /* ── Activate / Deactivate ─────────────────────────── */
  const toggleStatus = async (officerId) => {
    const officer = officers.find((o) => o.id === officerId);
    if (!officer) return;
    const nextEnabled = !officer.enabled;
    const action = nextEnabled ? "activate" : "deactivate";
    try {
      await adminService.toggleOfficerStatus(officerId, nextEnabled);
      setOfficers((prev) => prev.map((o) =>
        o.id === officerId ? normalizeOfficer({ ...o, enabled: nextEnabled }) : o
      ));
      notify(`Officer ${action}d successfully.`);
    } catch (err) {
      notify(extractApiError(err, `Failed to ${action} officer.`).message, "error");
    }
  };

  /* ── Update ────────────────────────────────────────── */
  const handleEditSave = async (form) => {
    if (!editTarget) return;
    setEditSaving(true);
    try {
      const updated = await adminService.updateOfficer(editTarget.id, {
        firstName: form.firstName.trim(),
        lastName:  form.lastName.trim(),
        email:     form.email.trim().toLowerCase(),
        role:      form.role,
      });
      setOfficers((prev) => prev.map((o) =>
        o.id === editTarget.id ? normalizeOfficer({ ...o, ...updated }) : o
      ));
      setEditTarget(null);
      notify("Officer account updated successfully.");
    } catch (err) {
      notify(extractApiError(err, "Failed to update officer.").message, "error");
    } finally {
      setEditSaving(false);
    }
  };

  /* ── Delete ────────────────────────────────────────── */
  const handleDeleteConfirm = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await adminService.deleteOfficer(deleteTarget.id);
      setOfficers((prev) => prev.filter((o) => o.id !== deleteTarget.id));
      setDeleteTarget(null);
      notify("Officer account deleted successfully.");
    } catch (err) {
      setDeleteTarget(null);
      notify(extractApiError(err, "Failed to delete officer.").message, "error");
    } finally {
      setDeleting(false);
    }
  };

  /* ── Copy credentials ──────────────────────────────── */
  const copyCredentials = async () => {
    if (!credentials) return;
    const text = ["UEMSSRS Officer Login", `Name: ${credentials.name}`, `Email: ${credentials.email}`, `Temporary Password: ${credentials.password}`, "Please change your password after first login."].join("\n");
    try {
      await navigator.clipboard.writeText(text);
      setCopied(true);
      notify("Officer credentials copied successfully.");
    } catch {
      notify("Unable to copy credentials. Please copy manually.", "error");
    }
  };

  /* ── Render ────────────────────────────────────────── */
  return (
    <div className="admin-layout">
      <AdminSidebar />

      <main className="admin-main officer-management-page">
        {/* Header */}
        <header className="officer-page-header">
          <div>
            <span className="officer-eyebrow">UEMSSRS ADMINISTRATION</span>
            <h1>Officer Management</h1>
            <p>Manage Safeguarding, Investigation, and Ethics Officer accounts.</p>
          </div>
          <button type="button" className="officer-add-button" onClick={() => { clearMsg(); setShowForm(true); }}>
            <UserPlus size={18} /> Add New Officer
          </button>
        </header>

        {/* Notice */}
        <section className="officer-notice">
          <ShieldCheck size={22} />
          <div>
            <strong>Officer account administration</strong>
            <p>Only authorized administrators should create or manage officer accounts.</p>
          </div>
        </section>

        {/* Error */}
        {error && (
          <div style={{ padding: "12px 16px", background: "#fef2f2", border: "1px solid #fca5a5", borderRadius: 8, color: "#dc2626", marginBottom: 16, display: "flex", gap: 8, alignItems: "center" }}>
            <AlertTriangle size={16} /> {error}
          </div>
        )}

        {/* Stats */}
        <section className="officer-stat-grid">
          <article className="officer-stat-card">
            <div className="officer-stat-icon blue"><Users size={23} /></div>
            <div><span>Total Officers</span><strong>{officers.length}</strong></div>
          </article>
          <article className="officer-stat-card">
            <div className="officer-stat-icon green"><UserCheck size={23} /></div>
            <div><span>Active Officers</span><strong>{activeCount}</strong></div>
          </article>
          <article className="officer-stat-card">
            <div className="officer-stat-icon orange"><UserX size={23} /></div>
            <div><span>Inactive Officers</span><strong>{inactiveCount}</strong></div>
          </article>
        </section>

        {/* Message */}
        {message.text && (
          <div
            className="officer-message"
            role={message.type === "error" ? "alert" : "status"}
            style={message.type === "error" ? { background: "#fef2f2", borderColor: "#fca5a5", color: "#dc2626" } : {}}
          >
            {message.text}
          </div>
        )}

        {/* Credentials panel */}
        {credentials && (
          <section className="officer-credentials-panel">
            <div className="officer-credentials-heading">
              <div className="officer-credentials-icon"><KeyRound size={24} /></div>
              <div>
                <h2>Officer Account Created</h2>
                <p>Share these credentials through a secure channel.</p>
              </div>
              <button type="button" className="officer-close-button" onClick={() => setCredentials(null)} aria-label="Close"><X size={20} /></button>
            </div>
            <div className="officer-credential-field"><span>Officer Name</span><strong>{credentials.name}</strong></div>
            <div className="officer-credential-field"><span>Email Address</span><strong>{credentials.email}</strong></div>
            <div className="officer-credential-field">
              <span>Temporary Password</span>
              <div className="officer-password-display">
                <strong>{showPassword ? credentials.password : "••••••••••••••••"}</strong>
                <button type="button" onClick={() => setShowPassword((p) => !p)} aria-label="Toggle">
                  {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                </button>
              </div>
            </div>
            <div className="officer-password-warning">
              <ShieldCheck size={19} />
              <p>This temporary password is for initial access only. The officer must change it after first login.</p>
            </div>
            <button type="button" className="officer-copy-button" onClick={copyCredentials}>
              {copied ? <><CheckCircle size={17} /> Credentials Copied</> : <><Copy size={17} /> Copy Credentials</>}
            </button>
          </section>
        )}

        {/* Create form */}
        {showForm && (
          <section className="officer-form-panel">
            <div className="officer-form-heading">
              <div><h2>Create Officer Account</h2><p>Enter the officer's account information.</p></div>
              <button type="button" className="officer-close-button" onClick={() => setShowForm(false)} aria-label="Close"><X size={21} /></button>
            </div>
            <form onSubmit={handleCreate}>
              <div className="officer-form-grid">
                <label>Username<input type="text" name="username" value={formData.username} onChange={(e) => setFormData((p) => ({ ...p, username: e.target.value }))} placeholder="e.g. abebe.officer" minLength={3} maxLength={50} required /></label>
                <label>First Name<input type="text" name="firstName" value={formData.firstName} onChange={(e) => setFormData((p) => ({ ...p, firstName: e.target.value }))} placeholder="First name" maxLength={100} required /></label>
                <label>Last Name<input type="text" name="lastName" value={formData.lastName} onChange={(e) => setFormData((p) => ({ ...p, lastName: e.target.value }))} placeholder="Last name" maxLength={100} required /></label>
                <label>Email Address<input type="email" name="email" value={formData.email} onChange={(e) => setFormData((p) => ({ ...p, email: e.target.value }))} placeholder="officer@bdu.edu.et" maxLength={150} required /></label>
                <label>
                  Officer Role
                  <select name="role" value={formData.role} onChange={(e) => setFormData((p) => ({ ...p, role: e.target.value }))}>
                    {OFFICER_ROLE_OPTIONS.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
                  </select>
                </label>
              </div>
              <p className="officer-form-note">A 16-character temporary password will be generated automatically.</p>
              <div className="officer-form-actions">
                <button type="button" className="officer-cancel-button" onClick={() => setShowForm(false)}>Cancel</button>
                <button type="submit" className="officer-save-button"><UserPlus size={17} /> Create Officer Account</button>
              </div>
            </form>
          </section>
        )}

        {/* Table */}
        <section className="officer-table-panel">
          <div className="officer-table-heading">
            <div><h2>Registered Officers</h2><p>View, edit, delete, and manage officer accounts.</p></div>
            <button type="button" className="officer-reset-button" onClick={() => { setSearch(""); setRoleFilter("All"); clearMsg(); loadOfficers(); }}>
              <RefreshCw size={15} /> Refresh
            </button>
          </div>

          <div className="officer-filter-row">
            <div className="officer-search">
              <Search size={18} />
              <input type="text" placeholder="Search by name, username, or email..." value={search} onChange={(e) => setSearch(e.target.value)} />
            </div>
            <select value={roleFilter} onChange={(e) => setRoleFilter(e.target.value)}>
              <option value="All">All Officer Roles</option>
              {OFFICER_ROLE_OPTIONS.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
            </select>
          </div>

          {loading ? (
            <div style={{ padding: 24, textAlign: "center", color: "#64748b" }}>
              <RefreshCw size={22} style={{ margin: "0 auto 8px", display: "block" }} />
              <p>Loading officers...</p>
            </div>
          ) : (
            <div className="officer-table-wrapper">
              <table className="officer-table">
                <thead>
                  <tr>
                    <th>Officer</th>
                    <th>Role</th>
                    <th>Assigned Cases</th>
                    <th>Account Status</th>
                    <th style={{ minWidth: 240 }}>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredOfficers.map((officer) => (
                    <tr key={officer.id}>
                      <td>
                        <strong>{officer.name}</strong>
                        <small>{officer.email}</small>
                      </td>
                      <td>{formatRoleLabel(officer.role)}</td>
                      <td>{officer.cases}</td>
                      <td>
                        <span className={`officer-status ${officer.status.toLowerCase()}`}>
                          {officer.status}
                        </span>
                      </td>
                      <td>
                        <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                          {/* Activate / Deactivate */}
                          <button
                            type="button"
                            onClick={() => toggleStatus(officer.id)}
                            title={officer.enabled ? "Deactivate account" : "Activate account"}
                            style={{
                              ...actionBtn,
                              background: officer.enabled ? "#fef3c7" : "#dcfce7",
                              color:      officer.enabled ? "#b45309"  : "#166534",
                              border:     `1px solid ${officer.enabled ? "#fde68a" : "#bbf7d0"}`,
                            }}
                          >
                            {officer.enabled
                              ? <><ToggleRight size={14} /> Deactivate</>
                              : <><ToggleLeft  size={14} /> Activate</>}
                          </button>

                          {/* Edit */}
                          <button
                            type="button"
                            onClick={() => { clearMsg(); setEditTarget(officer); }}
                            title="Edit officer details"
                            style={{ ...actionBtn, background: "#eff6ff", color: "#1d4ed8", border: "1px solid #bfdbfe" }}
                          >
                            <Pencil size={14} /> Edit
                          </button>

                          {/* Delete */}
                          <button
                            type="button"
                            onClick={() => { clearMsg(); setDeleteTarget(officer); }}
                            title="Delete officer account"
                            style={{ ...actionBtn, background: "#fef2f2", color: "#dc2626", border: "1px solid #fecaca" }}
                          >
                            <Trash2 size={14} /> Delete
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                  {filteredOfficers.length === 0 && (
                    <tr><td colSpan="5" className="officer-empty">No matching officers found.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          )}
        </section>
      </main>

      {/* Edit Modal */}
      {editTarget && (
        <EditOfficerModal
          officer={editTarget}
          saving={editSaving}
          onSave={handleEditSave}
          onCancel={() => setEditTarget(null)}
        />
      )}

      {/* Delete Confirm Modal */}
      {deleteTarget && (
        <ConfirmDeleteModal
          officer={deleteTarget}
          deleting={deleting}
          onConfirm={handleDeleteConfirm}
          onCancel={() => setDeleteTarget(null)}
        />
      )}
    </div>
  );
}

/* ── Shared styles ──────────────────────────────────── */
const overlay = {
  position: "fixed", inset: 0, background: "rgba(0,0,0,0.45)",
  display: "flex", alignItems: "center", justifyContent: "center",
  zIndex: 1000, padding: 16,
};
const modalBox = {
  background: "#fff", borderRadius: 12, padding: 28, width: "100%",
  maxWidth: 440, boxShadow: "0 20px 60px rgba(0,0,0,0.2)",
};
const actionBtn = {
  display: "inline-flex", alignItems: "center", gap: 5,
  padding: "5px 10px", borderRadius: 6, fontSize: 12,
  fontWeight: 500, cursor: "pointer", whiteSpace: "nowrap",
};
const btnPrimary = {
  padding: "9px 20px", borderRadius: 8, border: "none",
  background: "#1e3a5f", color: "#fff", fontWeight: 600,
  fontSize: 14, cursor: "pointer",
};
const btnSecondary = {
  padding: "9px 20px", borderRadius: 8,
  border: "1px solid #d1d5db", background: "#fff",
  color: "#374151", fontWeight: 500, fontSize: 14, cursor: "pointer",
};
const btnDanger = {
  padding: "9px 20px", borderRadius: 8, border: "none",
  background: "#dc2626", color: "#fff", fontWeight: 600,
  fontSize: 14, cursor: "pointer",
};
const labelStyle = {
  display: "flex", flexDirection: "column", gap: 5,
  fontSize: 13, fontWeight: 500, color: "#374151",
};
const inputStyle = {
  padding: "9px 12px", borderRadius: 8, border: "1px solid #d1d5db",
  fontSize: 14, outline: "none", width: "100%", boxSizing: "border-box",
};
