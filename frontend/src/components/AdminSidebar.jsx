import { useState } from "react";
import { NavLink, useNavigate } from "react-router-dom";
import {
  Bell,
  LayoutDashboard,
  FileText,
  Users,
  UserCog,
  ClipboardList,
  Activity,
  Settings,
  LogOut,
  ChevronRight,
  Menu,
  User,
  X,
} from "lucide-react";
import { useAuth } from "../context/AuthContext";
import { useToast } from "../context/ToastContext";
import ConfirmModal from "./ConfirmModal";
import "../styles/admin-sidebar.css";

function AdminSidebar() {
  const navigate = useNavigate();
  const { user, logout } = useAuth();
  const { showToast } = useToast();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [logoutModalOpen, setLogoutModalOpen] = useState(false);

  const menuItems = [
    {
      title: "Dashboard",
      path: "/admin/dashboard",
      icon: LayoutDashboard,
    },
    {
      title: "Reports & Cases",
      path: "/admin/cases",
      icon: FileText,
    },
    {
      title: "Officer Management",
      path: "/admin/officers",
      icon: Users,
    },
    {
      title: "User Management",
      path: "/admin/users",
      icon: UserCog,
    },
    {
      title: "Roles & Permissions",
      path: "/admin/roles",
      icon: ClipboardList,
    },
    {
      title: "Audit Logs",
      path: "/admin/audit-logs",
      icon: Activity,
    },
    {
      title: "System Settings",
      path: "/admin/settings",
      icon: Settings,
    },
    {
      title: "Notifications",
      path: "/notifications",
      icon: Bell,
    },
    {
      title: "My Profile",
      path: "/profile",
      icon: User,
    },
  ];

  const handleConfirmLogout = async () => {
    setLogoutModalOpen(false);
    await logout();
    showToast("Signed out of administrator portal.", "info");
    navigate("/login");
  };

  const displayName = user?.name || "Administrator";
  const displaySubtitle = user?.isDemoPreview
    ? "Preview session"
    : user?.email || "System Administrator";

  return (
    <>
      <button
        type="button"
        className="portal-mobile-toggle"
        onClick={() => setMobileOpen(true)}
        aria-label="Open administrator menu"
      >
        <Menu size={20} />
        <span>Admin Menu</span>
      </button>

      {mobileOpen && (
        <div
          className="portal-sidebar-overlay"
          onClick={() => setMobileOpen(false)}
        />
      )}

      <aside className={`admin-sidebar portal-sidebar ${mobileOpen ? "open" : ""}`}>
        <div className="admin-sidebar-brand">
          <div className="admin-brand-icon">
            <img
              src="/images/bdu-logo.png"
              alt="Bahir Dar University"
              style={{
                width: 40,
                height: 40,
                borderRadius: "50%",
                objectFit: "cover",
                background: "#ffffff",
                padding: 2,
                border: "2px solid #f2a900",
              }}
            />
          </div>

          <div>
            <h2>BDU UEMSSRS</h2>
            <span>Administration Portal</span>
          </div>

          <button
            type="button"
            className="portal-mobile-close"
            onClick={() => setMobileOpen(false)}
            aria-label="Close administrator menu"
          >
            <X size={20} />
          </button>
        </div>

        <div className="admin-sidebar-section">
          <span className="admin-sidebar-label">MAIN MENU</span>

          <nav className="admin-sidebar-nav">
            {menuItems.map((item) => {
              const Icon = item.icon;

              return (
                <NavLink
                  key={item.path}
                  to={item.path}
                  end={item.path === "/admin/dashboard"}
                  onClick={() => setMobileOpen(false)}
                  className={({ isActive }) =>
                    `admin-sidebar-link ${isActive ? "active" : ""}`
                  }
                >
                  <Icon size={19} />
                  <span>{item.title}</span>
                  <ChevronRight className="admin-sidebar-arrow" size={15} />
                </NavLink>
              );
            })}
          </nav>
        </div>

        <div className="admin-sidebar-bottom">
          <div className="admin-sidebar-user">
            <div className="admin-user-avatar">
              {displayName.charAt(0).toUpperCase()}
            </div>
            <div>
              <strong>{displayName}</strong>
              <span>{displaySubtitle}</span>
            </div>
          </div>

          <button
            type="button"
            className="admin-sidebar-logout"
            onClick={() => setLogoutModalOpen(true)}
          >
            <LogOut size={18} />
            <span>Logout</span>
          </button>
        </div>
      </aside>

      <ConfirmModal
        isOpen={logoutModalOpen}
        title="Sign Out"
        message="Are you sure you want to leave the administrator portal?"
        confirmText="Sign Out"
        variant="danger"
        onConfirm={handleConfirmLogout}
        onCancel={() => setLogoutModalOpen(false)}
      />
    </>
  );
}

export default AdminSidebar;
