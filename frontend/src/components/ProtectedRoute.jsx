import { Link, Navigate, useLocation } from "react-router-dom";
import { LockKeyhole, ShieldAlert } from "lucide-react";
import { useAuth } from "../context/AuthContext";
import { formatRoleLabel, getDefaultHomeForUser } from "../services/roleUtils";

function ProtectedRoute({ allowedRoles = [], children }) {
  const { isAuthenticated, loading, hasRole, user } = useAuth();
  const location = useLocation();

  if (loading) {
    return (
      <div className="ui-guard-screen">
        <div className="ui-guard-card">
          <div className="ui-spinner" />
          <p>Verifying authorization...</p>
        </div>
      </div>
    );
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }

  if (allowedRoles.length > 0 && !hasRole(allowedRoles)) {
    const fallbackPath = getDefaultHomeForUser(user);

    return (
      <div className="ui-guard-screen">
        <div className="ui-guard-card ui-guard-card--denied">
          <div className="ui-guard-icon">
            <ShieldAlert size={34} />
          </div>
          <h1>Restricted Access</h1>
          <p>
            Your account ({formatRoleLabel(user?.role) || "User"}) does not have
            permission to access this section.
          </p>
          <div className="ui-guard-actions">
            <Link to={fallbackPath} className="ui-btn-primary">
              <LockKeyhole size={16} />
              Go to My Workspace
            </Link>
            <Link to="/" className="ui-btn-secondary">
              Return Home
            </Link>
          </div>
        </div>
      </div>
    );
  }

  return children;
}

export default ProtectedRoute;
