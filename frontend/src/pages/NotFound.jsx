import { Link } from "react-router-dom";
import { ArrowLeft, FileSearch } from "lucide-react";

function NotFound() {
  return (
    <section className="ui-guard-screen">
      <div className="ui-guard-card">
        <div className="ui-guard-icon ui-guard-icon--neutral">
          <FileSearch size={32} />
        </div>
        <h1>404 - Page Not Found</h1>
        <p>
          The page you requested does not exist or may have been moved. Return
          to the UEMSSRS home page or submit a confidential report.
        </p>
        <div className="ui-guard-actions">
          <Link to="/" className="ui-btn-primary">
            <ArrowLeft size={16} />
            Return to Home
          </Link>
          <Link to="/report" className="ui-btn-secondary">
            Submit a Report
          </Link>
        </div>
      </div>
    </section>
  );
}

export default NotFound;
