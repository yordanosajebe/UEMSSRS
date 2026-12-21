import { Link } from "react-router-dom";
import {
  ArrowRight,
  ArrowUpRight,
  ClipboardCheck,
  LockKeyhole,
  Mail,
  MapPin,
  Phone,
  Scale,
  ShieldCheck,
} from "lucide-react";
import "../styles/uemssrs-footer.css";

const quickLinks = [
  { label: "Home", to: "/" },
  { label: "About Us", to: "/about" },
  { label: "Report Incident", to: "/report" },
  { label: "Track Report", to: "/track-case" },
];

const reportingLinks = [
  { label: "How to Report", to: "/report" },
  { label: "Confidentiality", to: "/about" },
  { label: "Reporting Guidelines", to: "/report" },
];

const trustItems = [
  {
    icon: ShieldCheck,
    title: "Confidential Reporting",
    description: "Choose anonymous or confidential identified reporting.",
  },
  {
    icon: LockKeyhole,
    title: "Controlled Information Access",
    description: "Case details are limited to authorized university officers.",
  },
  {
    icon: Scale,
    title: "Structured Review",
    description: "A documented process supports consistent consideration of concerns.",
  },
  {
    icon: ClipboardCheck,
    title: "Responsible Case Management",
    description: "Cases are assigned and tracked through recorded status updates.",
  },
];

function FooterLink({ to, children }) {
  return (
    <Link className="uemssrs-footer__link" to={to}>
      <span>{children}</span>
      <ArrowRight size={14} aria-hidden="true" />
    </Link>
  );
}

function Footer() {
  return (
    <footer className="uemssrs-footer" aria-label="UEMSSRS information">
      <div className="uemssrs-footer__trust-wrap">
        <div className="uemssrs-footer__trust-heading">
          <span className="uemssrs-footer__eyebrow">A considered approach</span>
          <h2>Trust is built into every step.</h2>
          <p>Clear safeguards and careful case handling guide the reporting process.</p>
        </div>
        <div className="uemssrs-footer__trust-grid">
          {trustItems.map(({ icon: Icon, title, description }) => (
            <article className="uemssrs-footer__trust-item" key={title}>
              <span className="uemssrs-footer__trust-icon"><Icon size={19} strokeWidth={1.8} aria-hidden="true" /></span>
              <div>
                <h3>{title}</h3>
                <p>{description}</p>
              </div>
            </article>
          ))}
        </div>
      </div>

      <div className="uemssrs-footer__main">
        <section className="uemssrs-footer__brand-column" aria-labelledby="uemssrs-footer-brand">
          <Link className="uemssrs-footer__brand" to="/" aria-label="UEMSSRS home">
            <img src="/images/bdu-logo.png" alt="Bahir Dar University emblem" />
            <span>
              <strong id="uemssrs-footer-brand">Bahir Dar University</strong>
              <small>UEMSSRS · Ethics &amp; Safeguarding</small>
            </span>
          </Link>
          <p className="uemssrs-footer__summary">
            A secure and confidential platform for reporting ethics violations, misconduct,
            harassment, corruption, and breaches of university policies.
          </p>
          <span className="uemssrs-footer__motto">Wisdom at the Source of the Blue Nile</span>
        </section>

        <nav className="uemssrs-footer__column" aria-label="Quick links">
          <h2>Quick links</h2>
          <ul>{quickLinks.map((item) => <li key={item.to}><FooterLink to={item.to}>{item.label}</FooterLink></li>)}</ul>
        </nav>

        <nav className="uemssrs-footer__column" aria-label="Reporting information">
          <h2>Reporting information</h2>
          <ul>{reportingLinks.map((item) => <li key={item.label}><FooterLink to={item.to}>{item.label}</FooterLink></li>)}</ul>
          <details className="uemssrs-footer__faq">
            <summary>Frequently Asked Questions</summary>
            <p>Reports may be submitted anonymously or with confidential contact details. Use your case reference to follow an update.</p>
            <Link to="/track-case">Go to case tracking <ArrowUpRight size={13} aria-hidden="true" /></Link>
          </details>
        </nav>

        <section className="uemssrs-footer__column uemssrs-footer__contact" aria-labelledby="uemssrs-footer-contact">
          <h2 id="uemssrs-footer-contact">Contact &amp; support</h2>
          <p className="uemssrs-footer__contact-line"><MapPin size={16} aria-hidden="true" /><span>Bahir Dar University<br />Bahir Dar, Amhara, Ethiopia</span></p>
          <a className="uemssrs-footer__contact-line" href="tel:+251583206059"><Phone size={16} aria-hidden="true" /><span>+251 583 20 6059</span></a>
          <a className="uemssrs-footer__contact-line" href="mailto:bduinfo@bdu.edu.et"><Mail size={16} aria-hidden="true" /><span>bduinfo@bdu.edu.et</span></a>
          <a className="uemssrs-footer__official" href="https://www.bdu.edu.et/contact" target="_blank" rel="noreferrer">
            University website <ArrowUpRight size={14} aria-hidden="true" />
          </a>
        </section>
      </div>

      <div className="uemssrs-footer__bottom">
        <p>© 2026 Bahir Dar University.</p>
        <p>UEMSSRS – Ethics &amp; Misconduct Reporting System</p>
        <div className="uemssrs-footer__legal" aria-label="Legal information">
          <span>Privacy Policy</span>
          <span>Terms of Use</span>
        </div>
      </div>
    </footer>
  );
}

export default Footer;
