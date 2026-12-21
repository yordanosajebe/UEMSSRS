import { useCallback, useEffect, useMemo, useState } from "react";
import {
  AlertCircle,
  CheckCircle,
  Clock,
  FileText,
  Search,
  Eye,
  RefreshCw,
  FolderOpen,
  Activity,
  CalendarDays,
} from "lucide-react";
import { Link } from "react-router-dom";
import NotificationBell from "../components/NotificationBell";
import NotificationBanner from "../components/NotificationBanner";
import { PriorityBadge, StatusBadge } from "../components/StatusBadge";
import caseService, { normalizeCaseRecord } from "../services/caseService";
import "../styles/dashboard.css";

function Dashboard() {
  const [cases, setCases] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [searchTerm, setSearchTerm] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [priorityFilter, setPriorityFilter] = useState("ALL");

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
      setError("Could not load cases. Please ensure the backend is running.");
      setCases([]);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadCases();
  }, [loadCases]);

  const filteredCases = useMemo(() => {
    const query = searchTerm.toLowerCase();
    return cases.filter((item) => {
      const searchMatch =
        item.caseReference.toLowerCase().includes(query) ||
        item.title.toLowerCase().includes(query) ||
        item.categoryName.toLowerCase().includes(query) ||
        item.officer.toLowerCase().includes(query);
      const statusMatch = statusFilter === "ALL" || item.status === statusFilter;
      const priorityMatch = priorityFilter === "ALL" || item.priority === priorityFilter;
      return searchMatch && statusMatch && priorityMatch;
    });
  }, [cases, searchTerm, statusFilter, priorityFilter]);

  const statistics = [
    {
      label: "Assigned Cases",
      value: cases.length,
      icon: <FolderOpen size={23} />,
      color: "blue",
    },
    {
      label: "Open / Under Review",
      value: cases.filter((item) =>
        ["OPEN", "UNDER_REVIEW", "PENDING_REVIEW"].includes(item.status)
      ).length,
      icon: <AlertCircle size={23} />,
      color: "orange",
    },
    {
      label: "In Investigation",
      value: cases.filter((item) =>
        ["INVESTIGATION", "UNDER_INVESTIGATION", "PENDING_DECISION"].includes(item.status)
      ).length,
      icon: <Clock size={23} />,
      color: "purple",
    },
    {
      label: "Resolved / Closed",
      value: cases.filter((item) =>
        ["RESOLVED", "CLOSED"].includes(item.status)
      ).length,
      icon: <CheckCircle size={23} />,
      color: "green",
    },
  ];

  const handleRefresh = () => {
    loadCases();
    setSearchTerm("");
    setStatusFilter("ALL");
    setPriorityFilter("ALL");
  };

  return (
    <div className="officer-dashboard">
      <div className="dashboard-header">
        <div>
          <span className="dashboard-eyebrow">UEMSSRS MANAGEMENT PORTAL</span>
          <h1>Officer Dashboard</h1>
          <p>Manage assigned reports, investigations and case resolutions.</p>
        </div>

        <div className="ui-portal-header-actions">
          <NotificationBell audience="OFFICER" />
          <div className="dashboard-date">
            <CalendarDays size={18} />
            <span>Case Management Workspace</span>
          </div>
        </div>
      </div>

      <NotificationBanner audience="OFFICER" />

      <div className="dashboard-notice">
        <span className="dashboard-notice-icon">✓</span>
        <div>
          <strong>Officer workspace</strong>
          <p>Review assigned reports, record investigation findings, and resolve cases.</p>
        </div>
      </div>

      <div className="dashboard-stat-grid">
        {statistics.map((stat) => (
          <div className="dashboard-stat-card" key={stat.label}>
            <div className={`dashboard-stat-icon ${stat.color}`}>{stat.icon}</div>
            <div>
              <h2>{stat.value}</h2>
              <p>{stat.label}</p>
            </div>
          </div>
        ))}
      </div>

      <section className="dashboard-cases-section">
        <div className="dashboard-section-heading">
          <div>
            <h2>
              <FileText size={21} />
              Assigned Cases
            </h2>
            <p>Open any assigned report to investigate and resolve it.</p>
          </div>
          <button type="button" className="dashboard-refresh" onClick={handleRefresh}>
            <RefreshCw size={16} />
            Reset filters
          </button>
        </div>

        {error && (
          <div className="dashboard-error-banner">
            <AlertCircle size={18} />
            <span>{error}</span>
          </div>
        )}

        {loading ? (
          <div className="dashboard-empty">
            <RefreshCw size={28} />
            <h3>Loading cases…</h3>
          </div>
        ) : (
          <>
            <div className="dashboard-filters">
              <div className="dashboard-search">
                <Search size={19} />
                <input
                  type="search"
                  placeholder="Search by reference, title, category, or officer..."
                  value={searchTerm}
                  onChange={(e) => setSearchTerm(e.target.value)}
                />
              </div>

              <select
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
                aria-label="Filter by case status"
              >
                <option value="ALL">All statuses</option>
                <option value="OPEN">Open</option>
                <option value="UNDER_REVIEW">Under Review</option>
                <option value="INVESTIGATION">Under Investigation</option>
                <option value="PENDING_DECISION">Pending Decision</option>
                <option value="RESOLVED">Resolved</option>
                <option value="CLOSED">Closed</option>
              </select>

              <select
                value={priorityFilter}
                onChange={(e) => setPriorityFilter(e.target.value)}
                aria-label="Filter by priority"
              >
                <option value="ALL">All priorities</option>
                <option value="High">High Priority</option>
                <option value="Medium">Medium Priority</option>
                <option value="Low">Low Priority</option>
              </select>
            </div>

            <div className="dashboard-table-wrapper">
              <table className="dashboard-table">
                <thead>
                  <tr>
                    <th>Case Reference</th>
                    <th>Report Title</th>
                    <th>Assigned Officer</th>
                    <th>Submitted Date</th>
                    <th>Priority</th>
                    <th>Status</th>
                    <th>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredCases.map((item) => (
                    <tr key={item.id}>
                      <td className="dashboard-reference">{item.caseReference}</td>
                      <td>
                        <div>{item.title}</div>
                        <small style={{ color: "#64748b" }}>{item.categoryName}</small>
                      </td>
                      <td>{item.officer}</td>
                      <td>{item.date}</td>
                      <td><PriorityBadge priority={item.priority} /></td>
                      <td><StatusBadge status={item.status} /></td>
                      <td>
                        <Link to={`/cases/${item.caseReference}`} className="dashboard-view-button">
                          <Eye size={16} />
                          View
                        </Link>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>

              {filteredCases.length === 0 && !loading && (
                <div className="dashboard-empty">
                  <Search size={28} />
                  <h3>No cases found</h3>
                  <p>Try changing your search or filter settings.</p>
                </div>
              )}
            </div>

            <div className="dashboard-table-footer">
              Showing {filteredCases.length} of {cases.length} assigned cases
            </div>
          </>
        )}
      </section>
    </div>
  );
}

export default Dashboard;
