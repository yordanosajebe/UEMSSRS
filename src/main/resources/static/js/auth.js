function showAuthError(message, fieldErrors = null) {
  const banner = document.getElementById("authErrorBanner");
  if (!banner) {
    showToast(message);
    return;
  }
  const details = fieldErrors
    ? Object.entries(fieldErrors)
        .map(([field, msg]) => `<li><strong>${escapeHtml(field)}:</strong> ${escapeHtml(msg)}</li>`)
        .join("")
    : "";
  banner.innerHTML = details
    ? `<strong>${escapeHtml(message)}</strong><ul style="margin:6px 0 0 18px;">${details}</ul>`
    : escapeHtml(message);
  banner.style.display = "block";
}

function clearAuthError() {
  const banner = document.getElementById("authErrorBanner");
  if (banner) {
    banner.style.display = "none";
    banner.innerHTML = "";
  }
}

document.addEventListener("DOMContentLoaded", () => {
  const loginForm = document.getElementById("bduLoginForm");
  if (loginForm) {
    loginForm.addEventListener("submit", async (e) => {
      e.preventDefault();
      clearAuthError();

      const usernameOrEmail = document.getElementById("loginIdentifier")?.value.trim() || "";
      const password = document.getElementById("loginPassword")?.value || "";
      const btn = document.getElementById("loginSubmitBtn");

      if (!usernameOrEmail || !password) {
        showAuthError("Please enter your username/email and password.");
        return;
      }

      if (btn) btn.disabled = true;
      try {
        const res = await apiFetch("/api/auth/login", {
          method: "POST",
          body: { usernameOrEmail, password }
        });
        // Backend rotates/clears CSRF token upon login
        clearCsrfToken();
        setCurrentUser(res.user, res.authorities || []);
        hydrateSessionUI(res.user);
        showToast(`Signed in as ${formatUserDisplayName(res.user)}.`);
        setTimeout(() => {
          window.location.href = window.location.port === "8080" ? "/dashboard" : "reports.html";
        }, 450);
      } catch (err) {
        showAuthError(err.message || "Invalid username/email or password.", err.fieldErrors);
      } finally {
        if (btn) btn.disabled = false;
      }
    });
  }

  const registerForm = document.getElementById("bduRegisterForm");
  if (registerForm) {
    registerForm.addEventListener("submit", async (e) => {
      e.preventDefault();
      clearAuthError();

      const firstName = document.getElementById("regFirstName")?.value.trim() || "";
      const lastName = document.getElementById("regLastName")?.value.trim() || "";
      const username = document.getElementById("regUsername")?.value.trim() || "";
      const email = document.getElementById("regEmail")?.value.trim() || "";
      const password = document.getElementById("regPassword")?.value || "";
      const confirmPassword = document.getElementById("regConfirmPassword")?.value || "";
      const btn = document.getElementById("registerSubmitBtn");

      if (!firstName || !lastName || !username || !email || !password) {
        showAuthError("Please fill in all required fields.");
        return;
      }
      if (username.length < 3 || username.length > 50) {
        showAuthError("Username must be between 3 and 50 characters.");
        return;
      }
      if (password.length < 12) {
        showAuthError("Password must be at least 12 characters long.");
        return;
      }
      if (password !== confirmPassword) {
        showAuthError("Password and confirmation password do not match.");
        return;
      }

      if (btn) btn.disabled = true;
      try {
        await apiFetch("/api/auth/register", {
          method: "POST",
          body: { username, firstName, lastName, email, password }
        });
        showToast("Registration complete! Please sign in with your new account.");
        setTimeout(() => {
          window.location.href = window.location.port === "8080" ? "/login" : "login.html";
        }, 700);
      } catch (err) {
        showAuthError(err.message || "Registration failed.", err.fieldErrors);
      } finally {
        if (btn) btn.disabled = false;
      }
    });
  }
});
