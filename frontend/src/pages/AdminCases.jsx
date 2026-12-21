import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  Search,
  FileText,
  Clock,
  CheckCircle,
  AlertTriangle,
  Eye,
  UserCheck,
  RefreshCw,
} from "lucide-react";
import AdminSidebar from "../components/AdminSidebar";
import NotificationBell from "../components/NotificationBell";
import NotificationBanner from "../components/NotificationBanner";
import { PriorityBadge, StatusBadge } from "../components/StatusBadge";
import { useToast } from "../context/ToastContext";
import adminService from "../services/adminService";
import caseService, { normalizeCaseRecord } from "../services/caseService";
import { extractApiError } from "../services/api";
import { formatRoleLabel } from "../services/roleUtils";
import "../styles/admin-cases.css";

function AdminCases() {
  const { showToast } = useToast();

  const [cases, setCases] = useState([]);
  const [officers, setOfficers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("All");
  const [priorityFilter, setPriorityFilter] = useState("All");

  const loadData = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [casesRes, officersRes] = await Promise.allSettled([
        caseService.getAllCases(),
        adminService.getOfficers(),
      ]);

      if (casesRes.status === "fulfilled" && casesRes.value) {
        const list = Array.isArray(casesRes.value?.content)
          ? casesRes.value.content
          : Array.isArray(casesRes.value)
          ? casesRes.value
          : [];
        setCases(list.map(normalizeCaseRecord));
      }

      if (officersRes.status === "fulfilled" && officersRes.value) {
        const list = Array.isArray(officersRes.value?.content)
          ? officersRes.value.content
          : Array.isArray(officersRes.value)
          ? officersRes.value
          : [];
        setOfficers([
          { id: "", name: "Unassigned", roleLabel: "" },
          ...list.map((off) => ({
            id: off.id,
            name:
              off.name ||
              [off.firstName, off.lastName].filter(Boolean).join(" ") ||
              off.username,
            roleLabel: formatRoleLabel(off.role || ""),
          })),
        ]);
      }
    } catch {
      setError("Failed to load cases. Please check your connection.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleAssignOfficer = async (caseId, officerId) => {
    if (!officerId) return;
    const chosen = officers.find((o) => String(o.id) === String(officerId));
    try {
      await caseService.assignOfficer(caseId, {
        assignedUserId: officerId,
        assignmentReason: "Assigned via Reports & Cases Administration",
      });
      showToast(`Assigned case to ${chosen?.name || "officer"}.`, "success");
      await loadData();
    } catch (err) {
      showToast(extractApiError(err, "Failed to assign case.").message, "error");
    }
  };

  const filteredCases = cases.filter((item) => {
    const query = search.toLowerCase();
    const matchesSearch =
      item.caseReference.toLowerCase().includes(query) ||
      item.title.toLowerCase().includes(query) ||
      item.categoryName.toLowerCase().includes(query) ||
      item.officer.toLowerCase().includes(query);
    const matchesStatus = statusFilter === "All" || item.status === statusFilter;
    const matchesPriority = priorityFilter === "All" || item.priority === priorityFilter;
    return matchesSearch && matchesStatus && matchesPriority;
  });

  const pending = cases.filter((i) =>
    ["OPEN", "UNDER_REVIEW", "PENDING_REVIEW"].includes(i.status)
  ).length;
  const investigating = cases.filter((i) =>
    ["INVESTIGATION", "UNDER_INVESTIGATION", "PENDING_DECISION"].includes(i.status)
  ).length;
  const resolved = cases.filter((i) =>
    ["RESOLVED", "CLOSED"].includes(i.status)
  ).length;

  return (
    <div className="admin-layout">
      <AdminSidebar />

      <main className="admin-main admin-cases-page">
        <div className="admin-cases-header">
          <div>
            <span className="admin-cases-eyebrow">ADMINISTRATION</span>
            <h1>Reports &amp; Cases</h1>
            <p>Manage, review and assign reported cases to officers.</p>
          </div>
          <div className="ui-portal-header-actions">
            <NotificationBell
              audience="ADMIN"
              onSelectNotification={(item) => {
                if (item.caseReference) setSearch(item.caseReference);
              }}
            />
          </div>
        </div>

        <NotificationBanner
          audience="ADMIN"
          onSelectNotification={(item) => {
            if (item.caseReference) setSearch(item.caseReference);
          }}
        />

        {error && (
          <div className="admin-cases-stats" style={{ marginBottom: 0 }}>
            <div style={{ color: "#dc2626", display: "flex", alignItems: "center", gap: 8, padding: "12px 16px", background: "#fef2f2", borderRadius: 8, border: "1px solid #fca5a5" }}>
              <AlertTriangle size={18} />
              <span>{error}</span>
            </div>
          </div>
        )}

        <div className="admin-cases-stats">
          <div className="admin-cases-stat">
            <div className="admin-cases-icon blue"><FileText /></div>
            <div><span>Total Cases</span><h2>{cases.length}</h2></div>
          </div>
          <div className="admin-cases-stat">
            <div className="admin-cases-icon orange"><Clock /></div>
            <div><span>Open / Review</span><h2>{pending}</h2></div>
          </div>
          <div className="admin-cases-stat">
            <div className="admin-cases-icon purple"><AlertTriangle /></div>
            <div><span>In Investigation</span><h2>{investigating}</h2></div>
          </div>
          <div className="admin-cases-stat">
            <div className="admin-cases-icon green"><CheckCircle /></div>
            <div><span>Resolved / Closed</span><h2>{resolved}</h2></div>
          </div>
        </div>

        <section className="admin-cases-panel">
          <div className="admin-cases-panel-heading">
            <div>
              <h2>All Reported Cases</h2>
              <p>Search, review and manage case records.</p>
            </div>
            <div style={{ display: "flex", gap: 10, alignItems: "center" }}>
              <span className="admin-cases-count">{filteredCases.length} cases</span>
              <button className="admin-reset-button" onClick={loadData}>
                <RefreshCw size={14} /> Refresh
              </button>
            </div>
          </div>

          <div className="admin-cases-filters">
            <div className="admin-cases-search">
              <Search size={18} />
              <input
                type="text"
                placeholder="Search case reference, title or officer..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>
            <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
              <option value="All">All statuses</option>
              <option value="OPEN">Open</option>
              <option value="UNDER_REVIEW">Under Review</option>
              <option value="INVESTIGATION">Under Investigation</option>
              <option value="PENDING_DECISION">Pending Decision</option>
              <option value="RESOLVED">Resolved</option>
              <option value="CLOSED">Closed</option>
            </select>
            <select value={priorityFilter} onChange={(e) => setPriorityFilter(e.target.value)}>
              <option value="All">All priorities</option>
              <option value="High">High</option>
              <option value="Medium">Medium</option>
              <option value="Low">Low</option>
            </select>
          </div>

          {loading ? (
            <div style={{ padding: "32px", textAlign: "center", color: "#64748b" }}>
              <RefreshCw size={24} style={{ margin: "0 auto 10px", display: "block" }} />
              <p>Loading cases...</p>
            </div>
          ) : (
            <div className="admin-cases-table-wrapper">
              <table className="admin-cases-table">
                <thead>
                  <tr>
                    <th>CASE REFERENCE</th>
                    <th>REPORT TITLE</th>
                    <th>PRIORITY</th>
                    <th>STATUS</th>
                    <th>ASSIGNED OFFICER</th>
                    <th>ACTION</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredCases.map((item) => (
                    <tr key={item.id}>
                      <td>
                        <strong className="admin-case-reference">{item.caseReference}</strong>
                        <small>{item.date}</small>
                      </td>
                      <td>
                        <strong>{item.title}</strong>
                        <small>{item.categoryName}</small>
                      </td>
                      <td><PriorityBadge priority={item.priority} /></td>
                      <td><StatusBadge status={item.status} /></td>
                      <td>
                        <div className="admin-case-assignment">
                          <UserCheck size={16} />
                          <select
                            value={item.assignedUserId || ""}
                            onChange={(e) => handleAssignOfficer(item.id, e.target.value)}
                            aria-label={`Assign officer to ${item.caseReference}`}
                          >
                            {officers.map((officer) => (
                              <option key={officer.id} value={officer.id}>
                                {officer.roleLabel
                                  ? `${officer.name} (${officer.roleLabel})`
                                  : officer.name}
                              </option>
                            ))}
                          </select>
                        </div>
                      </td>
                      <td>
                        <Link to={`/cases/${item.caseReference}`} className="admin-case-view">
                          <Eye size={16} /> View
                        </Link>
                      </td>
                    </tr>
                  ))}
                  {filteredCases.length === 0 && (
                    <tr>
                      <td colSpan="6" className="admin-cases-empty">No matching cases found.</td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          )}

          <div className="admin-cases-footer">
            Showing {filteredCases.length} of {cases.length} cases
          </div>
        </section>
      </main>
    </div>
  );
}

export default AdminCases;
