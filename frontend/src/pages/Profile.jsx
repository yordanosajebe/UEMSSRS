import { useEffect, useState } from "react";
import {
  CheckCircle,
  Eye,
  EyeOff,
  KeyRound,
  Mail,
  ShieldCheck,
  User,
} from "lucide-react";
import { useAuth } from "../context/AuthContext";
import { useToast } from "../context/ToastContext";
import userService from "../services/userService";
import { extractApiError } from "../services/api";
import { formatRoleLabel } from "../services/roleUtils";
import "../styles/system-settings.css";

function Profile() {
  const { user } = useAuth();
  const { showToast } = useToast();

  const [profile, setProfile] = useState(() => ({
    username: user?.username || "",
    firstName: user?.firstName || "",
    lastName: user?.lastName || "",
    email: user?.email || "",
    enabled: user?.enabled !== false,
    createdAt: user?.createdAt || null,
  }));
  const [loadingProfile, setLoadingProfile] = useState(true);

  const [passwordForm, setPasswordForm] = useState({
    currentPassword: "",
    newPassword: "",
    confirmNewPassword: "",
  });
  const [showPasswords, setShowPasswords] = useState(false);
  const [savingPassword, setSavingPassword] = useState(false);
  const [feedback, setFeedback] = useState({ type: "", text: "" });

  useEffect(() => {
    if (!user) return;

    let active = true;
    userService
      .getProfile()
      .then((data) => {
        if (!active || !data) return;
        setProfile(data);
      })
      .catch(() => {
        // Keep auth context profile as fallback
      })
      .finally(() => {
        if (active) setLoadingProfile(false);
      });

    return () => {
      active = false;
    };
  }, [user]);

  const handlePasswordChange = (e) => {
    const { name, value } = e.target;
    setFeedback({ type: "", text: "" });
    setPasswordForm((prev) => ({ ...prev, [name]: value }));
  };

  const handleSubmitPassword = async (e) => {
    e.preventDefault();
    setFeedback({ type: "", text: "" });

    if (passwordForm.newPassword.length < 12 || passwordForm.newPassword.length > 100) {
      setFeedback({
        type: "error",
        text: "New password must be between 12 and 100 characters.",
      });
      return;
    }

    if (passwordForm.newPassword !== passwordForm.confirmNewPassword) {
      setFeedback({
        type: "error",
        text: "New password and confirmation password do not match.",
      });
      return;
    }

    setSavingPassword(true);
    try {
      const response = await userService.changePassword(passwordForm);
      setPasswordForm({
        currentPassword: "",
        newPassword: "",
        confirmNewPassword: "",
      });
      const msg = response?.message || "Password updated successfully.";
      setFeedback({ type: "success", text: msg });
      showToast(msg, "success");
    } catch (error) {
      const parsed = extractApiError(error, "Failed to update password.");
      setFeedback({ type: "error", text: parsed.message });
      showToast(parsed.message, "error");
    } finally {
      setSavingPassword(false);
    }
  };

  const fullName =
    [profile.firstName, profile.lastName].filter(Boolean).join(" ").trim() ||
    user?.name ||
    profile.username;

  return (
    <div className="admin-main system-settings-page" style={{ maxWidth: 920 }}>
      <div className="settings-header">
        <div>
          <h1>My Profile</h1>
          <p>View your account details and manage your account password.</p>
        </div>
        <div className="settings-header-icon">
          <User size={27} />
        </div>
      </div>

      <section className="settings-section">
        <div className="settings-section-heading">
          <ShieldCheck size={21} />
          <div>
            <h2>Account Information</h2>
            <p>
              {loadingProfile
                ? "Loading profile from backend..."
                : "Authenticated university portal account details."}
            </p>
          </div>
        </div>

        <div className="settings-fields">
          <div className="settings-field">
            <label>Full Name</label>
            <input type="text" value={fullName} readOnly />
          </div>

          <div className="settings-field">
            <label>Username</label>
            <input type="text" value={profile.username || "-"} readOnly />
          </div>

          <div className="settings-field">
            <label>Email Address</label>
            <div style={{ position: "relative" }}>
              <input type="email" value={profile.email || "-"} readOnly />
            </div>
          </div>

          <div className="settings-field">
            <label>Assigned Roles</label>
            <input
              type="text"
              value={(user?.roles || []).map(formatRoleLabel).join(", ") || "Reporter"}
              readOnly
            />
          </div>
        </div>

        <div
          style={{
            marginTop: 14,
            display: "flex",
            gap: 16,
            flexWrap: "wrap",
            fontSize: 13,
            color: "#64748b",
          }}
        >
          <span>
            <Mail size={14} style={{ verticalAlign: "middle", marginRight: 6 }} />
            Status: <strong>{profile.enabled ? "Active" : "Disabled"}</strong>
          </span>
          {profile.createdAt && (
            <span>
              Member since:{" "}
              <strong>{new Date(profile.createdAt).toLocaleDateString()}</strong>
            </span>
          )}
        </div>
      </section>

      <section className="settings-section">
        <div className="settings-section-heading">
          <KeyRound size={21} />
          <div>
            <h2>Change Password</h2>
            <p>Passwords must be between 12 and 100 characters.</p>
          </div>
        </div>

        {feedback.text && (
          <div
            className="settings-message"
            role={feedback.type === "error" ? "alert" : "status"}
            style={
              feedback.type === "error"
                ? {
                    background: "#fef2f2",
                    borderColor: "#fecaca",
                    color: "#b91c1c",
                  }
                : undefined
            }
          >
            <CheckCircle size={18} />
            <span>{feedback.text}</span>
          </div>
        )}

        <form onSubmit={handleSubmitPassword}>
          <div className="settings-fields">
            <div className="settings-field full-width">
              <label htmlFor="currentPassword">Current Password</label>
              <input
                id="currentPassword"
                name="currentPassword"
                type={showPasswords ? "text" : "password"}
                value={passwordForm.currentPassword}
                onChange={handlePasswordChange}
                autoComplete="current-password"
                required
              />
            </div>

            <div className="settings-field">
              <label htmlFor="newPassword">New Password</label>
              <input
                id="newPassword"
                name="newPassword"
                type={showPasswords ? "text" : "password"}
                value={passwordForm.newPassword}
                onChange={handlePasswordChange}
                minLength={12}
                maxLength={100}
                autoComplete="new-password"
                required
              />
            </div>

            <div className="settings-field">
              <label htmlFor="confirmNewPassword">Confirm New Password</label>
              <input
                id="confirmNewPassword"
                name="confirmNewPassword"
                type={showPasswords ? "text" : "password"}
                value={passwordForm.confirmNewPassword}
                onChange={handlePasswordChange}
                minLength={12}
                maxLength={100}
                autoComplete="new-password"
                required
              />
            </div>
          </div>

          <div className="settings-actions" style={{ marginTop: 18 }}>
            <button
              type="button"
              className="settings-reset-button"
              onClick={() => setShowPasswords((prev) => !prev)}
            >
              {showPasswords ? <EyeOff size={17} /> : <Eye size={17} />}
              {showPasswords ? "Hide Passwords" : "Show Passwords"}
            </button>

            <button
              type="submit"
              className="settings-save-button"
              disabled={savingPassword}
            >
              <KeyRound size={17} />
              {savingPassword ? "Updating Password..." : "Update Password"}
            </button>
          </div>
        </form>
      </section>
    </div>
  );
}

export default Profile;
