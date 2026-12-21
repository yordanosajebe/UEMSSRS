import { useCallback, useEffect, useMemo, useState } from "react";
import {
  Activity,
  Search,
  RefreshCw,
  ShieldCheck,
  AlertTriangle,
  CheckCircle,
  Clock,
} from "lucide-react";
import AdminSidebar from "../components/AdminSidebar";
import adminService from "../services/adminService";
import "../styles/audit-logs.css";

function normalizeAuditEvent(item) {
  const actionStr = String(item.action || "EVENT");
  const isWarning =
    actionStr.includes("FAILED") ||
    actionStr.includes("DENIED") ||
    actionStr.includes("UNAUTHORIZED") ||
    item.status === "Warning";

  const timestamp = item.occurredAt ? new Date(item.occurredAt) : null;
  const dateStr =
    timestamp && !Number.isNaN(timestamp.getTime())
      ? timestamp.toLocaleDateString()
      : item.date || "-";
  const timeStr =
    timestamp && !Number.isNaN(timestamp.getTime())
      ? timestamp.toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })
      : item.time || "";

  return {
    id: item.id,
    user: item.username || item.user || "System",
    email: item.ipAddress || item.email || "-",
    action: actionStr,
    category: item.entityType || item.category || "System",
    description: item.details || item.description || "",
    date: dateStr,
    time: timeStr,
    status: isWarning ? "Warning" : "Success",
  };
}

function AuditLogs() {
  const [logs, setLogs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [categoryFilter, setCategoryFilter] = useState("All");
  const [statusFilter, setStatusFilter] = useState("All");

  const loadLogs = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const data = await adminService.getAuditLogs({ page: 0, size: 100 });
      const list = Array.isArray(data?.content)
        ? data.content
        : Array.isArray(data)
        ? data
        : [];
      setLogs(list.map(normalizeAuditEvent));
    } catch {
      setError("Failed to load audit logs. Please check your connection.");
      setLogs([]);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { loadLogs(); }, [loadLogs]);

  const categories = useMemo(
    () => Array.from(new Set(logs.map((l) => l.category).filter(Boolean))),
    [logs]
  );

  const filteredLogs = useMemo(() => {
    const q = search.toLowerCase();
    return logs.filter((log) => {
      const matchesSearch =
        log.user.toLowerCase().includes(q) ||
        log.email.toLowerCase().includes(q) ||
        log.action.toLowerCase().includes(q) ||
        log.description.toLowerCase().includes(q);
      const matchesCategory = categoryFilter === "All" || log.category === categoryFilter;
      const matchesStatus = statusFilter === "All" || log.status === statusFilter;
      return matchesSearch && matchesCategory && matchesStatus;
    });
  }, [logs, search, categoryFilter, statusFilter]);

  const successCount = logs.filter((l) => l.status === "Success").length;
  const warningCount = logs.filter((l) => l.status === "Warning").length;

  return (
    <div className="admin-layout">
      <AdminSidebar />

      <main className="admin-main audit-page">
        <div className="audit-header">
          <div>
            <h1>Audit Logs</h1>
            <p>Monitor user activities, security events, and system operations.</p>
          </div>
        </div>

        <div className="audit-notice">
          <ShieldCheck size={19} />
          <span>Audit logs support accountability and compliance monitoring.</span>
        </div>

        {error && (
          <div style={{ padding: "12px 16px", background: "#fef2f2", border: "1px solid #fca5a5", borderRadius: 8, color: "#dc2626", marginBottom: 16 }}>
            {error}
          </div>
        )}

        <div className="audit-summary">
          <div className="audit-summary-card">
            <div className="audit-icon blue"><Activity size={23} /></div>
            <div><span>Total Activities</span><strong>{logs.length}</strong></div>
          </div>
          <div className="audit-summary-card">
            <div className="audit-icon green"><CheckCircle size={23} /></div>
            <div><span>Successful Actions</span><strong>{successCount}</strong></div>
          </div>
          <div className="audit-summary-card">
            <div className="audit-icon orange"><AlertTriangle size={23} /></div>
            <div><span>Warnings</span><strong>{warningCount}</strong></div>
          </div>
          <div className="audit-summary-card">
            <div className="audit-icon purple"><Clock size={23} /></div>
            <div><span>Displayed Results</span><strong>{filteredLogs.length}</strong></div>
          </div>
        </div>

        <section className="audit-table-section">
          <div className="audit-section-heading">
            <div><h2>System Activity History</h2><p>Review recorded audit trail events.</p></div>
          </div>

          <div className="audit-filters">
            <div className="audit-search">
              <Search size={18} />
              <input
                type="text"
                placeholder="Search user, action, or description..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>
            <select value={categoryFilter} onChange={(e) => setCategoryFilter(e.target.value)}>
              <option value="All">All Entity Types</option>
              {categories.map((cat) => <option key={cat} value={cat}>{cat}</option>)}
            </select>
            <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
              <option value="All">All Statuses</option>
              <option value="Success">Success</option>
              <option value="Warning">Warning</option>
            </select>
            <button className="audit-reset-button" onClick={() => { setSearch(""); setCategoryFilter("All"); setStatusFilter("All"); loadLogs(); }}>
              <RefreshCw size={16} /> Refresh
            </button>
          </div>

          {loading ? (
            <div style={{ padding: "24px", textAlign: "center", color: "#64748b" }}>
              <RefreshCw size={22} style={{ margin: "0 auto 8px", display: "block" }} /><p>Loading audit logs...</p>
            </div>
          ) : (
            <div className="audit-table-wrapper">
              <table className="audit-table">
                <thead>
                  <tr>
                    <th>User / IP</th>
                    <th>Activity</th>
                    <th>Entity Type</th>
                    <th>Date &amp; Time</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredLogs.length > 0 ? (
                    filteredLogs.map((log) => (
                      <tr key={log.id}>
                        <td><div className="audit-user"><strong>{log.user}</strong><small>{log.email}</small></div></td>
                        <td><div className="audit-action"><strong>{log.action}</strong><small>{log.description}</small></div></td>
                        <td><span className="audit-category">{log.category}</span></td>
                        <td><div className="audit-date"><strong>{log.date}</strong><small>{log.time}</small></div></td>
                        <td>
                          <span className={`audit-status ${log.status === "Success" ? "success" : "warning"}`}>
                            {log.status === "Success" ? <CheckCircle size={14} /> : <AlertTriangle size={14} />}
                            {log.status}
                          </span>
                        </td>
                      </tr>
                    ))
                  ) : (
                    <tr><td colSpan="5" className="audit-empty">No activities found.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          )}

          <div className="audit-results">
            Showing {filteredLogs.length} of {logs.length} activities
          </div>
        </section>
      </main>
    </div>
  );
}

export default AuditLogs;
