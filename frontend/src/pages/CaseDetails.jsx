import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import {
  ArrowLeft,
  FileText,
  CalendarDays,
  Tag,
  AlertCircle,
  Clock,
  CheckCircle,
  User,
  Mail,
  MessageSquare,
  Paperclip,
  ShieldCheck,
  Save,
  Activity,
  Download,
  EyeOff,
  FileCheck2,
  MapPin,
  Send,
  Upload,
} from "lucide-react";
import caseService, {
  CASE_STATUSES,
  DECISION_TYPES,
  INVESTIGATION_ACTIVITY_TYPES,
  normalizeCaseRecord,
} from "../services/caseService";
import { extractApiError } from "../services/api";
import { useAuth } from "../context/AuthContext";
import { useToast } from "../context/ToastContext";
import { PriorityBadge, StatusBadge } from "../components/StatusBadge";
import { isAdminUser } from "../services/roleUtils";
import {
  findSharedCase,
  saveSharedCaseDetails,
  toStatusCode,
  updateSharedCaseStatus,
} from "../services/demoStore";
import "../styles/case-details.css";

function formatFileSize(bytesOrLabel) {
  if (!bytesOrLabel) return "Secure file";
  if (typeof bytesOrLabel === "string") return bytesOrLabel;
  if (bytesOrLabel < 1024) return `${bytesOrLabel} B`;
  if (bytesOrLabel < 1024 * 1024) return `${(bytesOrLabel / 1024).toFixed(1)} KB`;
  return `${(bytesOrLabel / (1024 * 1024)).toFixed(2)} MB`;
}

function buildDemoRecord(id) {
  const shared = findSharedCase(id);
  if (!shared) return null;
  const normalized = normalizeCaseRecord({
    ...shared,
    status: toStatusCode(shared.status),
  });
  return {
    normalized,
    evidence: shared.evidence || [],
    activities:
      shared.activities && shared.activities.length > 0
        ? shared.activities
        : [
            {
              id: 1,
              performedByUsername: "System",
              activityType: "CASE_ASSESSMENT",
              description:
                "Case record created and queued for authorized safeguarding review.",
              activityDate: normalized.date,
            },
          ],
    decision: shared.decision || shared.resolution || null,
    statusHistory: shared.statusHistory || [],
    communications: shared.communications || [],
  };
}

function CaseDetails() {
  const { id } = useParams();
  const { user } = useAuth();
  const { showToast } = useToast();

  const isAdmin = isAdminUser(user);
  const backPath = isAdmin ? "/admin/cases" : "/cases";
  const backLabel = isAdmin
    ? "Back to Reports & Cases"
    : "Back to Assigned Cases";

  const [caseRecord, setCaseRecord] = useState(null);
  const [loading, setLoading] = useState(true);
  const [isDemoMode, setIsDemoMode] = useState(false);

  const [caseStatus, setCaseStatus] = useState("OPEN");
  const [selectedStatus, setSelectedStatus] = useState("OPEN");
  const [statusReason, setStatusReason] = useState("");
  const [statusHistory, setStatusHistory] = useState([]);

  const [activityType, setActivityType] = useState("FOLLOW_UP");
  const [notes, setNotes] = useState("");
  const [outcomeNotes, setOutcomeNotes] = useState("");
  const [investigationActivities, setInvestigationActivities] = useState([]);

  const [evidenceList, setEvidenceList] = useState([]);
  const [communications, setCommunications] = useState([]);
  const [emailLogs, setEmailLogs] = useState([]);
  const [commMessage, setCommMessage] = useState("");
  const [commConfidential, setCommConfidential] = useState(true);

  const [decisionForm, setDecisionForm] = useState({
    decisionType: "RESOLVED",
    decisionReference: "",
    rationale: "",
    administrativeNotes: "",
  });
  const [decisionRecord, setDecisionRecord] = useState(null);

  useEffect(() => {
    let active = true;

    async function fetchCase() {
      setLoading(true);
      if (user?.isDemoPreview) {
        const demo = buildDemoRecord(id);
        if (demo) {
          setCaseRecord(demo.normalized);
          setCaseStatus(demo.normalized.status);
          setSelectedStatus(demo.normalized.status);
          setEvidenceList(demo.evidence);
          setInvestigationActivities(demo.activities);
          setDecisionRecord(demo.decision);
          setStatusHistory(demo.statusHistory);
          setCommunications(demo.communications);
          setIsDemoMode(true);
        } else {
          setCaseRecord(null);
        }
        setLoading(false);
        return;
      }

      try {
        const data = await caseService.getCaseById(id);
        if (!active) return;

        const normalized = normalizeCaseRecord(data);
        const normalizedStatus = toStatusCode(normalized.status);
        setCaseRecord(normalized);
        setCaseStatus(normalizedStatus);
        setSelectedStatus(normalizedStatus);
        setEvidenceList(data.evidence || []);
        setInvestigationActivities(data.activities || data.notes || []);
        setDecisionRecord(data.decision || data.resolution || null);
        setStatusHistory(data.statusHistory || []);
        setCommunications(data.communications || []);
        setIsDemoMode(false);

        Promise.allSettled([
          !data.activities
            ? caseService.getActivities(id)
            : Promise.resolve(data.activities),
          !data.evidence
            ? caseService.getEvidence(id)
            : Promise.resolve(data.evidence),
          !data.decisions && !data.decision
            ? caseService.getDecisions(id)
            : Promise.resolve(null),
          !data.statusHistory
            ? caseService.getStatusHistory(id)
            : Promise.resolve(data.statusHistory),
          !data.communications
            ? caseService.getCommunications(id)
            : Promise.resolve(data.communications),
          caseService.getEmailLogs(id).catch(() => []),
        ]).then(([actRes, evRes, decRes, histRes, commRes, emailRes]) => {
          if (!active) return;
          if (actRes.status === "fulfilled" && Array.isArray(actRes.value)) {
            setInvestigationActivities(actRes.value);
          }
          if (evRes.status === "fulfilled" && Array.isArray(evRes.value)) {
            setEvidenceList(evRes.value);
          }
          if (
            decRes.status === "fulfilled" &&
            Array.isArray(decRes.value) &&
            decRes.value.length > 0
          ) {
            setDecisionRecord(decRes.value[0]);
          }
          if (histRes.status === "fulfilled" && Array.isArray(histRes.value)) {
            setStatusHistory(histRes.value);
          }
          if (commRes.status === "fulfilled" && Array.isArray(commRes.value)) {
            setCommunications(commRes.value);
          }
          if (emailRes.status === "fulfilled" && Array.isArray(emailRes.value)) {
            setEmailLogs(emailRes.value);
          }
        });
      } catch (err) {
        if (!active) return;

        const demo = !err.response && import.meta.env.DEV ? buildDemoRecord(id) : null;
        if (demo) {
          setCaseRecord(demo.normalized);
          setCaseStatus(demo.normalized.status);
          setSelectedStatus(demo.normalized.status);
          setEvidenceList(demo.evidence);
          setInvestigationActivities(demo.activities);
          setDecisionRecord(demo.decision);
          setStatusHistory(demo.statusHistory);
          setCommunications(demo.communications);
          setIsDemoMode(true);
        } else {
          setCaseRecord(null);
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    fetchCase();
    return () => {
      active = false;
    };
  }, [id, user?.isDemoPreview]);

  const handleStatusUpdate = async (e) => {
    e.preventDefault();

    if (
      (selectedStatus === "RESOLVED" || selectedStatus === "CLOSED") &&
      !decisionRecord
    ) {
      showToast(
        "Please record a formal Case Decision before marking this case Resolved or Closed.",
        "error"
      );
      return;
    }

    if (isDemoMode) {
      const nextHistory = [
        {
          id: Date.now(),
          previousStatus: caseStatus,
          newStatus: selectedStatus,
          changeReason: statusReason.trim() || "Updated by officer",
          changedAt: new Date().toISOString(),
        },
        ...statusHistory,
      ];
      updateSharedCaseStatus(id, selectedStatus);
      saveSharedCaseDetails(id, {
        status: selectedStatus,
        statusHistory: nextHistory,
      });
      setCaseStatus(selectedStatus);
      setStatusHistory(nextHistory);
      setStatusReason("");
      showToast("Case status updated.", "success");
      return;
    }

    try {
      await caseService.updateStatus(
        id,
        selectedStatus,
        statusReason.trim() || "Status updated via portal"
      );
      setCaseStatus(selectedStatus);
      setStatusReason("");
      Promise.allSettled([
        caseService.getStatusHistory(id),
        caseService.getEmailLogs(id),
      ]).then(([histRes, emailRes]) => {
        if (histRes.status === "fulfilled" && Array.isArray(histRes.value)) {
          setStatusHistory(histRes.value);
        }
        if (emailRes.status === "fulfilled" && Array.isArray(emailRes.value)) {
          setEmailLogs(emailRes.value);
        }
      });
      showToast("Case status updated, logged, and reporter notified via email.", "success");
    } catch (err) {
      showToast(
        extractApiError(err, "Failed to update case status.").message,
        "error"
      );
    }
  };

  const handleAddActivity = async (e) => {
    e.preventDefault();
    if (!notes.trim()) return;

    const payload = {
      activityType,
      description: notes.trim(),
      activityDate: new Date().toISOString(),
      outcomeNotes: outcomeNotes.trim(),
    };

    if (isDemoMode) {
      const nextActivities = [
        {
          id: Date.now(),
          performedByUsername: user?.name || "Safeguarding Officer",
          ...payload,
        },
        ...investigationActivities,
      ];
      saveSharedCaseDetails(id, { activities: nextActivities });
      setInvestigationActivities(nextActivities);
      setNotes("");
      setOutcomeNotes("");
      showToast("Investigation activity recorded.", "success");
      return;
    }

    try {
      const saved = await caseService.recordActivity(id, payload);
      setInvestigationActivities((prev) => [
        saved || {
          id: Date.now(),
          performedByUsername: user?.name || "Officer",
          ...payload,
        },
        ...prev,
      ]);
      setNotes("");
      setOutcomeNotes("");
      showToast("Investigation activity recorded.", "success");
    } catch (err) {
      showToast(
        extractApiError(err, "Failed to record investigation activity.").message,
        "error"
      );
    }
  };

  const handleSaveDecision = async (e) => {
    e.preventDefault();
    if (!decisionForm.rationale.trim()) {
      showToast("Please provide a decision rationale.", "error");
      return;
    }

    const payload = {
      decisionType: decisionForm.decisionType,
      decisionReference: decisionForm.decisionReference.trim(),
      rationale: decisionForm.rationale.trim(),
      administrativeNotes: decisionForm.administrativeNotes.trim(),
    };

    if (isDemoMode) {
      const savedDecision = {
        ...payload,
        decidedAt: new Date().toISOString().split("T")[0],
        decidedByUsername:
          caseRecord?.officer && caseRecord.officer !== "Unassigned"
            ? caseRecord.officer
            : user?.name || "Authorized Officer",
      };
      const nextHistory = [
        {
          id: Date.now(),
          previousStatus: caseStatus,
          newStatus: "RESOLVED",
          changeReason: "Formal decision recorded and case resolved",
          changedAt: new Date().toISOString(),
        },
        ...statusHistory,
      ];
      saveSharedCaseDetails(id, {
        decision: savedDecision,
        status: "RESOLVED",
        statusHistory: nextHistory,
      });
      setDecisionRecord(savedDecision);
      setCaseStatus("RESOLVED");
      setSelectedStatus("RESOLVED");
      setStatusHistory(nextHistory);
      showToast("Decision recorded and case marked Resolved.", "success");
      return;
    }

    try {
      const saved = await caseService.recordDecision(id, payload);
      setDecisionRecord(saved || payload);
      setCaseStatus("RESOLVED");
      setSelectedStatus("RESOLVED");
      Promise.allSettled([
        caseService.getStatusHistory(id),
        caseService.getEmailLogs(id),
      ]).then(([histRes, emailRes]) => {
        if (histRes.status === "fulfilled" && Array.isArray(histRes.value)) {
          setStatusHistory(histRes.value);
        }
        if (emailRes.status === "fulfilled" && Array.isArray(emailRes.value)) {
          setEmailLogs(emailRes.value);
        }
      });
      showToast("Formal decision recorded, audited, and reporter notified via email.", "success");
    } catch (err) {
      showToast(
        extractApiError(err, "Failed to record decision.").message,
        "error"
      );
    }
  };

  const handleUploadEvidence = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    e.target.value = "";

    if (isDemoMode) {
      const nextEvidence = [
        ...evidenceList,
        {
          id: `ev-${Date.now()}`,
          originalFileName: file.name,
          fileSize: file.size,
          uploadedAt: new Date().toISOString().split("T")[0],
        },
      ];
      saveSharedCaseDetails(id, { evidence: nextEvidence });
      setEvidenceList(nextEvidence);
      showToast(`Preview mode: ${file.name} attached locally.`, "info");
      return;
    }

    try {
      const uploaded = await caseService.uploadEvidence(id, file);
      setEvidenceList((prev) => [...prev, uploaded]);
      showToast(`Uploaded ${file.name}.`, "success");
    } catch (err) {
      showToast(
        extractApiError(err, "Unable to upload evidence file.").message,
        "error"
      );
    }
  };

  const handleDownloadEvidence = async (file) => {
    const filename = file.originalFileName || file.name || "evidence";
    if (isDemoMode) {
      showToast(
        `Preview mode: '${filename}' downloads securely via Spring Boot when connected.`,
        "info"
      );
      return;
    }

    try {
      await caseService.downloadEvidence(id, file.id, filename);
      showToast(`Downloaded ${filename}. Access logged.`, "success");
    } catch (err) {
      showToast(
        extractApiError(err, "Unable to download evidence file.").message,
        "error"
      );
    }
  };

  const handleSendCommunication = async (e) => {
    e.preventDefault();
    if (!commMessage.trim()) return;

    if (isDemoMode) {
      const nextCommunications = [
        ...communications,
        {
          id: Date.now(),
          senderUsername: user?.name || "Officer",
          message: commMessage.trim(),
          confidential: commConfidential,
          sentAt: new Date().toISOString(),
        },
      ];
      saveSharedCaseDetails(id, { communications: nextCommunications });
      setCommunications(nextCommunications);
      setCommMessage("");
      showToast("Communication recorded.", "success");
      return;
    }

    try {
      const sent = await caseService.sendCommunication(id, {
        recipientId: caseRecord?.reporterId || null,
        message: commMessage.trim(),
        confidential: commConfidential,
      });
      setCommunications((prev) => [...prev, sent]);
      setCommMessage("");
      showToast("Communication sent.", "success");
    } catch (err) {
      showToast(
        extractApiError(err, "Failed to send communication.").message,
        "error"
      );
    }
  };

  if (loading) {
    return (
      <div className="ui-guard-screen">
        <div className="ui-guard-card">
          <div className="ui-spinner" />
          <p>Loading confidential case record...</p>
        </div>
      </div>
    );
  }

  if (!caseRecord) {
    return (
      <div className="case-details-page">
        <div className="case-not-found">
          <AlertCircle size={42} />
          <h1>Case Not Found</h1>
          <p>
            The requested case could not be found or you do not have authorization
            to view it.
          </p>
          <Link to={backPath} className="case-back-button">
            <ArrowLeft size={17} />
            {backLabel}
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="case-details-page">
      <div className="case-details-container">
        <Link to={backPath} className="case-back-link">
          <ArrowLeft size={18} />
          {backLabel}
        </Link>

        <div className="case-details-header">
          <div>
            <span className="case-details-eyebrow">UEMSSRS CASE MANAGEMENT</span>
            <h1>Case Details</h1>
            <p>
              Review report details, evidence, investigation activities, and
              record the formal resolution.
            </p>
          </div>

          <div className="case-reference-card">
            <span>Case Reference</span>
            <strong>{caseRecord.caseReference || id}</strong>
          </div>
        </div>

        <div className="case-details-grid">
          <main className="case-details-main">
            {/* Report Information */}
            <section className="case-panel">
              <div className="case-panel-heading">
                <FileText size={21} />
                <h2>Case & Report Information</h2>
              </div>

              <h3 className="case-report-title">{caseRecord.title}</h3>

              <div className="case-information-grid">
                <div className="case-information-item">
                  <Tag size={18} />
                  <div>
                    <span>Category</span>
                    <strong>{caseRecord.categoryName}</strong>
                  </div>
                </div>

                <div className="case-information-item">
                  <CalendarDays size={18} />
                  <div>
                    <span>Created Date</span>
                    <strong>{caseRecord.date || "-"}</strong>
                  </div>
                </div>

                <div className="case-information-item">
                  <AlertCircle size={18} />
                  <div>
                    <span>Priority</span>
                    <PriorityBadge priority={caseRecord.priority} />
                  </div>
                </div>

                <div className="case-information-item">
                  <Activity size={18} />
                  <div>
                    <span>Current Status</span>
                    <StatusBadge status={caseStatus} />
                  </div>
                </div>

                {caseRecord.location && (
                  <div className="case-information-item">
                    <MapPin size={18} />
                    <div>
                      <span>Location</span>
                      <strong>{caseRecord.location}</strong>
                    </div>
                  </div>
                )}

                <div className="case-information-item">
                  <User size={18} />
                  <div>
                    <span>Assigned Officer</span>
                    <strong>{caseRecord.officer || "Unassigned"}</strong>
                  </div>
                </div>
              </div>

              {caseRecord.anonymous ? (
                <div className="case-privacy-banner case-privacy-banner--anonymous">
                  <EyeOff size={18} style={{ flexShrink: 0 }} />
                  <span>
                    <strong>Anonymous Report:</strong> Reporter identity was not
                    collected and is protected by system privacy safeguards.
                  </span>
                </div>
              ) : (
                <div className="case-privacy-banner case-privacy-banner--identified">
                  <ShieldCheck size={18} style={{ flexShrink: 0 }} />
                  <span>
                    <strong>Confidential Identified Report:</strong> Reporter
                    contact information is restricted to authorized safeguarding
                    personnel.
                  </span>
                </div>
              )}

              {!caseRecord.anonymous && caseRecord.reporter && (
                <div className="case-reporter-grid">
                  <div>
                    <span>Reporter Name</span>
                    <strong>{caseRecord.reporter.name}</strong>
                  </div>
                  <div>
                    <span>Affiliation</span>
                    <strong>{caseRecord.reporter.role || "University Member"}</strong>
                  </div>
                  <div>
                    <span>Email Address</span>
                    <strong>{caseRecord.reporter.email}</strong>
                  </div>
                  <div>
                    <span>Phone</span>
                    <strong>{caseRecord.reporter.phone || "Not provided"}</strong>
                  </div>
                </div>
              )}

              <div className="case-description">
                <h3>Case Summary</h3>
                <p>{caseRecord.summary || caseRecord.description}</p>
              </div>
            </section>

            {/* Evidence Attachments */}
            <section className="case-panel">
              <div
                className="case-panel-heading"
                style={{ justifyContent: "space-between", flexWrap: "wrap" }}
              >
                <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
                  <Paperclip size={21} />
                  <h2>Evidence & Attachments</h2>
                </div>

                <label className="ui-btn-secondary" style={{ cursor: "pointer" }}>
                  <Upload size={15} />
                  Attach Evidence
                  <input
                    type="file"
                    style={{ display: "none" }}
                    onChange={handleUploadEvidence}
                  />
                </label>
              </div>

              {evidenceList.length > 0 ? (
                <div className="case-evidence-list">
                  {evidenceList.map((file) => {
                    const name = file.originalFileName || file.name;
                    return (
                      <div key={file.id} className="case-evidence-item">
                        <div className="case-evidence-meta">
                          <Paperclip size={18} />
                          <div>
                            <strong>{name}</strong>
                            <span>
                              {formatFileSize(file.fileSize || file.size)} • Uploaded{" "}
                              {file.uploadedAt
                                ? new Date(file.uploadedAt).toLocaleDateString()
                                : caseRecord.date}
                            </span>
                          </div>
                        </div>

                        <button
                          type="button"
                          className="ui-btn-secondary"
                          onClick={() => handleDownloadEvidence(file)}
                        >
                          <Download size={15} />
                          Secure Download
                        </button>
                      </div>
                    );
                  })}
                </div>
              ) : (
                <p style={{ color: "#64748b", fontSize: 13 }}>
                  No evidence attachments were uploaded with this case.
                </p>
              )}
            </section>

            {/* Investigation Activities */}
            <section className="case-panel">
              <div className="case-panel-heading">
                <MessageSquare size={21} />
                <h2>Investigation Activities & Notes</h2>
              </div>

              <form onSubmit={handleAddActivity} className="case-note-form">
                <label htmlFor="activity-type">Activity Type</label>
                <select
                  id="activity-type"
                  value={activityType}
                  onChange={(e) => setActivityType(e.target.value)}
                  style={{
                    padding: "10px 12px",
                    borderRadius: 8,
                    border: "1px solid #d5dde7",
                    marginBottom: 10,
                  }}
                >
                  {INVESTIGATION_ACTIVITY_TYPES.map((t) => (
                    <option key={t.value} value={t.value}>
                      {t.label}
                    </option>
                  ))}
                </select>

                <label htmlFor="investigation-note">Activity Description</label>
                <textarea
                  id="investigation-note"
                  rows="4"
                  placeholder="Record interview summaries, evidence findings, or next steps..."
                  value={notes}
                  onChange={(e) => setNotes(e.target.value)}
                  maxLength={3000}
                  required
                />

                <label htmlFor="outcome-notes">Outcome Notes (Optional)</label>
                <input
                  id="outcome-notes"
                  type="text"
                  placeholder="Brief outcome or follow-up action..."
                  value={outcomeNotes}
                  onChange={(e) => setOutcomeNotes(e.target.value)}
                  maxLength={2000}
                  style={{
                    padding: "10px 12px",
                    borderRadius: 8,
                    border: "1px solid #d5dde7",
                    marginBottom: 12,
                  }}
                />

                <button type="submit" className="case-primary-button">
                  <Save size={17} />
                  Record Activity
                </button>
              </form>

              <div className="case-note-list">
                {investigationActivities.map((act) => (
                  <article className="case-note-item" key={act.id}>
                    <div className="case-note-icon">
                      <User size={17} />
                    </div>

                    <div>
                      <strong>
                        {act.performedByUsername || act.author || "Officer"}
                        {act.activityType
                          ? ` • ${act.activityType.replace(/_/g, " ")}`
                          : ""}
                      </strong>
                      <span>
                        {act.activityDate || act.date
                          ? new Date(act.activityDate || act.date).toLocaleString()
                          : ""}
                      </span>
                      <p>{act.description || act.text}</p>
                      {act.outcomeNotes && (
                        <p style={{ color: "#475569", marginTop: 4 }}>
                          <strong>Outcome:</strong> {act.outcomeNotes}
                        </p>
                      )}
                    </div>
                  </article>
                ))}
              </div>
            </section>

            {/* Confidential Case Communications */}
            <section className="case-panel">
              <div className="case-panel-heading">
                <Send size={21} />
                <h2>Case Communications</h2>
              </div>

              <div className="case-note-list" style={{ marginBottom: 16 }}>
                {communications.length === 0 ? (
                  <p style={{ color: "#64748b", fontSize: 13 }}>
                    No communications logged for this case yet.
                  </p>
                ) : (
                  communications.map((msg) => (
                    <article className="case-note-item" key={msg.id}>
                      <div className="case-note-icon">
                        <MessageSquare size={17} />
                      </div>
                      <div>
                        <strong>
                          {msg.senderUsername || "Authorized Staff"}
                          {msg.confidential ? " (Confidential)" : ""}
                        </strong>
                        <span>
                          {msg.sentAt
                            ? new Date(msg.sentAt).toLocaleString()
                            : ""}
                        </span>
                        <p>{msg.message}</p>
                      </div>
                    </article>
                  ))
                )}
              </div>

              <form onSubmit={handleSendCommunication} className="case-note-form">
                <label htmlFor="comm-message">Send Case Message</label>
                <textarea
                  id="comm-message"
                  rows="3"
                  placeholder="Write a confidential case update or information request..."
                  value={commMessage}
                  onChange={(e) => setCommMessage(e.target.value)}
                  maxLength={3000}
                  required
                />
                <label
                  style={{
                    display: "inline-flex",
                    alignItems: "center",
                    gap: 8,
                    marginBottom: 10,
                    fontSize: 13,
                  }}
                >
                  <input
                    type="checkbox"
                    checked={commConfidential}
                    onChange={(e) => setCommConfidential(e.target.checked)}
                  />
                  Mark communication as confidential
                </label>
                <button type="submit" className="case-primary-button">
                  <Send size={17} />
                  Send Communication
                </button>
              </form>
            </section>

            {/* Formal Decision Record */}
            <section className="case-panel">
              <div className="case-panel-heading">
                <FileCheck2 size={21} />
                <h2>Formal Decision & Resolution</h2>
              </div>

              {decisionRecord ? (
                <div className="case-resolution-summary">
                  <strong>
                    Decision:{" "}
                    {String(
                      decisionRecord.decisionType ||
                        decisionRecord.outcome ||
                        "RESOLVED"
                    ).replace(/_/g, " ")}{" "}
                    • Recorded on{" "}
                    {decisionRecord.decidedAt ||
                      decisionRecord.resolvedAt ||
                      "-"}
                  </strong>
                  {decisionRecord.decisionReference && (
                    <p>
                      <strong>Reference:</strong>{" "}
                      {decisionRecord.decisionReference}
                    </p>
                  )}
                  <p>
                    <strong>Rationale:</strong>{" "}
                    {decisionRecord.rationale || decisionRecord.summary}
                  </p>
                  {(decisionRecord.administrativeNotes ||
                    decisionRecord.actionTaken) && (
                    <p>
                      <strong>Administrative Notes:</strong>{" "}
                      {decisionRecord.administrativeNotes ||
                        decisionRecord.actionTaken}
                    </p>
                  )}
                  {(decisionRecord.decidedByUsername ||
                    decisionRecord.resolvedBy) && (
                    <p>
                      <strong>Decided By:</strong>{" "}
                      {decisionRecord.decidedByUsername ||
                        decisionRecord.resolvedBy}
                    </p>
                  )}
                </div>
              ) : (
                <form
                  onSubmit={handleSaveDecision}
                  className="case-resolution-form"
                >
                  <div>
                    <label htmlFor="decision-type">Decision Type</label>
                    <select
                      id="decision-type"
                      value={decisionForm.decisionType}
                      onChange={(e) =>
                        setDecisionForm((prev) => ({
                          ...prev,
                          decisionType: e.target.value,
                        }))
                      }
                    >
                      {DECISION_TYPES.map((dt) => (
                        <option key={dt.value} value={dt.value}>
                          {dt.label}
                        </option>
                      ))}
                    </select>
                  </div>

                  <div>
                    <label htmlFor="decision-reference">
                      Decision Reference (Optional)
                    </label>
                    <input
                      id="decision-reference"
                      type="text"
                      placeholder="e.g., DEC-2026-001"
                      maxLength={100}
                      value={decisionForm.decisionReference}
                      onChange={(e) =>
                        setDecisionForm((prev) => ({
                          ...prev,
                          decisionReference: e.target.value,
                        }))
                      }
                    />
                  </div>

                  <div>
                    <label htmlFor="decision-rationale">
                      Decision Rationale
                    </label>
                    <textarea
                      id="decision-rationale"
                      rows="4"
                      placeholder="Document investigation findings and closure justification..."
                      maxLength={5000}
                      value={decisionForm.rationale}
                      onChange={(e) =>
                        setDecisionForm((prev) => ({
                          ...prev,
                          rationale: e.target.value,
                        }))
                      }
                      required
                    />
                  </div>

                  <div>
                    <label htmlFor="decision-notes">
                      Administrative Notes (Optional)
                    </label>
                    <textarea
                      id="decision-notes"
                      rows="2"
                      placeholder="Follow-up or safeguarding measures..."
                      maxLength={3000}
                      value={decisionForm.administrativeNotes}
                      onChange={(e) =>
                        setDecisionForm((prev) => ({
                          ...prev,
                          administrativeNotes: e.target.value,
                        }))
                      }
                    />
                  </div>

                  <button type="submit" className="case-primary-button">
                    <CheckCircle size={17} />
                    Record Decision & Resolve Case
                  </button>
                </form>
              )}
            </section>
          </main>

          <aside className="case-details-sidebar">
            <section className="case-panel">
              <div className="case-panel-heading">
                <Activity size={20} />
                <h2>Update Case Status</h2>
              </div>

              <form onSubmit={handleStatusUpdate} className="case-status-form">
                <label htmlFor="case-status">Case Status</label>

                <select
                  id="case-status"
                  value={selectedStatus}
                  onChange={(e) => setSelectedStatus(e.target.value)}
                >
                  {CASE_STATUSES.map((statusCode) => (
                    <option key={statusCode} value={statusCode}>
                      {statusCode.replace(/_/g, " ")}
                    </option>
                  ))}
                </select>

                <label htmlFor="status-reason" style={{ marginTop: 10 }}>
                  Change Reason
                </label>
                <input
                  id="status-reason"
                  type="text"
                  placeholder="Reason for status update..."
                  value={statusReason}
                  onChange={(e) => setStatusReason(e.target.value)}
                  maxLength={1000}
                  style={{
                    width: "100%",
                    padding: "10px 12px",
                    borderRadius: 8,
                    border: "1px solid #d5dde7",
                    marginBottom: 12,
                  }}
                />

                <button type="submit" className="case-primary-button">
                  <Save size={17} />
                  Update Status
                </button>
              </form>
            </section>

            <section className="case-panel">
              <div className="case-panel-heading">
                <Clock size={20} />
                <h2>Case History</h2>
              </div>

              <div className="case-history-item">
                <span className="case-history-dot" />
                <div>
                  <strong>Case Created</strong>
                  <p>{caseRecord.date || "-"}</p>
                </div>
              </div>

              <div className="case-history-item">
                <span className="case-history-dot" />
                <div>
                  <strong>Assigned Officer</strong>
                  <p>{caseRecord.officer || "Unassigned"}</p>
                </div>
              </div>

              {statusHistory.map((entry) => (
                <div className="case-history-item" key={entry.id}>
                  <span className="case-history-dot" />
                  <div>
                    <strong>{String(entry.newStatus).replace(/_/g, " ")}</strong>
                    <p>{entry.changeReason || "Status changed"}</p>
                  </div>
                </div>
              ))}

              <div className="case-history-item">
                <span className="case-history-dot active" />
                <div>
                  <strong>{String(caseStatus).replace(/_/g, " ")}</strong>
                  <p>
                    {isDemoMode ? "Preview status" : "Current recorded status"}
                  </p>
                </div>
              </div>
            </section>

            {!isDemoMode && (
              <section className="case-panel">
                <div className="case-panel-heading">
                  <Mail size={20} />
                  <h2>Reporter Email Updates</h2>
                </div>
                {emailLogs.length > 0 ? (
                  <div className="case-email-log-list">
                    {emailLogs.map((log) => (
                      <div className="case-email-log-item" key={log.id}>
                        <strong>
                          {String(log.reportStatus || "UPDATE").replace(/_/g, " ")}
                        </strong>
                        <span>
                          {log.deliveryStatus} •{" "}
                          {log.sentAt ? new Date(log.sentAt).toLocaleString() : ""}
                        </span>
                      </div>
                    ))}
                  </div>
                ) : (
                  <p style={{ color: "#64748b", fontSize: 13 }}>
                    No reporter email notifications dispatched yet for this case.
                  </p>
                )}
              </section>
            )}

            <div className="case-confidential-notice">
              <ShieldCheck size={22} />
              <strong>Confidential Case</strong>
              <p>
                All views, status updates, and evidence downloads are restricted
                to authorized personnel and recorded in the system audit log.
              </p>
            </div>
          </aside>
        </div>

        {isDemoMode && (
          <p className="case-demo-warning">
            Preview mode: Spring Boot backend is not reachable, so changes made
            here are saved locally in this browser session.
          </p>
        )}
      </div>
    </div>
  );
}

export default CaseDetails;
