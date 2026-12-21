import { useEffect, useState } from "react";
import { Settings, Save, RotateCcw, Building2, FileText, Bell, ShieldCheck, CheckCircle, AlertTriangle, Mail, Send } from "lucide-react";
import AdminSidebar from "../components/AdminSidebar";
import { useToast } from "../context/ToastContext";
import adminService from "../services/adminService";
import { extractApiError } from "../services/api";
import "../styles/system-settings.css";

const defaultSettings = {
  systemName: "University Ethics, Misconduct and Safeguarding Reporting System",
  universityName: "Bahir Dar University",
  contactEmail: "safeguarding@bdu.edu.et",
  casePrefix: "BDU",
  startingNumber: "2026",
  emailNotifications: true,
  newReportNotifications: true,
  caseUpdateNotifications: true,
  sessionTimeout: "30",
  maxLoginAttempts: "5",
  smtpEnabled: false,
  smtpHost: "",
  smtpPort: "587",
  smtpUsername: "",
  smtpPassword: "",
  smtpPasswordConfigured: false,
  smtpConfigured: false,
};

function SystemSettings() {
  const { showToast } = useToast();
  const [settings, setSettings] = useState({ ...defaultSettings });
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [testingEmail, setTestingEmail] = useState(false);
  const [testRecipient, setTestRecipient] = useState("");
  const [message, setMessage] = useState({ type: "", text: "" });

  useEffect(() => {
    let active = true;
    adminService
      .getSettings()
      .then((data) => { if (active && data) setSettings((prev) => ({ ...prev, ...data })); })
      .catch(() => {/* keep defaults */})
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, []);

  const updateSetting = (e) => {
    const { name, value, type, checked } = e.target;
    setSettings((prev) => ({ ...prev, [name]: type === "checkbox" ? checked : value }));
    setMessage({ type: "", text: "" });
  };

  const saveSettings = async (e) => {
    e.preventDefault();
    if (!settings.systemName.trim() || !settings.universityName.trim()) {
      setMessage({ type: "error", text: "System name and university name are required." }); return;
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(settings.contactEmail)) {
      setMessage({ type: "error", text: "Please enter a valid contact email address." }); return;
    }
    if (!/^[A-Za-z0-9-]{2,10}$/.test(settings.casePrefix.trim())) {
      setMessage({ type: "error", text: "Case prefix must be 2–10 letters, numbers, or hyphens." }); return;
    }

    setSaving(true);
    try {
      const updated = await adminService.updateSettings({
        ...settings,
        systemName: settings.systemName.trim(),
        universityName: settings.universityName.trim(),
        contactEmail: settings.contactEmail.trim(),
        casePrefix: settings.casePrefix.trim().toUpperCase(),
      });
      if (updated) setSettings((prev) => ({ ...prev, ...updated, smtpPassword: "" }));
      setMessage({ type: "success", text: "System settings saved successfully." });
      showToast("System settings saved.", "success");
    } catch (err) {
      const msg = extractApiError(err, "Failed to save system settings.").message;
      setMessage({ type: "error", text: msg });
      showToast(msg, "error");
    } finally {
      setSaving(false);
    }
  };

  const handleSendTestEmail = async () => {
    if (!testRecipient.trim() || !testRecipient.includes("@")) {
      showToast("Enter a valid email address to receive the test message.", "error");
      return;
    }
    setTestingEmail(true);
    try {
      const res = await adminService.sendTestEmail(testRecipient.trim());
      if (res?.sent) {
        showToast(res.message || "Test email sent!", "success");
        setMessage({ type: "success", text: res.message });
      } else {
        showToast(res?.message || "Test email was not sent.", "error");
        setMessage({ type: "error", text: res?.message || "Test email failed." });
      }
    } catch (err) {
      const msg = extractApiError(err, "Failed to send test email.").message;
      showToast(msg, "error");
      setMessage({ type: "error", text: msg });
    } finally {
      setTestingEmail(false);
    }
  };

  const resetSettings = () => {
    setSettings({ ...defaultSettings });
    setMessage({ type: "success", text: "Settings restored to defaults. Click Save to apply." });
  };

  if (loading) {
    return (
      <div className="admin-layout">
        <AdminSidebar />
        <main className="admin-main system-settings-page">
          <div style={{ padding: "32px", textAlign: "center", color: "#64748b" }}>
            <Settings size={28} style={{ margin: "0 auto 10px", display: "block" }} />
            <p>Loading settings...</p>
          </div>
        </main>
      </div>
    );
  }

  return (
    <div className="admin-layout">
      <AdminSidebar />
      <main className="admin-main system-settings-page">
        <div className="settings-header">
          <div><h1>System Settings</h1><p>Configure general information, case references, notifications, and security preferences.</p></div>
          <div className="settings-header-icon"><Settings size={27} /></div>
        </div>

        {message.text && (
          <div
            className="settings-message"
            role={message.type === "error" ? "alert" : "status"}
            style={message.type === "error" ? { background: "#fef2f2", borderColor: "#fca5a5" } : undefined}
          >
            {message.type === "error" ? <AlertTriangle size={18} /> : <CheckCircle size={18} />}
            <span style={message.type === "error" ? { color: "#dc2626" } : undefined}>{message.text}</span>
          </div>
        )}

        <form onSubmit={saveSettings}>
          <section className="settings-section">
            <div className="settings-section-heading">
              <Building2 size={21} />
              <div><h2>General Information</h2><p>Basic information about the reporting system.</p></div>
            </div>
            <div className="settings-fields">
              <div className="settings-field full-width">
                <label htmlFor="systemName">System Name</label>
                <input id="systemName" name="systemName" type="text" value={settings.systemName} onChange={updateSetting} required />
              </div>
              <div className="settings-field">
                <label htmlFor="universityName">University Name</label>
                <input id="universityName" name="universityName" type="text" value={settings.universityName} onChange={updateSetting} required />
              </div>
              <div className="settings-field">
                <label htmlFor="contactEmail">Contact Email</label>
                <input id="contactEmail" name="contactEmail" type="email" value={settings.contactEmail} onChange={updateSetting} required />
              </div>
            </div>
          </section>

          <section className="settings-section">
            <div className="settings-section-heading">
              <FileText size={21} />
              <div><h2>Case Reference Settings</h2><p>Configure the format used for case reference numbers.</p></div>
            </div>
            <div className="settings-fields">
              <div className="settings-field">
                <label htmlFor="casePrefix">Case Reference Prefix</label>
                <input id="casePrefix" name="casePrefix" type="text" value={settings.casePrefix} onChange={updateSetting} maxLength={10} required />
                <small>Example: BDU</small>
              </div>
              <div className="settings-field">
                <label htmlFor="startingNumber">Reference Year</label>
                <input id="startingNumber" name="startingNumber" type="number" min="2000" max="2100" value={settings.startingNumber} onChange={updateSetting} required />
                <small>Example: 2026</small>
              </div>
            </div>
            <div className="settings-preview">
              <span>Example case reference</span>
              <strong>{settings.casePrefix.trim().toUpperCase() || "BDU"}-{settings.startingNumber || "2026"}-001</strong>
            </div>
          </section>

          <section className="settings-section">
            <div className="settings-section-heading">
              <Bell size={21} />
              <div><h2>Notification Preferences</h2><p>Choose which system notifications should be enabled.</p></div>
            </div>
            <div className="settings-toggle-list">
              <label className="settings-toggle-row">
                <span><strong>Email Notifications</strong><small>Enable or disable email notifications generally.</small></span>
                <input type="checkbox" name="emailNotifications" checked={settings.emailNotifications} onChange={updateSetting} />
              </label>
              <label className="settings-toggle-row">
                <span><strong>New Report Notifications</strong><small>Notify authorized officers when a new report arrives.</small></span>
                <input type="checkbox" name="newReportNotifications" checked={settings.newReportNotifications} onChange={updateSetting} disabled={!settings.emailNotifications} />
              </label>
              <label className="settings-toggle-row">
                <span><strong>Case Update Notifications</strong><small>Notify reporters via email on every status update, officer message, and resolution.</small></span>
                <input type="checkbox" name="caseUpdateNotifications" checked={settings.caseUpdateNotifications} onChange={updateSetting} disabled={!settings.emailNotifications} />
              </label>
            </div>
          </section>

          <section className="settings-section">
            <div className="settings-section-heading">
              <Mail size={21} />
              <div>
                <h2>Outgoing Email (SMTP) Server</h2>
                <p>Configure live SMTP credentials so report confirmations, status updates, and verification codes arrive in reporters&apos; phone inboxes.</p>
              </div>
            </div>
            <div className="settings-toggle-list" style={{ marginBottom: 18 }}>
              <label className="settings-toggle-row">
                <span>
                  <strong>Enable Live SMTP Delivery</strong>
                  <small>
                    Current status: {settings.smtpConfigured ? "Active (SMTP configured)" : "Preview mode (emails logged locally until SMTP is configured)"}
                  </small>
                </span>
                <input type="checkbox" name="smtpEnabled" checked={Boolean(settings.smtpEnabled)} onChange={updateSetting} />
              </label>
            </div>
            <div className="settings-fields">
              <div className="settings-field">
                <label htmlFor="smtpHost">SMTP Host</label>
                <input id="smtpHost" name="smtpHost" type="text" placeholder="e.g., smtp.gmail.com" value={settings.smtpHost || ""} onChange={updateSetting} />
                <small>Gmail: smtp.gmail.com • Office 365: smtp.office365.com</small>
              </div>
              <div className="settings-field">
                <label htmlFor="smtpPort">SMTP Port</label>
                <input id="smtpPort" name="smtpPort" type="text" placeholder="587" value={settings.smtpPort || "587"} onChange={updateSetting} />
                <small>587 for STARTTLS (recommended) or 465 for SSL</small>
              </div>
              <div className="settings-field">
                <label htmlFor="smtpUsername">SMTP Username / Sender Email</label>
                <input id="smtpUsername" name="smtpUsername" type="text" placeholder="e.g., uemssrs@gmail.com" value={settings.smtpUsername || ""} onChange={updateSetting} />
              </div>
              <div className="settings-field">
                <label htmlFor="smtpPassword">SMTP Password / App Password</label>
                <input
                  id="smtpPassword"
                  name="smtpPassword"
                  type="password"
                  placeholder={settings.smtpPasswordConfigured ? "Configured (leave blank to keep current)" : "Enter SMTP app password"}
                  value={settings.smtpPassword || ""}
                  onChange={updateSetting}
                  autoComplete="new-password"
                />
              </div>
            </div>
            <div className="settings-fields" style={{ marginTop: 18, alignItems: "end" }}>
              <div className="settings-field">
                <label htmlFor="testRecipient">Test Phone / Inbox Email Address</label>
                <input
                  id="testRecipient"
                  type="email"
                  placeholder="Enter an email to test phone inbox delivery"
                  value={testRecipient}
                  onChange={(e) => setTestRecipient(e.target.value)}
                />
              </div>
              <div className="settings-field">
                <button
                  type="button"
                  className="settings-reset-button"
                  onClick={handleSendTestEmail}
                  disabled={testingEmail}
                  style={{ height: 44 }}
                >
                  <Send size={16} /> {testingEmail ? "Sending Test..." : "Save & Send Test Email"}
                </button>
              </div>
            </div>
          </section>

          <section className="settings-section">
            <div className="settings-section-heading">
              <ShieldCheck size={21} />
              <div><h2>Security Preferences</h2><p>Configure session and login lockout preferences.</p></div>
            </div>
            <div className="settings-fields">
              <div className="settings-field">
                <label htmlFor="sessionTimeout">Session Timeout</label>
                <select id="sessionTimeout" name="sessionTimeout" value={settings.sessionTimeout} onChange={updateSetting}>
                  <option value="15">15 minutes</option>
                  <option value="30">30 minutes</option>
                  <option value="60">60 minutes</option>
                  <option value="120">120 minutes</option>
                </select>
              </div>
              <div className="settings-field">
                <label htmlFor="maxLoginAttempts">Maximum Login Attempts</label>
                <select id="maxLoginAttempts" name="maxLoginAttempts" value={settings.maxLoginAttempts} onChange={updateSetting}>
                  <option value="3">3 attempts</option>
                  <option value="5">5 attempts</option>
                  <option value="7">7 attempts</option>
                  <option value="10">10 attempts</option>
                </select>
              </div>
            </div>
            <div className="settings-security-notice">
              The Spring Boot backend enforces session expiration, CSRF protection, password policy, and role-based access controls.
            </div>
          </section>

          <div className="settings-actions">
            <button type="button" className="settings-reset-button" onClick={resetSettings}>
              <RotateCcw size={17} /> Reset Settings
            </button>
            <button type="submit" className="settings-save-button" disabled={saving}>
              <Save size={17} /> {saving ? "Saving..." : "Save Settings"}
            </button>
          </div>
        </form>
      </main>
    </div>
  );
}

export default SystemSettings;
