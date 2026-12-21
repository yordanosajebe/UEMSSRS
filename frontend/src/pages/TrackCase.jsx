import { useCallback, useState } from "react";
import { useSearchParams } from "react-router-dom";
import {
  Search,
  ShieldCheck,
  Clock,
  CheckCircle,
  AlertCircle,
  LockKeyhole,
  ArrowRight,
  RefreshCw,
  Eye,
  EyeOff,
  Mail,
  MessageSquare,
  Send,
  KeyRound,
  Smartphone,
} from "lucide-react";
import reportService from "../services/reportService";
import { extractApiError } from "../services/api";
import { useToast } from "../context/ToastContext";
import "../styles/track-case.css";

function getStatusLabel(status) {
  const statuses = {
    OPEN: "Open",
    SUBMITTED: "Submitted",
    PENDING_REVIEW: "Pending Review",
    UNDER_REVIEW: "Under Review",
    INVESTIGATION: "Under Investigation",
    UNDER_INVESTIGATION: "Under Investigation",
    PENDING_DECISION: "Pending Decision",
    RESOLVED: "Resolved",
    CLOSED: "Closed",
    REFERRED: "Referred",
  };
  return statuses[status] || status || "Status Unavailable";
}

function TrackCase() {
  const { showToast } = useToast();
  const [searchParams] = useSearchParams();

  const initialToken = searchParams.get("token") || "";
  const initialMode = searchParams.get("mode") === "email" || initialToken ? "email" : "credentials";
  const initialRef = searchParams.get("ref") || "";
  const initialEmail = searchParams.get("email") || "";

  const [trackMode, setTrackMode] = useState(initialMode);
  const [caseReference, setCaseReference] = useState(initialRef);
  const [trackingSecret, setTrackingSecret] = useState("");
  const [accessToken, setAccessToken] = useState("");
  const [showSecret, setShowSecret] = useState(false);

  // Registered-email OTP state
  const [registeredCaseReference, setRegisteredCaseReference] = useState(initialRef);
  const [registeredEmail, setRegisteredEmail] = useState(initialEmail);
  const [verificationCode, setVerificationCode] = useState("");
  const [codeSentInfo, setCodeSentInfo] = useState(null);
  const [emailSessionToken, setEmailSessionToken] = useState("");
  const [requestingCode, setRequestingCode] = useState(false);
  const [verifyingCode, setVerifyingCode] = useState(false);

  const [caseData, setCaseData] = useState(null);
  const [followUpText, setFollowUpText] = useState("");
  const [sendingReply, setSendingReply] = useState(false);
  const [resendingEmail, setResendingEmail] = useState(false);

  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const hydrateCaseData = useCallback((response) => {
    setCaseData({
      ...response,
      progress: Array.isArray(response.progress) ? response.progress : [],
      messages: response.messages || [],
    });
  }, []);

  const handleModeSwitch = (nextMode) => {
    setTrackMode(nextMode);
    setError("");
  };

  const handleSearch = async (e) => {
    e.preventDefault();
    setError("");
    setCaseData(null);

    if (!caseReference.trim() || !trackingSecret.trim()) {
      setError("Please enter both your case reference and tracking secret.");
      return;
    }

    setAccessToken("");
    setLoading(true);
    try {
      const response = await reportService.trackCase(caseReference, trackingSecret);
      hydrateCaseData(response);
    } catch (err) {
      if (!err.response) {
        setError(
          "Could not reach the Spring Boot server. Please verify the backend is running."
        );
      } else {
        setError(
          extractApiError(
            err,
            "We could not verify your tracking information. Please check your details."
          ).message
        );
      }
    } finally {
      setLoading(false);
    }
  };

  const handleRequestEmailCode = async (e) => {
    e.preventDefault();
    setError("");
    setCaseData(null);

    if (!registeredCaseReference.trim() || !registeredEmail.trim() || !registeredEmail.includes("@")) {
      setError("Enter the report reference and the email address provided with that report.");
      return;
    }

    setRequestingCode(true);
    try {
      const res = await reportService.requestEmailVerificationCode(registeredCaseReference, registeredEmail);
      setCodeSentInfo(res);
      showToast(
        res?.message || "Verification code sent to your registered email.",
        res?.sent ? "success" : "info"
      );
    } catch (err) {
      if (!err.response) {
        setError(
          "Could not reach the Spring Boot server. Please verify the backend is running."
        );
      } else {
        setError(
          extractApiError(
            err,
            "Unable to send verification code for that email address."
          ).message
        );
      }
    } finally {
      setRequestingCode(false);
    }
  };

  const handleVerifyEmailCode = async (e) => {
    e.preventDefault();
    setError("");

    if (!verificationCode.trim()) {
      setError("Please enter the 6-digit code sent to your email.");
      return;
    }

    setVerifyingCode(true);
    try {
      const res = await reportService.verifyEmailCode(
        registeredCaseReference,
        registeredEmail,
        verificationCode
      );
      const token = res?.emailSessionToken || "";
      const report = res?.report;
      setEmailSessionToken(token);
      if (report) {
        setCaseReference(report.caseReference);
        hydrateCaseData(report);
      }
      showToast("Email verified. The report progress is now available.", "success");
    } catch (err) {
      setError(
        extractApiError(
          err,
          "Invalid or expired verification code. Please check your inbox and try again."
        ).message
      );
    } finally {
      setVerifyingCode(false);
    }
  };

  const getActiveAuthOptions = () => ({
    accessToken,
    emailSessionToken,
  });

  const handleSendFollowUp = async (e) => {
    e.preventDefault();
    if (!followUpText.trim() || !caseData) return;

    const activeRef = caseData.caseReference || caseReference;
    setSendingReply(true);
    try {
      const updated = await reportService.sendFollowUpMessage(
        activeRef,
        trackingSecret,
        followUpText,
        getActiveAuthOptions()
      );
      setCaseData((prev) => ({
        ...prev,
        messages: updated?.messages || [
          ...(prev.messages || []),
          {
            id: Date.now(),
            sender: "Reporter (You)",
            date: new Date().toISOString().split("T")[0],
            text: followUpText.trim(),
          },
        ],
      }));
      setFollowUpText("");
      showToast("Follow-up message sent securely.", "success");
    } catch (err) {
      showToast(
        extractApiError(err, "Failed to send follow-up message.").message,
        "error"
      );
    } finally {
      setSendingReply(false);
    }
  };

  const handleResendStatusEmail = async () => {
    if (!caseData) return;
    const activeRef = caseData.caseReference || caseReference;
    setResendingEmail(true);
    try {
      const res = await reportService.resendStatusEmail(
        activeRef,
        trackingSecret,
        getActiveAuthOptions()
      );
      showToast(
        res?.message || "Latest report status emailed to your address.",
        "success"
      );
      setCaseData((prev) => ({
        ...prev,
        lastEmailSentAt: new Date().toISOString(),
        lastEmailDeliveryStatus: res?.deliveryStatus || prev?.lastEmailDeliveryStatus,
      }));
    } catch (err) {
      showToast(
        extractApiError(err, "Unable to send status email.").message,
        "error"
      );
    } finally {
      setResendingEmail(false);
    }
  };

  const handleReset = () => {
    setCaseReference("");
    setRegisteredCaseReference("");
    setRegisteredEmail("");
    setTrackingSecret("");
    setAccessToken("");
    setCodeSentInfo(null);
    setVerificationCode("");
    setEmailSessionToken("");
    setCaseData(null);
    setFollowUpText("");
    setError("");
  };

  return (
    <div className="track-page">
      <section className="track-heading">
        <img
          src="/images/bdu-logo.png"
          alt="Bahir Dar University"
          className="track-bdu-logo"
        />

        <h1>Track Your Report</h1>

        <p>
          Bahir Dar University — University Ethics, Misconduct and Safeguarding
          Reporting System.
        </p>
      </section>

      <div className="track-notice">
        <Smartphone size={23} />

        <div>
          <strong>Confidential Email Verification</strong>

          <p>
            No reporter account is required. Verify access with the report
            reference and contact email to view approved progress updates.
            Status notifications can be sent after the contact email is verified.
          </p>
        </div>
      </div>

      <section className="track-search-card">
        <div className="track-tabs" role="tablist" aria-label="Tracking methods">
          <button
            type="button"
            role="tab"
            aria-selected={trackMode === "credentials"}
            className={`track-tab ${trackMode === "credentials" ? "active" : ""}`}
            onClick={() => handleModeSwitch("credentials")}
          >
            <KeyRound size={16} />
            Reference &amp; Secret
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={trackMode === "email"}
            className={`track-tab ${trackMode === "email" ? "active" : ""}`}
            onClick={() => handleModeSwitch("email")}
          >
            <Mail size={16} />
            Registered Email
          </button>
        </div>

        {trackMode === "credentials" ? (
          <>
            <div className="track-card-heading">
              <Search size={24} />
              <div>
                <h2>Find Your Case</h2>
                <p>
                  Enter the tracking credentials provided when your report was
                  submitted, or open the direct link sent to your email.
                </p>
              </div>
            </div>

            <form onSubmit={handleSearch}>
              <div className="track-form-group">
                <label htmlFor="caseReference">Case Reference Number</label>
                <input
                  id="caseReference"
                  type="text"
                  placeholder="Example: BDU-2026-001"
                  value={caseReference}
                  onChange={(e) => setCaseReference(e.target.value)}
                  autoComplete="off"
                  required
                />
              </div>

              <div className="track-form-group">
                <label htmlFor="trackingSecret">Private Tracking Secret</label>
                <div className="track-secret-wrapper">
                  <input
                    id="trackingSecret"
                    type={showSecret ? "text" : "password"}
                    placeholder="Enter your private tracking secret"
                    value={trackingSecret}
                    onChange={(e) => setTrackingSecret(e.target.value)}
                    autoComplete="off"
                    required
                  />
                  <button
                    type="button"
                    className="track-secret-toggle"
                    onClick={() => setShowSecret((prev) => !prev)}
                    aria-label={showSecret ? "Hide secret" : "Show secret"}
                  >
                    {showSecret ? <EyeOff size={18} /> : <Eye size={18} />}
                  </button>
                </div>
              </div>

              {error && (
                <div className="track-error" role="alert">
                  <AlertCircle size={19} />
                  <span>{error}</span>
                </div>
              )}

              <div className="track-buttons">
                <button type="submit" className="track-submit" disabled={loading}>
                  {loading ? (
                    <>
                      <RefreshCw size={18} />
                      Searching...
                    </>
                  ) : (
                    <>
                      <Search size={18} />
                      Track My Case
                    </>
                  )}
                </button>
                <button type="button" className="track-reset" onClick={handleReset}>
                  Clear
                </button>
              </div>
            </form>
          </>
        ) : (
          <>
            <div className="track-card-heading">
              <Mail size={24} />
              <div>
                <h2>Verify Your Confidential Report</h2>
                <p>
                  Enter the report reference and contact email provided with that report.
                  If they match, we will send a one-time code to verify access.
                </p>
              </div>
            </div>

            <form onSubmit={handleRequestEmailCode}>
              <div className="track-form-group">
                <label htmlFor="registeredCaseReference">Report Reference Number</label>
                <input
                  id="registeredCaseReference"
                  type="text"
                  autoComplete="off"
                  placeholder="Enter your report reference"
                  value={registeredCaseReference}
                  onChange={(e) => {
                    setRegisteredCaseReference(e.target.value);
                    setError("");
                  }}
                  required
                />
              </div>
              <div className="track-form-group">
                <label htmlFor="registeredEmail">Contact Email Address</label>
                <input
                  id="registeredEmail"
                  type="email"
                  placeholder="Enter the email provided with your report"
                  value={registeredEmail}
                  onChange={(e) => {
                    setRegisteredEmail(e.target.value);
                    setError("");
                  }}
                  required
                />
              </div>

              <div className="track-buttons" style={{ marginTop: 12 }}>
                <button
                  type="submit"
                  className="track-submit"
                  disabled={requestingCode}
                >
                  {requestingCode ? (
                    <>
                      <RefreshCw size={18} />
                      Sending Code...
                    </>
                  ) : (
                    <>
                      <Mail size={18} />
                      {codeSentInfo ? "Request Another Code" : "Request Verification Code"}
                    </>
                  )}
                </button>
                <button type="button" className="track-reset" onClick={handleReset}>
                  Clear
                </button>
              </div>
            </form>

            {codeSentInfo && (
              <form
                onSubmit={handleVerifyEmailCode}
                className="track-otp-box"
              >
                <div className="track-otp-notice">
                  <CheckCircle size={18} />
                  <span>{codeSentInfo.message}</span>
                </div>

                <div className="track-form-group" style={{ marginTop: 14 }}>
                  <label htmlFor="verificationCode">6-Digit Verification Code</label>
                  <input
                    id="verificationCode"
                    type="text"
                    inputMode="numeric"
                    maxLength={6}
                    placeholder="Enter 6-digit code from your email"
                    value={verificationCode}
                    onChange={(e) => setVerificationCode(e.target.value)}
                    required
                  />
                </div>

                <button
                  type="submit"
                  className="track-submit"
                  style={{ width: "100%" }}
                  disabled={verifyingCode}
                >
                  {verifyingCode ? (
                    <>
                      <RefreshCw size={18} />
                      Verifying...
                    </>
                  ) : (
                    <>
                      <ShieldCheck size={18} />
                      Verify &amp; View Report Progress
                    </>
                  )}
                </button>
              </form>
            )}

            {error && (
              <div className="track-error" role="alert" style={{ marginTop: 16 }}>
                <AlertCircle size={19} />
                <span>{error}</span>
              </div>
            )}

          </>
        )}
      </section>

      {caseData && (
        <section className="track-result">
          <div className="result-heading">
            <div>
              <h2>Case Tracking Result</h2>
              <p>
                {accessToken
                  ? "Opened directly via your secure email status notification link."
                  : emailSessionToken
                    ? "Verified via your registered email address."
                    : "Your case information has been verified."}
              </p>
            </div>

            <CheckCircle size={32} color="#269c78" />
          </div>

          <div className="case-information">
            <div>
              <span>Case Reference</span>
              <strong>{caseData.caseReference}</strong>
            </div>

            <div>
              <span>Submission Date</span>
              <strong>{caseData.submittedAt}</strong>
            </div>

            <div>
              <span>Last Updated</span>
              <strong>{caseData.lastUpdated}</strong>
            </div>

            <div>
              <span>Current Status</span>
              <strong className="case-status">
                {getStatusLabel(caseData.status)}
              </strong>
            </div>
          </div>

          {caseData.publicMessage && (
            <div className="case-public-message">
              <ShieldCheck size={23} />
              <div>
                <strong>Investigation Update</strong>
                <p>{caseData.publicMessage}</p>
              </div>
            </div>
          )}

          {caseData.hasReporterEmail && (
            <div className="track-email-bar">
              <div className="track-email-bar-info">
                <Mail size={18} />
                <div>
                  <strong>
                    Automatic Email Updates Active
                    {caseData.registeredEmailMasked
                      ? ` (${caseData.registeredEmailMasked})`
                      : ""}
                  </strong>
                  <span>
                    {caseData.lastEmailSentAt
                      ? `Last notification sent on ${new Date(caseData.lastEmailSentAt).toLocaleString()} (${caseData.lastEmailDeliveryStatus || "LOGGED"}).`
                      : "Updates are sent automatically to your registered email so you receive them on your phone without checking here."}
                  </span>
                </div>
              </div>
              <button
                type="button"
                className="ui-btn-secondary"
                onClick={handleResendStatusEmail}
                disabled={resendingEmail}
              >
                <Mail size={15} />
                {resendingEmail ? "Sending..." : "Email Latest Status"}
              </button>
            </div>
          )}

          <div className="case-timeline-section">
            <h3>Report Progress</h3>

            <div className="case-timeline">
              {caseData.progress.map((step, index) => (
                <div
                  className={`timeline-item ${step.completed ? "completed" : ""} ${step.active ? "active" : ""}`}
                  key={index}
                >
                  <div className="timeline-marker">
                    {step.completed ? (
                      <CheckCircle size={23} />
                    ) : (
                      <Clock size={23} />
                    )}
                  </div>

                  <div className="timeline-content">
                    <strong>{step.title}</strong>
                    <p>{step.description}</p>
                    {step.changedAt && (
                      <time dateTime={step.changedAt}>
                        {new Date(step.changedAt).toLocaleString()}
                      </time>
                    )}
                  </div>
                </div>
              ))}
            </div>
          </div>

          {/* Confidential Follow-Up Communication */}
          <div className="track-followup-section">
            <h3>
              <MessageSquare size={18} />
              Confidential Follow-Up Messages
            </h3>

            {caseData.messages?.length > 0 ? (
              <div className="track-message-list">
                {caseData.messages.map((msg) => (
                  <div key={msg.id} className="track-message-item">
                    <div className="track-message-meta">
                      <strong>{msg.sender}</strong>
                      <span>{msg.date}</span>
                    </div>
                    <p>{msg.text}</p>
                  </div>
                ))}
              </div>
            ) : (
              <p className="track-message-empty">
                No follow-up messages yet. You can send additional details safely below.
              </p>
            )}

            <form onSubmit={handleSendFollowUp} className="track-followup-form">
              <textarea
                rows="3"
                placeholder="Send an encrypted follow-up note to the assigned officer..."
                value={followUpText}
                onChange={(e) => setFollowUpText(e.target.value)}
                required
              />
              <button
                type="submit"
                className="ui-btn-primary"
                disabled={sendingReply}
              >
                <Send size={16} />
                {sendingReply ? "Sending..." : "Send Follow-Up"}
              </button>
            </form>
          </div>

          <div className="track-result-footer">
            <LockKeyhole size={18} />
            <p>
              Confidential investigation details are not displayed through public
              case tracking.
            </p>
          </div>

          <button className="track-new-search" onClick={handleReset}>
            Search Another Case
            <ArrowRight size={18} />
          </button>
        </section>
      )}
    </div>
  );
}

export default TrackCase;
