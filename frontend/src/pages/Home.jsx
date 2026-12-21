
import { Link } from "react-router-dom";
import {
  ShieldCheck,
  LockKeyhole,
  FileCheck,
  Search,
  ArrowRight,
  Users,
} from "lucide-react";

import GalleryPreview from "../components/GalleryPreview";

function Home() {
  return (
    <div className="home-page">

      {/* Hero Section */}
      <section className="hero">
        <div className="hero-content">

          <span className="hero-label">
            <ShieldCheck size={16} />
            Bahir Dar University Safeguarding Platform
          </span>

          <h1>
            Bahir Dar University
            <br />
            <span>Your Voice Matters.</span>
          </h1>

          <p>
            The University Ethics, Misconduct and
            Safeguarding Reporting System provides
            a confidential channel for the Bahir Dar
            University community to report harassment,
            discrimination, abuse, corruption and
            other misconduct.
          </p>

          <div className="hero-buttons">
            <Link to="/report" className="btn-primary">
              Submit a Report
              <ArrowRight size={18} />
            </Link>

            <Link to="/track-case" className="btn-secondary">
              Track My Case
            </Link>
          </div>

          <div className="privacy-note">
            <LockKeyhole size={17} />
            Your information is handled with care.
          </div>

        </div>

        <div className="hero-visual">
          <div className="hero-icon">
            <ShieldCheck size={110} strokeWidth={1.3} />
          </div>

          <h2>Safe. Secure. Confidential.</h2>

          <p>
            A trusted reporting channel for
            the university community.
          </p>
        </div>
      </section>

      {/* Features Section */}
      <section className="features-section">

        <div className="section-heading">
          <span>OUR PLATFORM</span>
          <h2>How can we help you?</h2>

          <p>
            Choose the service you need.
            Your concerns deserve attention.
          </p>
        </div>

        <div className="features-grid">

          <div className="feature-card">
            <div className="feature-icon">
              <FileCheck size={30} />
            </div>

            <h3>Submit a Report</h3>

            <p>
              Report harassment, discrimination,
              abuse, corruption or other misconduct.
            </p>

            <Link to="/report">
              Submit now <ArrowRight size={16} />
            </Link>
          </div>

          <div className="feature-card">
            <div className="feature-icon">
              <Search size={30} />
            </div>

            <h3>Track Your Case</h3>

            <p>
              Use your case reference number to
              check the progress of your report.
            </p>

            <Link to="/track-case">
              Track case <ArrowRight size={16} />
            </Link>
          </div>

          <div className="feature-card">
            <div className="feature-icon">
              <Users size={30} />
            </div>

            <h3>Officer Portal</h3>

            <p>
              Authorized safeguarding officers
              can access and manage assigned cases.
            </p>

            <Link to="/login">
              Officer login <ArrowRight size={16} />
            </Link>
          </div>

        </div>
      </section>

      {/* University Gallery Section */}
      <GalleryPreview />

      {/* Privacy Section */}
      <section className="privacy-section">

        <div className="privacy-icon">
          <LockKeyhole size={38} />
        </div>

        <div>
          <h2>Your privacy is important</h2>

          <p>
            The reporting platform supports anonymous
            and identified reports. Access to confidential
            case information is restricted to authorized
            personnel.
          </p>
        </div>

      </section>

    </div>
  );
}

export default Home;
