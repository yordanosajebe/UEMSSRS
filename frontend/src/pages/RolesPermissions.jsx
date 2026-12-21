import { useCallback, useEffect, useState } from "react";
import { ShieldCheck, Users, ClipboardList, Lock, Save, RotateCcw, Plus, RefreshCw } from "lucide-react";
import AdminSidebar from "../components/AdminSidebar";
import { useToast } from "../context/ToastContext";
import adminService from "../services/adminService";
import { extractApiError } from "../services/api";
import { formatRoleLabel } from "../services/roleUtils";
import "../styles/roles-permissions.css";

const permissionList = [
  { id: "view_reports",    label: "View Reports",      description: "View submitted reports and complaints." },
  { id: "review_reports",  label: "Review Reports",     description: "Review and assess submitted reports." },
  { id: "assign_cases",    label: "Assign Cases",       description: "Assign cases to investigation officers." },
  { id: "manage_cases",    label: "Manage Cases",       description: "Update case progress and investigation details." },
  { id: "view_evidence",   label: "View Evidence",      description: "Access evidence attached to authorized cases." },
  { id: "record_decision", label: "Record Decisions",   description: "Record formal case outcomes and resolutions." },
  { id: "manage_users",    label: "Manage Users",       description: "Create and manage user accounts." },
  { id: "manage_officers", label: "Manage Officers",    description: "Create and manage officer accounts." },
  { id: "manage_roles",    label: "Manage Roles",       description: "Change roles and permission settings." },
  { id: "view_audit_logs", label: "View Audit Logs",    description: "View records of system activities." },
  { id: "system_settings", label: "System Settings",    description: "Manage system configuration." },
];

const DEFAULT_PERMISSIONS = {
  SYSTEM_ADMINISTRATOR: permissionList.map((p) => p.id),
  SAFEGUARDING_OFFICER: ["view_reports","review_reports","assign_cases","manage_cases","view_evidence","record_decision"],
  INVESTIGATION_OFFICER: ["view_reports","manage_cases","view_evidence","record_decision"],
  ETHICS_OFFICER: ["view_reports","review_reports","manage_cases","view_evidence","record_decision"],
};

function normalizeRole(r) {
  return {
    id: r.id || r.name,
    name: r.name,
    displayName: formatRoleLabel(r.name),
    description: r.description || "System role.",
    permissions: Array.isArray(r.permissions) ? r.permissions : DEFAULT_PERMISSIONS[r.name] || [],
  };
}

function RolesPermissions() {
  const { showToast } = useToast();
  const [roles, setRoles] = useState([]);
  const [selectedRoleId, setSelectedRoleId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [newRoleName, setNewRoleName] = useState("");
  const [newRoleDescription, setNewRoleDescription] = useState("");
  const [showForm, setShowForm] = useState(false);
  const [message, setMessage] = useState("");

  const loadRoles = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const data = await adminService.getRoles();
      const list = Array.isArray(data?.content) ? data.content : Array.isArray(data) ? data : [];
      if (list.length > 0) {
        const normalized = list.map(normalizeRole);
        setRoles(normalized);
        setSelectedRoleId((prev) => prev || normalized[0].id);
      }
    } catch {
      setError("Failed to load roles. Please check your connection.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { loadRoles(); }, [loadRoles]);

  const selectedRole = roles.find((r) => r.id === selectedRoleId);
  const isLockedAdmin = selectedRole?.name === "SYSTEM_ADMINISTRATOR";

  const togglePermission = (permId) => {
    if (isLockedAdmin) { setMessage("System Administrator permissions are locked."); return; }
    setRoles((prev) => prev.map((r) => {
      if (r.id !== selectedRoleId) return r;
      return {
        ...r,
        permissions: r.permissions.includes(permId)
          ? r.permissions.filter((p) => p !== permId)
          : [...r.permissions, permId],
      };
    }));
    setMessage("");
  };

  const addRole = (e) => {
    e.preventDefault();
    const cleanName = newRoleName.trim().toUpperCase().replace(/\s+/g, "_");
    if (!cleanName) { setMessage("Please enter a role name."); return; }
    if (roles.some((r) => r.name.toLowerCase() === cleanName.toLowerCase())) {
      setMessage("A role with this name already exists."); return;
    }
    const newRole = normalizeRole({ id: Date.now(), name: cleanName, description: newRoleDescription.trim() || "Custom system role.", permissions: [] });
    setRoles((prev) => [...prev, newRole]);
    setSelectedRoleId(newRole.id);
    setNewRoleName(""); setNewRoleDescription(""); setShowForm(false);
    setMessage("New role added. Assign permissions and save.");
  };

  const resetSelectedRole = () => {
    if (!selectedRole) return;
    const defaults = DEFAULT_PERMISSIONS[selectedRole.name];
    if (!defaults) { setMessage("This custom role has no default preset."); return; }
    setRoles((prev) => prev.map((r) => r.id === selectedRoleId ? { ...r, permissions: [...defaults] } : r));
    setMessage("Permissions restored to defaults.");
  };

  const saveChanges = async () => {
    if (!selectedRole) return;
    try {
      await adminService.updateRolePermissions(selectedRole.id, selectedRole.permissions);
      showToast("Role permissions updated.", "success");
      setMessage("Role permissions saved successfully.");
    } catch (err) {
      const msg = extractApiError(err, "Failed to save role permissions.").message;
      setMessage(msg);
      showToast(msg, "error");
    }
  };

  return (
    <div className="admin-layout">
      <AdminSidebar />
      <main className="admin-main roles-page">
        <div className="roles-header">
          <div><h1>Roles &amp; Permissions</h1><p>Manage system roles and control access to UEMSSRS features.</p></div>
          <div style={{ display: "flex", gap: 10 }}>
            <button className="roles-reset-button" onClick={loadRoles}><RefreshCw size={15} /> Refresh</button>
            <button className="roles-add-button" onClick={() => { setShowForm(!showForm); setMessage(""); }}><Plus size={18} /> Add Role</button>
          </div>
        </div>

        {error && <div style={{ padding: "12px 16px", background: "#fef2f2", border: "1px solid #fca5a5", borderRadius: 8, color: "#dc2626", marginBottom: 16 }}>{error}</div>}
        {message && <div className="roles-message" role="status">{message}</div>}

        {showForm && (
          <form className="roles-form" onSubmit={addRole}>
            <h2>Create a New Role</h2>
            <label htmlFor="roleName">Role Name</label>
            <input id="roleName" type="text" value={newRoleName} onChange={(e) => setNewRoleName(e.target.value)} placeholder="Enter role name" required />
            <label htmlFor="roleDescription">Description</label>
            <input id="roleDescription" type="text" value={newRoleDescription} onChange={(e) => setNewRoleDescription(e.target.value)} placeholder="Describe this role" />
            <div className="roles-form-actions">
              <button type="submit" className="roles-save-button">Create Role</button>
              <button type="button" className="roles-cancel-button" onClick={() => setShowForm(false)}>Cancel</button>
            </div>
          </form>
        )}

        <div className="roles-summary">
          <div className="roles-summary-card"><Users size={24} /><div><span>Total Roles</span><strong>{roles.length}</strong></div></div>
          <div className="roles-summary-card"><ClipboardList size={24} /><div><span>Available Permissions</span><strong>{permissionList.length}</strong></div></div>
          <div className="roles-summary-card"><ShieldCheck size={24} /><div><span>Selected Role</span><strong>{selectedRole?.displayName || "None"}</strong></div></div>
        </div>

        {loading ? (
          <div style={{ padding: "24px", textAlign: "center", color: "#64748b" }}><RefreshCw size={22} style={{ margin: "0 auto 8px", display: "block" }} /><p>Loading roles...</p></div>
        ) : (
          <div className="roles-content">
            <section className="roles-list-panel">
              <h2>System Roles</h2>
              <p className="roles-panel-description">Select a role to view its permissions.</p>
              <div className="roles-list">
                {roles.map((role) => (
                  <button key={role.id} className={`role-item ${selectedRoleId === role.id ? "active" : ""}`} onClick={() => { setSelectedRoleId(role.id); setMessage(""); }}>
                    <span className="role-icon"><ShieldCheck size={20} /></span>
                    <span className="role-item-text">
                      <strong>{role.displayName}</strong>
                      <small>{role.permissions.length} permissions</small>
                    </span>
                  </button>
                ))}
              </div>
            </section>

            <section className="roles-permissions-panel">
              {selectedRole ? (
                <>
                  <div className="permissions-heading">
                    <div><h2>{selectedRole.displayName}</h2><p>{selectedRole.description}</p></div>
                    <span className="permission-count">{selectedRole.permissions.length} / {permissionList.length}</span>
                  </div>
                  {isLockedAdmin && (
                    <div className="admin-role-notice"><Lock size={17} /> System Administrator permissions are locked to preserve full administrative access.</div>
                  )}
                  <div className="permission-list">
                    {permissionList.map((perm) => (
                      <label className="permission-row" key={perm.id}>
                        <span className="permission-info"><strong>{perm.label}</strong><small>{perm.description}</small></span>
                        <input type="checkbox" checked={selectedRole.permissions.includes(perm.id)} disabled={isLockedAdmin} onChange={() => togglePermission(perm.id)} />
                      </label>
                    ))}
                  </div>
                  <div className="permissions-actions">
                    <button className="roles-reset-button" onClick={resetSelectedRole}><RotateCcw size={17} /> Reset</button>
                    <button className="roles-save-button" onClick={saveChanges}><Save size={17} /> Save Changes</button>
                  </div>
                </>
              ) : (
                <p>Select a role to view its permissions.</p>
              )}
            </section>
          </div>
        )}
      </main>
    </div>
  );
}

export default RolesPermissions;
