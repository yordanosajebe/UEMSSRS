import {
  BrowserRouter,
  Routes,
  Route,
  useLocation,
} from "react-router-dom";
import Navbar from "./components/Navbar";
import Footer from "./components/Footer";
import OfficerSidebar from "./components/OfficerSidebar";
import AdminSidebar from "./components/AdminSidebar";
import ProtectedRoute from "./components/ProtectedRoute";
import { useAuth } from "./context/AuthContext";
import { ADMIN_ROLES, STAFF_ROLES, isAdminUser } from "./services/roleUtils";

import Home from "./pages/Home";
import About from "./pages/About";
import Gallery from "./pages/Gallery";
import ReportForm from "./pages/ReportForm";
import TrackCase from "./pages/TrackCase";
import Login from "./pages/Login";
import Dashboard from "./pages/Dashboard";
import Notifications from "./pages/Notifications";
import Profile from "./pages/Profile";
import CaseManagement from "./pages/CaseManagement";
import CaseDetails from "./pages/CaseDetails";
import AdminDashboard from "./pages/AdminDashboard";
import AdminCases from "./pages/AdminCases";
import OfficerManagement from "./pages/OfficerManagement";
import UserManagement from "./pages/UserManagement";
import RolesPermissions from "./pages/RolesPermissions";
import AuditLogs from "./pages/AuditLogs";
import SystemSettings from "./pages/SystemSettings";
import NotFound from "./pages/NotFound";

function OfficerPortalLayout({ children }) {
  const { user } = useAuth();

  return (
    <div className="officer-portal-layout">
      {isAdminUser(user) ? <AdminSidebar /> : <OfficerSidebar />}
      <div className="officer-portal-main">{children}</div>
    </div>
  );
}

function AppContent() {
  const location = useLocation();
  const isAdminRoute = location.pathname.startsWith("/admin");
  const isPortalRoute =
    isAdminRoute ||
    location.pathname.startsWith("/dashboard") ||
    location.pathname.startsWith("/cases") ||
    location.pathname.startsWith("/notifications") ||
    location.pathname.startsWith("/profile");

  return (
    <div className="app-container">
      {!isPortalRoute && <Navbar />}

      <main className="main-content">
        <Routes>
          {/* Public Routes */}
          <Route path="/" element={<Home />} />
          <Route path="/about" element={<About />} />
          <Route path="/gallery" element={<Gallery />} />
          <Route path="/report" element={<ReportForm />} />
          <Route path="/track-case" element={<TrackCase />} />
          <Route path="/login" element={<Login />} />

          {/* Authorized Officer & Case Routes */}
          <Route
            path="/dashboard"
            element={
              <ProtectedRoute allowedRoles={STAFF_ROLES}>
                <OfficerPortalLayout>
                  <Dashboard />
                </OfficerPortalLayout>
              </ProtectedRoute>
            }
          />
          <Route
            path="/cases"
            element={
              <ProtectedRoute allowedRoles={STAFF_ROLES}>
                <OfficerPortalLayout>
                  <CaseManagement />
                </OfficerPortalLayout>
              </ProtectedRoute>
            }
          />
          <Route
            path="/cases/:id"
            element={
              <ProtectedRoute allowedRoles={STAFF_ROLES}>
                <OfficerPortalLayout>
                  <CaseDetails />
                </OfficerPortalLayout>
              </ProtectedRoute>
            }
          />
          <Route
            path="/notifications"
            element={
              <ProtectedRoute allowedRoles={STAFF_ROLES}>
                <OfficerPortalLayout>
                  <Notifications />
                </OfficerPortalLayout>
              </ProtectedRoute>
            }
          />
          <Route
            path="/profile"
            element={
              <ProtectedRoute allowedRoles={STAFF_ROLES}>
                <OfficerPortalLayout>
                  <Profile />
                </OfficerPortalLayout>
              </ProtectedRoute>
            }
          />

          {/* Administrator Routes */}
          <Route
            path="/admin/dashboard"
            element={
              <ProtectedRoute allowedRoles={ADMIN_ROLES}>
                <AdminDashboard />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/cases"
            element={
              <ProtectedRoute allowedRoles={ADMIN_ROLES}>
                <AdminCases />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/officers"
            element={
              <ProtectedRoute allowedRoles={ADMIN_ROLES}>
                <OfficerManagement />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/users"
            element={
              <ProtectedRoute allowedRoles={ADMIN_ROLES}>
                <UserManagement />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/roles"
            element={
              <ProtectedRoute allowedRoles={ADMIN_ROLES}>
                <RolesPermissions />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/audit-logs"
            element={
              <ProtectedRoute allowedRoles={ADMIN_ROLES}>
                <AuditLogs />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/settings"
            element={
              <ProtectedRoute allowedRoles={ADMIN_ROLES}>
                <SystemSettings />
              </ProtectedRoute>
            }
          />

          <Route path="*" element={<NotFound />} />
        </Routes>
      </main>

      {!isPortalRoute && <Footer />}
    </div>
  );
}

function App() {
  return (
    <BrowserRouter>
      <AppContent />
    </BrowserRouter>
  );
}

export default App;
