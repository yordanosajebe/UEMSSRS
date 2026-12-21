import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  AlertCircle,
  CheckCircle,
  Copy,
  EyeOff,
  LockKeyhole,
  Mail,
  Paperclip,
  Printer,
  ShieldCheck,
  Trash2,
  Upload,
  UserCheck,
} from "lucide-react";
import reportService from "../services/reportService";
import { extractApiError } from "../services/api";
import { addSubmittedCase, loadSharedCases } from "../services/demoStore";
import { useNotifications } from "../context/NotificationContext";
import { useToast } from "../context/ToastContext";
import "../styles/report-form.css";

const MAX_FILES = 5;
const MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024;
const ALLOWED_EXTENSIONS = [".pdf", ".jpg", ".jpeg", ".png", ".docx"];
const TODAY_DATE = new Date().toISOString().split("T")[0];

const FALLBACK_CATEGORIES = [
  { id: "Academic Integrity", name: "Academic Integrity" },
  { id: "Harassment and Discrimination", name: "Harassment and Discrimination" },
  { id: "Safeguarding and Welfare", name: "Safeguarding and Welfare" },
  { id: "Financial or Procurement Misconduct", name: "Financial or Procurement Misconduct" },
  { id: "Conflict of Interest", name: "Conflict of Interest" },
  { id: "Health and Safety", name: "Health and Safety" },
  { id: "Other Ethical Concern", name: "Other Ethical Concern" },
];

function formatBytes(bytes) {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

function ReportForm() {
  const { showToast } = useToast();
  const { notifyAdminNewReport } = useNotifications();

  const [categories, setCategories] = useState(FALLBACK_CATEGORIES);
  const [anonymous, setAnonymous] = useState(true);
  const [formData, setFormData] = useState({
    title: "",
    categoryId: "",
    category: "",
    priority: "Medium",
    incidentDate: "",
    location: "",
    description: "",
    name: "",
    email: "",
    notificationEmail: "",
    phone: "",
    reporterRole: "Student",
  });

  const [evidenceFiles, setEvidenceFiles] = useState([]);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");
  const [backendOffline, setBackendOffline] = useState(false);
  const [receipt, setReceipt] = useState(null);

  useEffect(() => {
    let active = true;
    reportService
      .getCategories()
      .then((data) => {
        if (!active || !Array.isArray(data) || data.length === 0) return;
        setCategories(data);
      })
      .catch(() => {
        // Keep fallback categories when backend is offline
      });
    return () => {
      active = false;
    };
  }, []);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setError("");
    if (name === "categoryId") {
      const selected = categories.find((item) => String(item.id) === String(value));
      setFormData((previous) => ({
        ...previous,
        categoryId: value,
        category: selected?.name || value,
      }));
      return;
    }

    setFormData((previous) => ({
      ...previous,
      [name]: value,
    }));
  };

  const handleModeChange = (isAnon) => {
    setAnonymous(isAnon);
    setError("");
  };

  const handleFileChange = (e) => {
    const chosen = Array.from(e.target.files || []);
    if (!chosen.length) return;

    const nextFiles = [...evidenceFiles];
    for (const file of chosen) {
      if (nextFiles.length >= MAX_FILES) {
        showToast(`Maximum ${MAX_FILES} evidence files allowed per report.`, "error");
        break;
      }

      const ext = `.${file.name.split(".").pop()?.toLowerCase() || ""}`;
      if (!ALLOWED_EXTENSIONS.includes(ext)) {
        showToast(`Unsupported file format: ${file.name}`, "error");
        continue;
      }

      if (file.size > MAX_FILE_SIZE_BYTES) {
        showToast(`${file.name} exceeds the 10 MB limit.`, "error");
        continue;
      }

      const duplicate = nextFiles.some(
        (existing) => existing.name === file.name && existing.size === file.size
      );
      if (!duplicate) {
        nextFiles.push(file);
      }
    }

    setEvidenceFiles(nextFiles);
    e.target.value = "";
  };

  const removeFile = (index) => {
    setEvidenceFiles((prev) => prev.filter((_, idx) => idx !== index));
  };

  const buildPayload = () => {
    const payload = {
      title: formData.title.trim(),
      categoryId: formData.categoryId,
      category: formData.category,
      priority: formData.priority,
      incidentDate: formData.incidentDate,
      location: formData.location.trim(),
      description: formData.description.trim(),
      anonymous,
    };

    if (!anonymous) {
      payload.reporter = {
        name: formData.name.trim(),
        email: formData.email.trim(),
        phone: formData.phone.trim(),
        role: formData.reporterRole,
      };
    } else if (formData.notificationEmail.trim()) {
      payload.notificationEmail = formData.notificationEmail.trim();
    }

    return payload;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setBackendOffline(false);

    if (formData.description.trim().length < 20) {
      setError("Please provide at least 20 characters describing the incident.");
      return;
    }

    setSubmitting(true);
    try {
      const payload = buildPayload();
      const response = await reportService.submitPublicReport(
        payload,
        evidenceFiles
      );
      const caseReference =
        response?.caseReference ||
        response?.reference ||
        response?.id ||
        "BDU-2026-NEW";

      addSubmittedCase({
        caseReference: String(caseReference),
        title: payload.title,
        category: payload.category || response?.categoryName,
        priority: payload.priority,
        description: payload.description,
        date: response?.submittedAt || TODAY_DATE,
        location: payload.location,
        anonymous: payload.anonymous,
        reporter: payload.reporter,
      });

      notifyAdminNewReport({
        caseReference: String(caseReference),
        title: payload.title,
        category: payload.category || response?.categoryName,
        priority: payload.priority,
        anonymous,
      });

      setReceipt({
        reportId: response?.id || null,
        caseReference: String(caseReference),
        trackingSecret:
          response?.trackingSecret ||
          response?.secretCode ||
          "CHECK-RECEIPT",
        status: response?.status || "SUBMITTED",
        submittedAt: response?.submittedAt || TODAY_DATE,
        anonymous,
        hasReporterEmail: Boolean(response?.hasReporterEmail),
        recipientEmail: response?.recipientEmail || formData.email || formData.notificationEmail || "",
        emailNotificationNote: response?.emailNotificationNote || "",
        emailDeliveryStatus: response?.emailDeliveryStatus || "",
        smtpConfigured: Boolean(response?.smtpConfigured),
        isDemoPreview: false,
      });

      showToast(
        response?.emailNotificationNote || "Your report was submitted securely.",
        "success"
      );
    } catch (err) {
      if (!err.response) {
        setBackendOffline(true);
        setError(
          "Could not reach the Spring Boot backend at localhost:8080. Start the backend server to submit real reports."
        );
      } else {
        setError(
          extractApiError(
            err,
            "Failed to submit report. Please review your details and try again."
          ).message
        );
      }
    } finally {
      setSubmitting(false);
    }
  };

  const handleDemoSubmit = () => {
    if (!import.meta.env.DEV) return;
    if (formData.description.trim().length < 20) {
      setError("Please provide at least 20 characters describing the incident.");
      return;
    }

    const existingCount = loadSharedCases().length;
    const caseReference = `BDU-2026-${String(existingCount + 1).padStart(3, "0")}`;
    const randomCode = Math.random().toString(36).slice(2, 8).toUpperCase();

    const payload = buildPayload();
    addSubmittedCase({
      caseReference,
      title: payload.title,
      category: payload.category,
      priority: payload.priority,
      description: payload.description,
      date: TODAY_DATE,
      location: payload.location,
      anonymous: payload.anonymous,
      reporter: payload.reporter,
    });

    notifyAdminNewReport({
      caseReference,
      title: formData.title.trim(),
      category: formData.category,
      priority: formData.priority,
      anonymous,
    });

    setReceipt({
      caseReference,
      trackingSecret: `DEMO-${randomCode}`,
      submittedAt: TODAY_DATE,
      anonymous,
      isDemoPreview: true,
    });
    setError("");
    setBackendOffline(false);
    showToast(
      `Demo report ${caseReference} submitted. Admin notification created.`,
      "success"
    );
  };

  const handleCopyCredentials = async () => {
    if (!receipt) return;
    const text = `Case Reference: ${receipt.caseReference}\nTracking Secret: ${receipt.trackingSecret}`;
    try {
      await navigator.clipboard.writeText(text);
      showToast("Tracking credentials copied to clipboard.", "success");
    } catch {
      showToast("Copy failed. Please save the credentials manually.", "error");
    }
  };

  const handleStartNew = () => {
    setReceipt(null);
    setAnonymous(true);
    setFormData({
      title: "",
      categoryId: "",
      category: "",
      priority: "Medium",
      incidentDate: "",
      location: "",
      description: "",
      name: "",
      email: "",
      notificationEmail: "",
      phone: "",
      reporterRole: "Student",
    });
    setEvidenceFiles([]);
    setError("");
  };

  if (receipt) {
    return (
      <div className="report-page">
        <div className="report-receipt-card">
          <div className="report-receipt-badge">
            <CheckCircle size={34} />
          </div>

          <h2>Report Submitted Successfully</h2>
          <p>
            Your {receipt.anonymous ? "anonymous" : "confidential identified"}{" "}
            report has been securely recorded. Save your credentials below to
            track progress or reply to authorized officers.
          </p>

          <div className="report-credentials-grid">
            <div className="report-credential-box">
              <span>Report / Case Reference</span>
              <strong>{receipt.caseReference}</strong>
            </div>
            <div className="report-credential-box">
              <span>Private Tracking Secret</span>
              <strong>{receipt.trackingSecret}</strong>
            </div>
          </div>

          <div className="report-email-status-card">
            <Mail size={19} style={{ flexShrink: 0, marginTop: 2 }} />
            <div>
              <strong>
                Current Status: {String(receipt.status || "SUBMITTED").replace(/_/g, " ")}
              </strong>
              <p>
                {receipt.emailNotificationNote
                  ? receipt.emailNotificationNote
                  : receipt.hasReporterEmail
                    ? `A confirmation email has been sent to ${receipt.recipientEmail}. You will receive further emails whenever your case status changes — from initial review through investigation to resolution.`
                    : "No email address was provided. Use your Case Reference and Private Tracking Secret to check progress anytime on the Track Case page."}
              </p>
              {receipt.hasReporterEmail && (
                <p style={{ marginTop: 8, fontSize: 12, color: "#365273" }}>
                  <strong>Automatic Phone &amp; Email Alerts:</strong> Status update emails (with a one-click link to view your report) are sent automatically to your registered email at every stage — initial review, officer messages, investigation, and resolution — so you do not need to keep checking the portal.
                </p>
              )}
            </div>
          </div>

          <div className="report-receipt-warning">
            <LockKeyhole size={18} style={{ flexShrink: 0, marginTop: 2 }} />
            <span>
              <strong>Important:</strong> For your privacy, your tracking secret
              is shown only once and cannot be recovered if lost. Store both
              credentials in a safe place.
            </span>
          </div>

          <div className="report-receipt-actions">
            <button
              type="button"
              className="ui-btn-primary"
              onClick={handleCopyCredentials}
            >
              <Copy size={16} />
              Copy Credentials
            </button>

            <button
              type="button"
              className="ui-btn-secondary"
              onClick={() => window.print()}
            >
              <Printer size={16} />
              Print Receipt
            </button>

            <Link
              to={`/track-case?ref=${encodeURIComponent(receipt.caseReference)}`}
              className="ui-btn-secondary"
            >
              Track My Case
            </Link>

            <button
              type="button"
              className="ui-btn-secondary"
              onClick={handleStartNew}
            >
              Submit Another Report
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="report-page">
      <div className="report-heading">
        <img
          src="/images/bdu-logo.png"
          alt="Bahir Dar University"
          className="report-heading-logo"
        />
        <h1>Submit a Report</h1>
        <p>Bahir Dar University — Ethics, Misconduct &amp; Safeguarding Reporting System</p>
      </div>

      <div className="report-notice">
        <LockKeyhole size={22} />
        <p>
          Your report contains sensitive information. Choose whether to remain
          completely anonymous or provide confidential contact details restricted
          exclusively to authorized safeguarding officers.
        </p>
      </div>

      <form className="report-form" onSubmit={handleSubmit}>
        <h2>1. Confidentiality Mode</h2>

        <div className="report-mode-grid">
          <button
            type="button"
            className={`report-mode-card ${anonymous ? "active" : ""}`}
            onClick={() => handleModeChange(true)}
          >
            <div className="report-mode-icon">
              <EyeOff size={19} />
            </div>
            <div>
              <strong>Anonymous Report</strong>
              <span>
                No personal identity is collected or sent. Track progress using
                your generated case reference and secret.
              </span>
            </div>
          </button>

          <button
            type="button"
            className={`report-mode-card ${!anonymous ? "active" : ""}`}
            onClick={() => handleModeChange(false)}
          >
            <div className="report-mode-icon">
              <UserCheck size={19} />
            </div>
            <div>
              <strong>Confidential Identified</strong>
              <span>
                Share your contact details securely so authorized safeguarding
                officers can follow up directly.
              </span>
            </div>
          </button>
        </div>

        <h2>2. Incident Information</h2>

        <label htmlFor="report-title">Report Subject / Title</label>
        <input
          id="report-title"
          type="text"
          name="title"
          placeholder="Brief summary title (e.g., Workplace harassment concern)"
          value={formData.title}
          onChange={handleChange}
          maxLength={200}
          required
        />

        <div className="report-form-row">
          <div>
            <label htmlFor="report-category">Incident Category</label>
            <select
              id="report-category"
              name="categoryId"
              value={formData.categoryId}
              onChange={handleChange}
              required
            >
              <option value="">Select incident category</option>
              {categories.map((cat) => (
                <option key={cat.id} value={cat.id}>
                  {cat.name}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label htmlFor="report-priority">Urgency / Priority</label>
            <select
              id="report-priority"
              name="priority"
              value={formData.priority}
              onChange={handleChange}
            >
              <option value="Low">Low — Non-urgent concern</option>
              <option value="Medium">Medium — Standard review</option>
              <option value="High">High — Immediate safeguarding risk</option>
            </select>
          </div>
        </div>

        <div className="report-form-row">
          <div>
            <label htmlFor="report-date">Incident Date</label>
            <input
              id="report-date"
              type="date"
              name="incidentDate"
              max={TODAY_DATE}
              value={formData.incidentDate}
              onChange={handleChange}
              required
            />
          </div>

          <div>
            <label htmlFor="report-location">Incident Location</label>
            <input
              id="report-location"
              type="text"
              name="location"
              placeholder="Campus, building, or office"
              value={formData.location}
              onChange={handleChange}
              maxLength={255}
              required
            />
          </div>
        </div>

        <label htmlFor="report-description">Incident Description</label>
        <textarea
          id="report-description"
          name="description"
          placeholder="Describe what happened, who was involved, and any relevant context..."
          value={formData.description}
          onChange={handleChange}
          rows="6"
          maxLength={5000}
          required
        />
        <span className="report-char-count">
          {formData.description.length} / 5000 characters
        </span>

        {anonymous && (
          <div className="reporter-information">
            <label htmlFor="notification-email">
              Email for Report Status Updates (Optional)
            </label>
            <input
              id="notification-email"
              type="email"
              name="notificationEmail"
              placeholder="Optional: e.g., your-email@bdu.edu.et (used only to send status emails)"
              value={formData.notificationEmail}
              onChange={handleChange}
            />
            <span className="report-field-hint">
              If provided, Bahir Dar University UEMSSRS will send instant confirmation and automatic
              status alerts directly to your phone/email inbox (including a one-click link to view your report) while keeping your name and phone anonymous.
            </span>
          </div>
        )}

        {!anonymous && (
          <div className="reporter-information">
            <h2>3. Confidential Reporter Information</h2>

            <div className="report-form-row">
              <div>
                <label htmlFor="reporter-name">Full Name</label>
                <input
                  id="reporter-name"
                  type="text"
                  name="name"
                  placeholder="Enter your full name"
                  value={formData.name}
                  onChange={handleChange}
                  required
                />
              </div>

              <div>
                <label htmlFor="reporter-role">University Affiliation</label>
                <select
                  id="reporter-role"
                  name="reporterRole"
                  value={formData.reporterRole}
                  onChange={handleChange}
                >
                  <option value="Student">Student</option>
                  <option value="Academic Staff">Academic Staff</option>
                  <option value="Administrative Staff">Administrative Staff</option>
                  <option value="Visitor / Other">Visitor / Other</option>
                </select>
              </div>
            </div>

            <div className="report-form-row">
              <div>
                <label htmlFor="reporter-email">Email Address (Automatic Phone &amp; Inbox Status Updates)</label>
                <input
                  id="reporter-email"
                  type="email"
                  name="email"
                  placeholder="Enter your email (e.g., name@bdu.edu.et)"
                  value={formData.email}
                  onChange={handleChange}
                  required
                />
              </div>

              <div>
                <label htmlFor="reporter-phone">Phone Number (Optional)</label>
                <input
                  id="reporter-phone"
                  type="tel"
                  name="phone"
                  placeholder="Enter your phone number"
                  value={formData.phone}
                  onChange={handleChange}
                />
              </div>
            </div>
          </div>
        )}

        <h2>{anonymous ? "3." : "4."} Secure Evidence Attachments (Optional)</h2>

        <div className="report-upload-box">
          <label htmlFor="evidence-upload" className="report-upload-trigger">
            <Upload size={26} />
            <span>Click to attach supporting documents or images</span>
            <span className="report-upload-hint">
              Accepted: PDF, JPG, PNG, DOCX • Up to {MAX_FILES} files (max 10 MB each)
            </span>
          </label>
          <input
            id="evidence-upload"
            type="file"
            multiple
            accept=".pdf,.jpg,.jpeg,.png,.docx"
            onChange={handleFileChange}
          />
        </div>

        {evidenceFiles.length > 0 && (
          <div className="report-file-list">
            {evidenceFiles.map((file, index) => (
              <div key={`${file.name}-${file.size}`} className="report-file-item">
                <div className="report-file-meta">
                  <Paperclip size={16} />
                  <strong>{file.name}</strong>
                  <span>{formatBytes(file.size)}</span>
                </div>
                <button
                  type="button"
                  className="report-file-remove"
                  onClick={() => removeFile(index)}
                  aria-label={`Remove ${file.name}`}
                >
                  <Trash2 size={16} />
                </button>
              </div>
            ))}
          </div>
        )}

        {error && (
          <div className="report-error-banner" role="alert">
            <AlertCircle size={18} style={{ flexShrink: 0, marginTop: 1 }} />
            <div>
              <span>{error}</span>
            </div>
          </div>
        )}

        <button type="submit" className="submit-report" disabled={submitting}>
          <ShieldCheck size={19} />
          {submitting ? "Encrypting & Submitting Report..." : "Submit Report Securely"}
        </button>
      </form>
    </div>
  );
}

export default ReportForm;
