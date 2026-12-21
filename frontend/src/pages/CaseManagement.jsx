import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  Search,
  Filter,
  Eye,
  ClipboardList,
  Clock,
  CheckCircle,
  AlertTriangle,
  RefreshCw,
} from "lucide-react";
import NotificationBell from "../components/NotificationBell";
import NotificationBanner from "../components/NotificationBanner";
import { PriorityBadge, StatusBadge } from "../components/StatusBadge";
import { useToast } from "../context/ToastContext";
import caseService, {
  CASE_STATUSES,
  normalizeCaseRecord,
} from "../services/caseService";
import { extractApiError } from "../services/api";
import "../styles/case-management.css";

function CaseManagement() {
  const { showToast } = useToast();
  const [cases, setCases] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("All");
  const [priorityFilter, setPriorityFilter] = useState("All");

  const loadCases = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const data = await caseService.getAssignedCases();
      const rawList = Array.isArray(data?.content)
        ? data.content
        : Array.isArray(data)
        ? data
        : [];
      setCases(rawList.map(normalizeCaseRecord));
    } catch {
      setError("Failed to load cases. Please ensure the backend is running.");
      setCases([]);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadCases();
  }, [loadCases]);

  const filteredCases = cases.filter((item) => {
    const query = search.toLowerCase();
    const searchMatch =
      item.caseReference.toLowerCase().includes(query) ||
      item.title.toLowerCase().includes(query) ||
      item.categoryName.toLowerCase().includes(query) ||
      item.officer.toLowerCase().includes(query);
    const statusMatch = statusFilter === "All" || item.status === statusFilter;
    const priorityMatch = priorityFilter === "All" || item.priority === priorityFilter;
    return searchMatch && statusMatch && priorityMatch;
  });

  const updateStatus = async (caseId, value) => {
    try {
      await caseService.updateStatus(caseId, value, "Updated from Case Management");
      setCases((prev) =>
        prev.map((item) => (item.id === caseId ? { ...item, status: value } : item))
      );
      showToast("Case status updated.", "success");
    } catch (err) {
      showToast(extractApiError(err, "Failed to update case status.").message, "error");
    }
  };

  const pendingCount = cases.filter((i) =>
    ["OPEN", "UNDER_REVIEW", "PENDING_REVIEW"].includes(i.status)
  ).length;
  const investigationCount = cases.filter((i) =>
    ["INVESTIGATION", "UNDER_INVESTIGATION", "PENDING_DECISION"].includes(i.status)
  ).length;
  const resolvedCount = cases.filter((i) =>
    ["RESOLVED", "CLOSED"].includes(i.status)
  ).length;

  return (
    <div className="case-management-page">
      <div className="case-management-header">
        <div>
          <span className="case-management-label">OFFICER WORKSPACE</span>
          <h1>Assigned Cases</h1>
          <p>Investigate assigned cases, record progress and submit resolutions.</p>
        </div>
        <div className="ui-portal-header-actions">
          <NotificationBell audience="OFFICER" />
        </div>
      </div>

      <NotificationBanner audience="OFFICER" />

      {error && (
        <div style={{ display: "flex", alignItems: "center", gap: 8, padding: "12px 16px", background: "#fef2f2", borderRadius: 8, border: "1px solid #fca5a5", marginBottom: 16 }}>
          <AlertTriangle size={18} color="#dc2626" />
          <span style={{ color: "#dc2626" }}>{error}</span>
        </div>
      )}

      <div className="case-statistics">
        <div className="case-stat-card">
          <div className="case-stat-icon blue"><ClipboardList /></div>
          <div><span>Total Cases</span><h2>{cases.length}</h2></div>
        </div>
        <div className="case-stat-card">
          <div className="case-stat-icon orange"><Clock /></div>
          <div><span>Open / Review</span><h2>{pendingCount}</h2></div>
        </div>
        <div className="case-stat-card">
          <div className="case-stat-icon purple"><AlertTriangle /></div>
          <div><span>In Investigation</span><h2>{investigationCount}</h2></div>
        </div>
        <div className="case-stat-card">
          <div className="case-stat-icon green"><CheckCircle /></div>
          <div><span>Resolved / Closed</span><h2>{resolvedCount}</h2></div>
        </div>
      </div>

      <div className="case-management-content">
        <div className="case-table-heading">
          <div>
            <h2>My Assigned Cases</h2>
            <p>Review assigned report details, investigate, and resolve cases.</p>
          </div>
          <div style={{ display: "flex", gap: 10, alignItems: "center" }}>
            <span className="case-total-badge">{filteredCases.length} cases found</span>
            <button
              onClick={loadCases}
              style={{ display: "flex", alignItems: "center", gap: 6, padding: "6px 12px", borderRadius: 6, border: "1px solid #d5dde7", background: "#fff", cursor: "pointer", fontSize: 13 }}
            >
              <RefreshCw size={14} /> Refresh
            </button>
          </div>
        </div>

        <div className="case-filters">
          <div className="case-search-box">
            <Search size={19} />
            <input
              type="text"
              placeholder="Search by reference, title, or officer..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>
          <div className="case-filter-control">
            <Filter size={17} />
            <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
              <option value="All">All statuses</option>
              <option value="OPEN">Open</option>
              <option value="UNDER_REVIEW">Under Review</option>
              <option value="INVESTIGATION">Under Investigation</option>
              <option value="PENDING_DECISION">Pending Decision</option>
              <option value="RESOLVED">Resolved</option>
              <option value="CLOSED">Closed</option>
            </select>
          </div>
          <div className="case-filter-control">
            <select value={priorityFilter} onChange={(e) => setPriorityFilter(e.target.value)}>
              <option value="All">All priorities</option>
              <option value="High">High</option>
              <option value="Medium">Medium</option>
              <option value="Low">Low</option>
            </select>
          </div>
        </div>

        {loading ? (
          <div style={{ padding: "32px", textAlign: "center", color: "#64748b" }}>
            <RefreshCw size={24} style={{ margin: "0 auto 10px", display: "block" }} />
            <p>Loading cases...</p>
          </div>
        ) : (
          <div className="case-table-wrapper">
            <table className="case-management-table">
              <thead>
                <tr>
                  <th>CASE REFERENCE</th>
                  <th>CASE TITLE</th>
                  <th>PRIORITY</th>
                  <th>STATUS</th>
                  <th>INVESTIGATION PROGRESS</th>
                  <th>ACTIONS</th>
                </tr>
              </thead>
              <tbody>
                {filteredCases.map((item) => (
                  <tr key={item.id}>
                    <td>
                      <strong className="case-reference">{item.caseReference}</strong>
                      <small>{item.date}</small>
                    </td>
                    <td>
                      <strong>{item.title}</strong>
                      <small>{item.categoryName} • {item.officer}</small>
                    </td>
                    <td><PriorityBadge priority={item.priority} /></td>
                    <td><StatusBadge status={item.status} /></td>
                    <td>
                      <select
                        className="case-status-select"
                        value={item.status}
                        onChange={(e) => updateStatus(item.id, e.target.value)}
                        aria-label={`Update progress for ${item.caseReference}`}
                      >
                        {CASE_STATUSES.map((code) => (
                          <option key={code} value={code}>
                            {code.replace(/_/g, " ")}
                          </option>
                        ))}
                      </select>
                    </td>
                    <td>
                      <Link
                        className="case-view-button"
                        to={`/cases/${item.caseReference}`}
                        title={`Open investigation for ${item.caseReference}`}
                      >
                        <Eye size={16} /> Investigate
                      </Link>
                    </td>
                  </tr>
                ))}
                {filteredCases.length === 0 && (
                  <tr>
                    <td colSpan="6" className="case-empty-message">
                      No assigned cases match your search or filters.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        )}

        <div className="case-management-footer">
          Showing {filteredCases.length} of {cases.length} assigned cases
        </div>
      </div>
    </div>
  );
}

export default CaseManagement;
