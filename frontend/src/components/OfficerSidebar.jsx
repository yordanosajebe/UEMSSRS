import { useState } from "react";
import { NavLink, useNavigate } from "react-router-dom";
import {
  Bell,
  LayoutDashboard,
  FolderKanban,
  LogOut,
  ChevronRight,
  Menu,
  User,
  X,
} from "lucide-react";
import { useAuth } from "../context/AuthContext";
import { useToast } from "../context/ToastContext";
import { formatRoleLabel } from "../services/roleUtils";
import ConfirmModal from "./ConfirmModal";
import "../styles/admin-sidebar.css";

function OfficerSidebar() {
  const navigate = useNavigate();
  const { user, logout } = useAuth();
  const { showToast } = useToast();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [logoutModalOpen, setLogoutModalOpen] = useState(false);

  const menuItems = [
    {
      title: "Officer Dashboard",
      path: "/dashboard",
      icon: LayoutDashboard,
    },
    {
      title: "Assigned Cases",
      path: "/cases",
      icon: FolderKanban,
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
    showToast("Signed out safely.", "info");
    navigate("/login");
  };

  const displayName = user?.name || "Safeguarding Officer";
  const displayRole = user?.isDemoPreview
    ? `${formatRoleLabel(user.role)} (Preview)`
    : user?.email || formatRoleLabel(user?.role) || "Authorized Officer";

  return (
    <>
      <button
        type="button"
        className="portal-mobile-toggle"
        onClick={() => setMobileOpen(true)}
        aria-label="Open navigation menu"
      >
        <Menu size={20} />
        <span>Officer Menu</span>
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
            <span>Officer Workspace</span>
          </div>

          <button
            type="button"
            className="portal-mobile-close"
            onClick={() => setMobileOpen(false)}
            aria-label="Close navigation menu"
          >
            <X size={20} />
          </button>
        </div>

        <div className="admin-sidebar-section">
          <span className="admin-sidebar-label">CASE WORKSPACE</span>

          <nav className="admin-sidebar-nav">
            {menuItems.map((item) => {
              const Icon = item.icon;
              return (
                <NavLink
                  key={item.path}
                  to={item.path}
                  end={item.path === "/dashboard"}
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
              <span>{displayRole}</span>
            </div>
          </div>

          <button
            type="button"
            className="admin-sidebar-logout"
            onClick={() => setLogoutModalOpen(true)}
          >
            <LogOut size={18} />
            <span>Log Out</span>
          </button>
        </div>
      </aside>

      <ConfirmModal
        isOpen={logoutModalOpen}
        title="Sign Out"
        message="Are you sure you want to leave the safeguarding officer workspace?"
        confirmText="Sign Out"
        variant="danger"
        onConfirm={handleConfirmLogout}
        onCancel={() => setLogoutModalOpen(false)}
      />
    </>
  );
}

export default OfficerSidebar;
