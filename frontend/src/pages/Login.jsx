import { useRef, useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import { Eye, EyeOff, LockKeyhole, Mail } from "lucide-react";
import { useAuth } from "../context/AuthContext";
import { useToast } from "../context/ToastContext";
import { extractApiError } from "../services/api";
import { getDefaultHomeForUser, isStaffUser } from "../services/roleUtils";
import "../styles/login.css";

function Login() {
  const navigate = useNavigate();
  const location = useLocation();
  const { login, logout } = useAuth();
  const { showToast } = useToast();

  const [identifier, setIdentifier] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [message, setMessage] = useState("");
  const submissionInProgress = useRef(false);

  const redirectForRole = (user) => {
    const requestedPath = location.state?.from?.pathname;
    if (requestedPath && requestedPath !== "/login") {
      return requestedPath;
    }
    return getDefaultHomeForUser(user);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (submissionInProgress.current) return;
    setMessage("");

    if (!identifier.trim() || !password.trim()) {
      setMessage("Please enter your email/username and password.");
      return;
    }

    submissionInProgress.current = true;
    setSubmitting(true);
    try {
      const user = await login({
        usernameOrEmail: identifier.trim(),
        password,
      });
      setIdentifier("");
      setPassword("");

      if (!isStaffUser(user)) {
        await logout();
        setMessage(
          "Restricted access. Only authorized safeguarding officers and administrators can sign in here."
        );
        return;
      }

      showToast(`Welcome back, ${user?.name || "Officer"}.`, "success");
      navigate(redirectForRole(user), { replace: true });
    } catch (error) {
      if (!error.response) {
        setMessage(
          "Unable to reach the Spring Boot server. Verify the backend is running on localhost:8080."
        );
      } else if (error.response.status === 401 || error.response.status === 403) {
        setMessage(
          error.response.data?.message ||
            "Invalid credentials or unauthorized account."
        );
      } else {
        setMessage(
          extractApiError(error, "Sign in failed. Please try again.").message
        );
      }
    } finally {
      setIdentifier("");
      setPassword("");
      submissionInProgress.current = false;
      setSubmitting(false);
    }
  };

  return (
    <div className="login-page">
      <div className="login-container">
        <div className="login-brand">
          <img
            src="/images/bdu-logo.png"
            alt="Bahir Dar University"
            className="login-bdu-logo"
          />
          <div className="login-brand-name">Bahir Dar University</div>
        </div>

        <h1>Officer Login</h1>

        <p className="login-subtitle">
          Sign in to access the UEMSSRS management portal.
        </p>

        <div className="login-security">
          <LockKeyhole size={19} />
          <span>
            Restricted access. Only authorized university officers can sign in.
          </span>
        </div>

        <form onSubmit={handleSubmit} className="login-form" autoComplete="off">
          <div className="login-field">
            <label htmlFor="identifier">Email or Username</label>

            <div className="login-input-wrapper">
              <Mail size={19} />
              <input
                id="identifier"
                type="text"
                placeholder="Enter your email or username"
                value={identifier}
                onChange={(e) => {
                  setIdentifier(e.target.value);
                  setMessage("");
                }}
                autoComplete="off"
                required
              />
            </div>
          </div>

          <div className="login-field">
            <label htmlFor="password">Password</label>

            <div className="login-input-wrapper">
              <LockKeyhole size={19} />
              <input
                id="password"
                type={showPassword ? "text" : "password"}
                placeholder="Enter your password"
                value={password}
                onChange={(e) => {
                  setPassword(e.target.value);
                  setMessage("");
                }}
                autoComplete="new-password"
                required
              />

              <button
                type="button"
                className="password-toggle"
                onClick={() => setShowPassword(!showPassword)}
                aria-label={showPassword ? "Hide password" : "Show password"}
              >
                {showPassword ? <EyeOff size={19} /> : <Eye size={19} />}
              </button>
            </div>
          </div>

          {message && (
            <div className="login-message" role="alert">
              {message}
            </div>
          )}

          <button type="submit" className="login-submit" disabled={submitting}>
            {submitting ? "Signing In..." : "Sign In"}
          </button>
        </form>

        <div className="login-footer">
          <LockKeyhole size={15} />
          <span>Your access is protected by university authorization.</span>
        </div>
      </div>
    </div>
  );
}

export default Login;
