import { useCallback, useEffect, useState } from "react";
import {
  Users, UserPlus, Search, ShieldCheck, UserCheck, UserX,
  RefreshCw, X, Pencil, Trash2, ToggleLeft, ToggleRight, AlertTriangle,
} from "lucide-react";
import AdminSidebar from "../components/AdminSidebar";
import { useAuth } from "../context/AuthContext";
import adminService from "../services/adminService";
import { extractApiError } from "../services/api";
import "../styles/user-management.css";

/* ─── normalise ────────────────────────────────────────── */
function normalizeUser(u) {
  const fullName =
    u.name ||
    [u.firstName, u.lastName].filter(Boolean).join(" ").trim() ||
    u.username;
  const enabled = u.enabled !== undefined ? Boolean(u.enabled) : u.status === "Active";
  return { ...u, name: fullName, enabled, status: enabled ? "Active" : "Inactive", role: u.role || "REPORTER" };
}

/* ─── Confirm Delete Modal ─────────────────────────────── */
function ConfirmDeleteModal({ user, onConfirm, onCancel, deleting }) {
  return (
    <div style={overlay}>
      <div style={modalBox}>
        <div style={{ display: "flex", alignItems: "center", gap: 12, marginBottom: 16 }}>
          <div style={{ background: "#fef2f2", borderRadius: 8, padding: 10 }}>
            <Trash2 size={22} color="#dc2626" />
          </div>
          <div>
            <h3 style={{ margin: 0, fontSize: 16, color: "#111827" }}>Delete User Account</h3>
            <p style={{ margin: 0, fontSize: 13, color: "#6b7280" }}>This action cannot be undone.</p>
          </div>
        </div>
        <p style={{ fontSize: 14, color: "#374151", marginBottom: 20 }}>
          Are you sure you want to permanently delete <strong>{user.name}</strong>'s account
          (<span style={{ color: "#6b7280" }}>{user.email}</span>)?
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

/* ─── Edit User Modal ──────────────────────────────────── */
function EditUserModal({ user, onSave, onCancel, saving }) {
  const [form, setForm] = useState({
    firstName: user.firstName || user.name?.split(" ")[0] || "",
    lastName:  user.lastName  || user.name?.split(" ").slice(1).join(" ") || "",
    email:     user.email || "",
  });
  const [err, setErr] = useState("");

  const handleChange = (e) => {
    setErr("");
    setForm((p) => ({ ...p, [e.target.name]: e.target.value }));
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    if (!form.firstName.trim() || !form.lastName.trim()) {
      setErr("First and last name are required."); return;
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) {
      setErr("Please enter a valid email address."); return;
    }
    onSave(form);
  };

  return (
    <div style={overlay}>
      <div style={{ ...modalBox, maxWidth: 500 }}>
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", marginBottom: 20 }}>
          <div>
            <h3 style={{ margin: 0, fontSize: 16, color: "#111827" }}>Edit User Account</h3>
            <p style={{ margin: 0, fontSize: 13, color: "#6b7280" }}>{user.username}</p>
          </div>
          <button onClick={onCancel} style={{ background: "none", border: "none", cursor: "pointer" }} aria-label="Close">
            <X size={20} color="#6b7280" />
          </button>
        </div>

        {err && (
          <div style={{ padding: "10px 14px", background: "#fef2f2", border: "1px solid #fca5a5", borderRadius: 7, color: "#dc2626", fontSize: 13, marginBottom: 14 }}>
            {err}
          </div>
        )}

        <form onSubmit={handleSubmit}>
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
          </div>

          <div style={{ display: "flex", gap: 10, justifyContent: "flex-end", marginTop: 20 }}>
            <button type="button" onClick={onCancel} style={btnSecondary} disabled={saving}>Cancel</button>
            <button type="submit" style={btnPrimary} disabled={saving}>
              {saving ? "Saving…" : "Save Changes"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

/* ─── Main Component ───────────────────────────────────── */
export default function UserManagement() {
  const { user: currentUser } = useAuth();
  const [users,        setUsers]        = useState([]);
  const [loading,      setLoading]      = useState(true);
  const [error,        setError]        = useState("");
  const [message,      setMessage]      = useState({ type: "", text: "" });
  const [search,       setSearch]       = useState("");
  const [statusFilter, setStatusFilter] = useState("All");

  /* create form */
  const [showForm, setShowForm] = useState(false);
  const [formData, setFormData] = useState({
    username: "", firstName: "", lastName: "", email: "", password: "",
  });

  /* edit modal */
  const [editTarget, setEditTarget] = useState(null);
  const [editSaving, setEditSaving] = useState(false);

  /* delete modal */
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting,     setDeleting]     = useState(false);

  /* ── Load ──────────────────────────────────────────── */
  const loadUsers = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const data = await adminService.getUsers();
      const list = Array.isArray(data?.content) ? data.content : Array.isArray(data) ? data : [];
      setUsers(list.map(normalizeUser));
    } catch {
      setError("Failed to load users. Please check your connection.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { loadUsers(); }, [loadUsers]);

  /* ── Helpers ───────────────────────────────────────── */
  const notify   = (text, type = "success") => setMessage({ type, text });
  const clearMsg = () => setMessage({ type: "", text: "" });

  const activeCount   = users.filter((u) => u.enabled).length;
  const inactiveCount = users.length - activeCount;

  const filteredUsers = users.filter((u) => {
    const q = search.toLowerCase();
    return (
      (u.name.toLowerCase().includes(q) ||
       u.email.toLowerCase().includes(q) ||
       (u.username || "").toLowerCase().includes(q)) &&
      (statusFilter === "All" || u.status === statusFilter)
    );
  });

  /* ── Create ────────────────────────────────────────── */
  const handleAddUser = async (e) => {
    e.preventDefault();
    clearMsg();
    const payload = {
      username:  formData.username.trim(),
      firstName: formData.firstName.trim(),
      lastName:  formData.lastName.trim(),
      email:     formData.email.trim().toLowerCase(),
      password:  formData.password,
    };
    if (payload.username.length < 3)   { notify("Username must be at least 3 characters.", "error"); return; }
    if (payload.password.length < 12)  { notify("Password must be at least 12 characters.", "error"); return; }

    try {
      const created = await adminService.createUser(payload);
      setUsers((prev) => [...prev, normalizeUser(created)]);
      setFormData({ username: "", firstName: "", lastName: "", email: "", password: "" });
      setShowForm(false);
      notify("University user registered successfully.");
    } catch (err) {
      notify(extractApiError(err, "Failed to register user.").message, "error");
    }
  };

  /* ── Activate / Deactivate ─────────────────────────── */
  const toggleStatus = async (userId) => {
    const target = users.find((u) => u.id === userId);
    if (!target) return;
    const nextEnabled = !target.enabled;
    const action = nextEnabled ? "activate" : "deactivate";
    try {
      await adminService.toggleUserStatus(userId, nextEnabled);
      setUsers((prev) =>
        prev.map((u) => u.id === userId ? normalizeUser({ ...u, enabled: nextEnabled }) : u)
      );
      notify(`User account ${action}d successfully.`);
    } catch (err) {
      notify(extractApiError(err, `Failed to ${action} user.`).message, "error");
    }
  };

  /* ── Update ────────────────────────────────────────── */
  const handleEditSave = async (form) => {
    if (!editTarget) return;
    setEditSaving(true);
    try {
      const updated = await adminService.updateUser(editTarget.id, {
        firstName: form.firstName.trim(),
        lastName:  form.lastName.trim(),
        email:     form.email.trim().toLowerCase(),
      });
      setUsers((prev) =>
        prev.map((u) => u.id === editTarget.id ? normalizeUser({ ...u, ...updated }) : u)
      );
      setEditTarget(null);
      notify("User account updated successfully.");
    } catch (err) {
      notify(extractApiError(err, "Failed to update user.").message, "error");
    } finally {
      setEditSaving(false);
    }
  };

  /* ── Delete ────────────────────────────────────────── */
  const handleDeleteConfirm = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await adminService.deleteUser(deleteTarget.id);
      setUsers((prev) => prev.filter((u) => u.id !== deleteTarget.id));
      setDeleteTarget(null);
      notify("User account deleted successfully.");
    } catch (err) {
      setDeleteTarget(null);
      notify(extractApiError(err, "Failed to delete user.").message, "error");
    } finally {
      setDeleting(false);
    }
  };

  /* ── Render ────────────────────────────────────────── */
  return (
    <div className="admin-layout">
      <AdminSidebar />

      <main className="admin-main user-management-page">

        {/* Header */}
        <header className="user-page-header">
          <div>
            <span className="user-eyebrow">UEMSSRS ADMINISTRATION</span>
            <h1>User Management</h1>
            <p>Manage registered students and university community user accounts.</p>
          </div>
          <button type="button" className="user-add-button" onClick={() => { clearMsg(); setShowForm(true); }}>
            <UserPlus size={18} /> Add New User
          </button>
        </header>

        {/* Notice */}
        <section className="user-notice">
          <ShieldCheck size={22} />
          <div>
            <strong>Registered university user administration</strong>
            <p>Manage registered reporters and university community members.</p>
          </div>
        </section>

        {/* Load error */}
        {error && (
          <div style={{ padding: "12px 16px", background: "#fef2f2", border: "1px solid #fca5a5", borderRadius: 8, color: "#dc2626", marginBottom: 16, display: "flex", gap: 8, alignItems: "center" }}>
            <AlertTriangle size={16} /> {error}
          </div>
        )}

        {/* Stats */}
        <section className="user-stat-grid">
          <article className="user-stat-card">
            <div className="user-stat-icon blue"><Users size={23} /></div>
            <div><span>Total Users</span><strong>{users.length}</strong></div>
          </article>
          <article className="user-stat-card">
            <div className="user-stat-icon green"><UserCheck size={23} /></div>
            <div><span>Active Users</span><strong>{activeCount}</strong></div>
          </article>
          <article className="user-stat-card">
            <div className="user-stat-icon orange"><UserX size={23} /></div>
            <div><span>Inactive Users</span><strong>{inactiveCount}</strong></div>
          </article>
        </section>

        {/* Feedback message */}
        {message.text && (
          <div
            className="user-message"
            role={message.type === "error" ? "alert" : "status"}
            style={message.type === "error" ? { background: "#fef2f2", borderColor: "#fca5a5", color: "#dc2626" } : {}}
          >
            {message.text}
          </div>
        )}

        {/* Create form */}
        {showForm && (
          <section className="user-form-panel">
            <div className="user-form-heading">
              <div><h2>Register University User</h2><p>Enter new account details.</p></div>
              <button type="button" className="user-close-button" onClick={() => setShowForm(false)} aria-label="Close">
                <X size={21} />
              </button>
            </div>
            <form onSubmit={handleAddUser}>
              <div className="user-form-grid">
                <label>
                  Username
                  <input type="text" name="username" value={formData.username}
                    onChange={(e) => setFormData((p) => ({ ...p, username: e.target.value }))}
                    placeholder="username" minLength={3} maxLength={50} required />
                </label>
                <label>
                  First Name
                  <input type="text" name="firstName" value={formData.firstName}
                    onChange={(e) => setFormData((p) => ({ ...p, firstName: e.target.value }))}
                    placeholder="First name" maxLength={100} required />
                </label>
                <label>
                  Last Name
                  <input type="text" name="lastName" value={formData.lastName}
                    onChange={(e) => setFormData((p) => ({ ...p, lastName: e.target.value }))}
                    placeholder="Last name" maxLength={100} required />
                </label>
                <label>
                  University Email
                  <input type="email" name="email" value={formData.email}
                    onChange={(e) => setFormData((p) => ({ ...p, email: e.target.value }))}
                    placeholder="user@bdu.edu.et" maxLength={150} required />
                </label>
                <label>
                  Initial Password (min 12 chars)
                  <input type="password" name="password" value={formData.password}
                    onChange={(e) => setFormData((p) => ({ ...p, password: e.target.value }))}
                    placeholder="Minimum 12 characters" minLength={12} maxLength={100} required />
                </label>
              </div>
              <div className="user-form-actions">
                <button type="button" className="user-cancel-button" onClick={() => setShowForm(false)}>Cancel</button>
                <button type="submit" className="user-save-button"><UserPlus size={17} /> Register User</button>
              </div>
            </form>
          </section>
        )}

        {/* Table */}
        <section className="user-table-panel">
          <div className="user-table-heading">
            <div>
              <h2>Registered University Users</h2>
              <p>Search, edit, delete and manage registered user accounts.</p>
            </div>
            <button type="button" className="user-reset-button"
              onClick={() => { setSearch(""); setStatusFilter("All"); clearMsg(); loadUsers(); }}>
              <RefreshCw size={15} /> Refresh
            </button>
          </div>

          <div className="user-filter-row">
            <div className="user-search">
              <Search size={18} />
              <input
                type="text"
                placeholder="Search by name, username, or email..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>
            <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
              <option value="All">All Statuses</option>
              <option value="Active">Active</option>
              <option value="Inactive">Inactive</option>
            </select>
          </div>

          {loading ? (
            <div style={{ padding: 24, textAlign: "center", color: "#64748b" }}>
              <RefreshCw size={22} style={{ margin: "0 auto 8px", display: "block" }} />
              <p>Loading users...</p>
            </div>
          ) : (
            <div className="user-table-wrapper">
              <table className="user-table">
                <thead>
                  <tr>
                    <th>User</th>
                    <th>Username</th>
                    <th>Account Status</th>
                    <th style={{ minWidth: 250 }}>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredUsers.map((item) => (
                    <tr key={item.id}>
                      <td>
                        <strong>{item.name}</strong>
                        <small>{item.email}</small>
                      </td>
                      <td>{item.username || "-"}</td>
                      <td>
                        <span className={`user-status ${item.status.toLowerCase()}`}>
                          {item.status}
                        </span>
                      </td>
                      <td>
                        <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>

                          {/* Activate / Deactivate */}
                          <button
                            type="button"
                            onClick={() => toggleStatus(item.id)}
                            title={item.enabled ? "Deactivate account" : "Activate account"}
                            style={{
                              ...actionBtn,
                              background: item.enabled ? "#fef3c7" : "#dcfce7",
                              color:      item.enabled ? "#b45309"  : "#166534",
                              border: `1px solid ${item.enabled ? "#fde68a" : "#bbf7d0"}`,
                            }}
                          >
                            {item.enabled
                              ? <><ToggleRight size={14} /> Deactivate</>
                              : <><ToggleLeft  size={14} /> Activate</>}
                          </button>

                          {/* Edit */}
                          <button
                            type="button"
                            onClick={() => { clearMsg(); setEditTarget(item); }}
                            title="Edit user details"
                            style={{ ...actionBtn, background: "#eff6ff", color: "#1d4ed8", border: "1px solid #bfdbfe" }}
                          >
                            <Pencil size={14} /> Edit
                          </button>

                          {/* Delete */}
                          {(() => {
                            const isProtected =
                              item.username === "admin" ||
                              item.username === "uemssrs.system" ||
                              (currentUser?.id && item.id === currentUser.id);
                            return (
                              <button
                                type="button"
                                disabled={isProtected}
                                onClick={() => { clearMsg(); setDeleteTarget(item); }}
                                title={isProtected ? "System or active administrator account cannot be deleted" : "Delete user account"}
                                style={{
                                  ...actionBtn,
                                  background: "#fef2f2",
                                  color: "#dc2626",
                                  border: "1px solid #fecaca",
                                  ...(isProtected ? { opacity: 0.45, cursor: "not-allowed" } : {}),
                                }}
                              >
                                <Trash2 size={14} /> Delete
                              </button>
                            );
                          })()}

                        </div>
                      </td>
                    </tr>
                  ))}
                  {filteredUsers.length === 0 && (
                    <tr>
                      <td colSpan="4" className="user-empty">No matching users found.</td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          )}
        </section>
      </main>

      {/* Edit Modal */}
      {editTarget && (
        <EditUserModal
          user={editTarget}
          saving={editSaving}
          onSave={handleEditSave}
          onCancel={() => setEditTarget(null)}
        />
      )}

      {/* Delete Confirm Modal */}
      {deleteTarget && (
        <ConfirmDeleteModal
          user={deleteTarget}
          deleting={deleting}
          onConfirm={handleDeleteConfirm}
          onCancel={() => setDeleteTarget(null)}
        />
      )}
    </div>
  );
}

/* ── Shared styles ──────────────────────────────────────── */
const overlay = {
  position: "fixed", inset: 0, background: "rgba(0,0,0,0.45)",
  display: "flex", alignItems: "center", justifyContent: "center",
  zIndex: 1000, padding: 16,
};
const modalBox = {
  background: "#fff", borderRadius: 12, padding: 28,
  width: "100%", maxWidth: 440,
  boxShadow: "0 20px 60px rgba(0,0,0,0.2)",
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
