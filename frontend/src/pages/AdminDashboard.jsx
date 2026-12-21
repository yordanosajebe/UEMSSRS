import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  Users,
  FileText,
  Clock,
  CheckCircle,
  AlertTriangle,
  UserPlus,
  ClipboardList,
  Activity,
  Search,
  RefreshCw,
  Eye,
} from "lucide-react";
import AdminSidebar from "../components/AdminSidebar";
import NotificationBell from "../components/NotificationBell";
import NotificationBanner from "../components/NotificationBanner";
import { PriorityBadge, StatusBadge } from "../components/StatusBadge";
import { useAuth } from "../context/AuthContext";
import { useToast } from "../context/ToastContext";
import adminService from "../services/adminService";
import caseService, { normalizeCaseRecord } from "../services/caseService";
import { extractApiError } from "../services/api";
import { formatRoleLabel } from "../services/roleUtils";
import "../styles/admin.css";

function AdminDashboard() {
  const { user } = useAuth();
  const { showToast } = useToast();

  const [reports, setReports] = useState([]);
  const [officers, setOfficers] = useState([]);
  const [summary, setSummary] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("All");
  const [selectedOfficers, setSelectedOfficers] = useState({});

  const loadDashboard = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [summaryRes, casesRes, officersRes] = await Promise.allSettled([
        adminService.getDashboardSummary(),
        caseService.getAllCases(),
        adminService.getOfficers(),
      ]);

      if (summaryRes.status === "fulfilled" && summaryRes.value) {
        setSummary(summaryRes.value);
      }

      if (casesRes.status === "fulfilled" && casesRes.value) {
        const rawList = Array.isArray(casesRes.value?.content)
          ? casesRes.value.content
          : Array.isArray(casesRes.value)
          ? casesRes.value
          : [];
        setReports(rawList.map(normalizeCaseRecord));
      }

      if (officersRes.status === "fulfilled" && officersRes.value) {
        const rawOfficers = Array.isArray(officersRes.value?.content)
          ? officersRes.value.content
          : Array.isArray(officersRes.value)
          ? officersRes.value
          : [];
        setOfficers(
          rawOfficers.map((off) => ({
            id: off.id,
            name:
              off.name ||
              [off.firstName, off.lastName].filter(Boolean).join(" ") ||
              off.username,
            role: formatRoleLabel(off.role || "SAFEGUARDING_OFFICER"),
            cases: off.cases ?? 0,
          }))
        );
      }
    } catch {
      setError("Failed to load dashboard data. Please check your connection.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadDashboard();
  }, [loadDashboard]);

  const totalReports = summary?.totalReports ?? reports.length;
  const pendingReports =
    summary?.pendingReports ??
    reports.filter((r) =>
      ["OPEN", "UNDER_REVIEW", "PENDING_REVIEW", "SUBMITTED"].includes(r.status)
    ).length;
  const investigatingReports =
    summary?.inProgressReports ??
    reports.filter((r) =>
      ["INVESTIGATION", "UNDER_INVESTIGATION", "PENDING_DECISION"].includes(r.status)
    ).length;
  const resolvedReports =
    summary?.resolvedReports ??
    reports.filter((r) => ["RESOLVED", "CLOSED"].includes(r.status)).length;

  const filteredReports = reports.filter((report) => {
    const matchesSearch =
      report.caseReference.toLowerCase().includes(search.toLowerCase()) ||
      report.title.toLowerCase().includes(search.toLowerCase());
    const matchesStatus =
      statusFilter === "All" || report.status === statusFilter;
    return matchesSearch && matchesStatus;
  });

  const assignOfficer = async (reportId) => {
    const selectedValue = selectedOfficers[reportId];
    if (!selectedValue) return;

    const chosenOfficer = officers.find((o) => String(o.id) === String(selectedValue));
    try {
      await caseService.assignOfficer(reportId, {
        assignedUserId: chosenOfficer?.id || selectedValue,
        assignmentReason: "Assigned from Administrator Dashboard",
      });
      showToast(`Case assigned to ${chosenOfficer?.name || "officer"}.`, "success");
      setSelectedOfficers((prev) => ({ ...prev, [reportId]: "" }));
      await loadDashboard();
    } catch (err) {
      showToast(extractApiError(err, "Failed to assign officer.").message, "error");
    }
  };

  return (
    <div className="admin-layout">
      <AdminSidebar />

      <main className="admin-main">
        <header className="admin-header">
          <div>
            <span className="admin-eyebrow">UEMSSRS ADMINISTRATION</span>
            <h1>Administrator Dashboard</h1>
            <p>Monitor reports, officers and university case activities.</p>
          </div>

          <div className="ui-portal-header-actions">
            <NotificationBell
              audience="ADMIN"
              onSelectNotification={(item) => {
                if (item.caseReference) setSearch(item.caseReference);
              }}
            />
            <div className="admin-header-label">
              <Activity size={17} />
              Administration Workspace
            </div>
          </div>
        </header>

        <NotificationBanner
          audience="ADMIN"
          onSelectNotification={(item) => {
            if (item.caseReference) setSearch(item.caseReference);
          }}
        />

        <div className="admin-notice">
          <AlertTriangle size={20} />
          <div>
            <strong>Administrator overview</strong>
            <p>
              Assign incoming reports to a Safeguarding Officer, Investigation
              Officer, or Ethics Officer and track resolution progress.
            </p>
          </div>
        </div>

        {error && (
          <div className="admin-notice" style={{ background: "#fef2f2", borderColor: "#fca5a5" }}>
            <AlertTriangle size={20} color="#dc2626" />
            <div><p style={{ color: "#dc2626" }}>{error}</p></div>
          </div>
        )}

        <section className="admin-stats-grid">
          <article className="admin-stat-card">
            <div className="admin-stat-icon blue"><FileText size={23} /></div>
            <div><span>Total Reports</span><strong>{totalReports}</strong></div>
          </article>
          <article className="admin-stat-card">
            <div className="admin-stat-icon orange"><Clock size={23} /></div>
            <div><span>Open / Under Review</span><strong>{pendingReports}</strong></div>
          </article>
          <article className="admin-stat-card">
            <div className="admin-stat-icon purple"><ClipboardList size={23} /></div>
            <div><span>In Investigation</span><strong>{investigatingReports}</strong></div>
          </article>
          <article className="admin-stat-card">
            <div className="admin-stat-icon green"><CheckCircle size={23} /></div>
            <div><span>Resolved Reports</span><strong>{resolvedReports}</strong></div>
          </article>
          <article className="admin-stat-card">
            <div className="admin-stat-icon teal"><Users size={23} /></div>
            <div><span>Officer Accounts</span><strong>{officers.length}</strong></div>
          </article>
        </section>

        <section className="admin-panel">
          <div className="admin-panel-header">
            <div>
              <h2>Report and Case Management</h2>
              <p>Review reports and assign them to authorized officers.</p>
            </div>
            <button
              className="admin-reset-button"
              onClick={() => { setSearch(""); setStatusFilter("All"); loadDashboard(); }}
            >
              <RefreshCw size={15} />
              Refresh
            </button>
          </div>

          <div className="admin-filter-row">
            <div className="admin-search">
              <Search size={18} />
              <input
                type="text"
                placeholder="Search by case reference or title..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>
            <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
              <option value="All">All Statuses</option>
              <option value="OPEN">Open</option>
              <option value="UNDER_REVIEW">Under Review</option>
              <option value="INVESTIGATION">Under Investigation</option>
              <option value="PENDING_DECISION">Pending Decision</option>
              <option value="RESOLVED">Resolved</option>
              <option value="CLOSED">Closed</option>
            </select>
          </div>

          {loading ? (
            <div className="admin-empty"><RefreshCw size={24} /><p>Loading cases...</p></div>
          ) : (
            <div className="admin-table-wrapper">
              <table className="admin-table">
                <thead>
                  <tr>
                    <th>Case Reference</th>
                    <th>Report Title</th>
                    <th>Priority</th>
                    <th>Status</th>
                    <th>Assigned Officer</th>
                    <th>Assign Officer</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredReports.map((report) => (
                    <tr key={report.id}>
                      <td>
                        <Link to={`/cases/${report.caseReference}`} style={{ color: "#142b4a", fontWeight: 700 }}>
                          {report.caseReference}
                        </Link>
                      </td>
                      <td>
                        <div>{report.title}</div>
                        <small>{report.categoryName}</small>
                      </td>
                      <td><PriorityBadge priority={report.priority} /></td>
                      <td><StatusBadge status={report.status} /></td>
                      <td>{report.officer}</td>
                      <td>
                        <div className="admin-assignment">
                          <select
                            aria-label={`Select officer for ${report.caseReference}`}
                            value={selectedOfficers[report.id] || ""}
                            onChange={(e) =>
                              setSelectedOfficers((prev) => ({ ...prev, [report.id]: e.target.value }))
                            }
                          >
                            <option value="">Select officer</option>
                            {officers.map((officer) => (
                              <option key={officer.id} value={officer.id}>
                                {officer.name} ({officer.role})
                              </option>
                            ))}
                          </select>
                          <button onClick={() => assignOfficer(report.id)} disabled={!selectedOfficers[report.id]}>
                            Assign
                          </button>
                          <Link
                            to={`/cases/${report.caseReference}`}
                            title={`View ${report.caseReference}`}
                            style={{ display: "inline-flex", alignItems: "center", padding: "6px 8px", borderRadius: 6, border: "1px solid #d5dde7", color: "#17324f" }}
                          >
                            <Eye size={15} />
                          </Link>
                        </div>
                      </td>
                    </tr>
                  ))}
                  {filteredReports.length === 0 && !loading && (
                    <tr><td colSpan="6" className="admin-empty">No matching reports found.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          )}
        </section>

        <section className="admin-panel">
          <div className="admin-panel-header">
            <div>
              <h2>Officer Accounts</h2>
              <p>Active Safeguarding, Investigation, and Ethics Officer accounts.</p>
            </div>
            <UserPlus size={23} color="#269b7c" />
          </div>
          <div className="admin-officer-grid">
            {officers.map((officer) => (
              <article className="admin-officer-card" key={officer.id}>
                <div className="admin-officer-icon"><Users size={22} /></div>
                <div>
                  <strong>{officer.name}</strong>
                  <p>{officer.role}</p>
                  <span>{officer.cases} assigned cases</span>
                </div>
              </article>
            ))}
            {officers.length === 0 && !loading && (
              <p style={{ color: "#64748b", fontSize: 13 }}>No officer accounts found.</p>
            )}
          </div>
        </section>
      </main>
    </div>
  );
}

export default AdminDashboard;
