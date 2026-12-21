import { Link } from "react-router-dom";
import {
  ShieldCheck,
  LockKeyhole,
  UserCheck,
  FileText,
  ClipboardCheck,
  Eye,
  ArrowRight,
  Mail,
} from "lucide-react";
import "../styles/About.css";

function About() {
  const features = [
    {
      icon: <LockKeyhole size={26} />,
      title: "Anonymous & Confidential Reporting",
      description:
        "Supports both anonymous submissions and confidential identified reports so members of the community can speak up safely.",
    },
    {
      icon: <UserCheck size={26} />,
      title: "Restricted Officer Access",
      description:
        "Case details are strictly limited to authorized safeguarding, ethics, and investigation officers.",
    },
    {
      icon: <FileText size={26} />,
      title: "Secure Evidence & Case References",
      description:
        "Supports secure evidence file attachments and generates a unique case reference number for follow-up.",
    },
    {
      icon: <ClipboardCheck size={26} />,
      title: "Case Assignment & Investigation Tracking",
      description:
        "Enables structured case assignment, investigation progress updates, and formal resolution records.",
    },
    {
      icon: <Mail size={26} />,
      title: "Live Email Status Notifications",
      description:
        "Reporters receive automatic emails when their case status changes — from initial review through investigation to resolution — so they always know where their report stands.",
    },
    {
      icon: <Eye size={26} />,
      title: "Audit Logs & Privacy Safeguards",
      description:
        "Maintains full audit logs and strict privacy safeguards to ensure accountability and data protection.",
    },
  ];

  return (
    <div className="about-page">
      {/* Hero Section */}
      <section className="about-hero">
        <div className="about-container">
          <div className="about-hero-top">
            <img
              src="/images/bdu-logo.png"
              alt="Bahir Dar University Logo"
              className="about-bdu-logo"
            />
            <div>
              <span className="about-label">
                <ShieldCheck size={16} />
                Bahir Dar University Safeguarding Platform
              </span>

              <h1>
                About <span>UEMSSRS</span>
              </h1>

              <p className="about-intro">
                The University Ethics, Misconduct and Safeguarding Reporting System
                (UEMSSRS) is a confidential reporting platform for suspected
                harassment, discrimination, abuse, corruption, and other misconduct
                within the Bahir Dar University community.
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* Main Content */}
      <section className="about-content">
        <div className="about-container">
          <h2>About the Platform</h2>
          <p>
            UEMSSRS provides a safe, structured, and accountable channel through
            which students, staff, and community members can report concerns
            relating to ethics, misconduct, and safeguarding — either anonymously
            or confidentially — and track how their case is handled. Every reporter
            who provides an email address receives automatic status update emails at
            each stage of their case.
          </p>

          <h2>Key Features &amp; Safeguards</h2>

          <div className="about-features">
            {features.map((item) => (
              <div className="about-feature" key={item.title}>
                <div className="about-feature-icon">{item.icon}</div>
                <h3>{item.title}</h3>
                <p>{item.description}</p>
              </div>
            ))}
          </div>

          {/* Call to Action */}
          <div className="about-cta">
            <div>
              <h3>Need to report a concern or check a case?</h3>
              <p>
                Submit a new report securely or use your case reference number
                to follow investigation progress.
              </p>
            </div>
            <div className="about-cta-buttons">
              <Link to="/report" className="about-btn-primary">
                Submit a Report <ArrowRight size={17} />
              </Link>
              <Link to="/track-case" className="about-btn-secondary">
                Track Case
              </Link>
            </div>
          </div>
        </div>
      </section>
    </div>
  );
}

export default About;
