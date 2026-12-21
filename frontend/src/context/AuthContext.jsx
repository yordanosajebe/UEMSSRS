import { createContext, useCallback, useContext, useEffect, useState } from "react";
import authService from "../services/authService";
import { TOKEN_STORAGE_KEY } from "../services/api";
import {
  isAdminUser,
  isStaffUser,
  normalizeRole,
  userMatchesRoles,
} from "../services/roleUtils";

const AuthContext = createContext(null);

const DEV_SESSION_KEY = "uemssrs_dev_preview_user";

function normalizeUser(raw) {
  if (!raw) return null;
  if (raw.authenticated === false) return null;

  const userObj = raw.user || raw;
  if (!userObj || (!userObj.id && !userObj.username && !userObj.email)) {
    return null;
  }

  const rawRoles = Array.isArray(raw.authorities)
    ? raw.authorities
    : Array.isArray(userObj.authorities)
      ? userObj.authorities
      : Array.isArray(userObj.roles)
        ? userObj.roles
        : userObj.role
          ? [userObj.role]
          : [];

  const roles = Array.from(new Set(rawRoles.map(normalizeRole).filter(Boolean)));
  const fullName = [userObj.firstName, userObj.lastName]
    .filter(Boolean)
    .join(" ")
    .trim();

  return {
    id: userObj.id || null,
    username: userObj.username || "",
    firstName: userObj.firstName || "",
    lastName: userObj.lastName || "",
    name:
      userObj.fullName ||
      userObj.name ||
      fullName ||
      userObj.username ||
      "Authorized Officer",
    email: userObj.email || userObj.username || "",
    enabled: userObj.enabled !== false,
    createdAt: userObj.createdAt || null,
    role: roles[0] || "OFFICER",
    roles,
    permissions: Array.isArray(userObj.permissions) ? userObj.permissions : [],
    isDemoPreview: Boolean(userObj.isDemoPreview),
  };
}

function getInitialDevUser() {
  if (!import.meta.env.DEV || authService.getStoredToken()) return null;
  const devUserRaw = sessionStorage.getItem(DEV_SESSION_KEY);
  if (!devUserRaw) return null;
  try {
    return normalizeUser(JSON.parse(devUserRaw));
  } catch {
    sessionStorage.removeItem(DEV_SESSION_KEY);
    return null;
  }
}

export function AuthProvider({ children }) {
  const [devUser] = useState(() => getInitialDevUser());
  const [user, setUser] = useState(devUser);
  const [loading, setLoading] = useState(() => !devUser);

  const refreshSession = useCallback(async () => {
    try {
      const currentSession = await authService.getCurrentUser();
      const normalized = normalizeUser(currentSession);
      setUser(normalized);
      return normalized;
    } catch {
      sessionStorage.removeItem(TOKEN_STORAGE_KEY);
      setUser(null);
      return null;
    }
  }, []);

  useEffect(() => {
    let active = true;

    if (!devUser) {
      authService
        .getCurrentUser()
        .then((currentSession) => {
          if (active) {
            setUser(normalizeUser(currentSession));
          }
        })
        .catch(() => {
          sessionStorage.removeItem(TOKEN_STORAGE_KEY);
          if (active) setUser(null);
        })
        .finally(() => {
          if (active) setLoading(false);
        });
    }

    const handleUnauthorized = () => {
      sessionStorage.removeItem(DEV_SESSION_KEY);
      setUser(null);
    };

    window.addEventListener("uemssrs:unauthorized", handleUnauthorized);
    return () => {
      active = false;
      window.removeEventListener("uemssrs:unauthorized", handleUnauthorized);
    };
  }, [devUser]);

  const login = async (credentials) => {
    sessionStorage.removeItem(DEV_SESSION_KEY);
    const data = await authService.login(credentials);
    let resolvedUser = normalizeUser(data);

    if (!resolvedUser?.email && !resolvedUser?.roles?.length) {
      const me = await authService.getCurrentUser();
      resolvedUser = normalizeUser(me);
    }

    setUser(resolvedUser);
    return resolvedUser;
  };

  const enterDevPreview = (role = "SYSTEM_ADMINISTRATOR") => {
    if (!import.meta.env.DEV) return null;
    const normalized = normalizeRole(role);
    const isAdminPreview =
      normalized === "SYSTEM_ADMINISTRATOR" || normalized === "ADMIN";

    const demoUser = {
      id: "dev-preview",
      username: isAdminPreview ? "admin" : "officer",
      firstName: isAdminPreview ? "System" : "Safeguarding",
      lastName: isAdminPreview ? "Administrator" : "Officer",
      name: isAdminPreview ? "System Administrator" : "Safeguarding Officer",
      email: isAdminPreview ? "admin@bdu.edu.et" : "officer@bdu.edu.et",
      enabled: true,
      role: isAdminPreview ? "SYSTEM_ADMINISTRATOR" : "CASE_MANAGER",
      roles: isAdminPreview
        ? ["SYSTEM_ADMINISTRATOR"]
        : ["CASE_MANAGER", "INVESTIGATOR"],
      permissions: [],
      isDemoPreview: true,
    };
    sessionStorage.setItem(DEV_SESSION_KEY, JSON.stringify(demoUser));
    setUser(demoUser);
    return demoUser;
  };

  const logout = async () => {
    const isPreview = user?.isDemoPreview;
    sessionStorage.removeItem(DEV_SESSION_KEY);
    if (!isPreview) {
      await authService.logout().catch(() => {});
    }
    sessionStorage.removeItem(TOKEN_STORAGE_KEY);
    setUser(null);
  };

  const hasRole = (allowedRoles = []) => {
    if (!user) return false;
    return userMatchesRoles(user.roles, allowedRoles);
  };

  const hasPermission = (permission) => {
    if (!user) return false;
    if (isAdminUser(user)) return true;
    return user.permissions.includes(permission);
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        isAuthenticated: Boolean(user),
        isAdmin: isAdminUser(user),
        isStaff: isStaffUser(user),
        login,
        logout,
        refreshSession,
        enterDevPreview,
        hasRole,
        hasPermission,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error("useAuth must be used inside AuthProvider");
  }
  return ctx;
}
