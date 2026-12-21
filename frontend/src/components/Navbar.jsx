import { NavLink, Link } from "react-router-dom";
import { Menu, X } from "lucide-react";
import { useState } from "react";
import { useAuth } from "../context/AuthContext";
import { getDefaultHomeForUser, isStaffUser } from "../services/roleUtils";
import "../styles/navbar.css";

function Navbar() {
  const [menuOpen, setMenuOpen] = useState(false);
  const { isAuthenticated, user } = useAuth();

  const closeMenu = () => {
    setMenuOpen(false);
  };

  const showPortalLink = isAuthenticated && isStaffUser(user);

  return (
    <header className="navbar">
      <div className="navbar-container">
        <Link to="/" className="brand" onClick={closeMenu}>
          <img
            src="/images/bdu-logo.png"
            alt="Bahir Dar University Logo"
            className="university-logo"
          />
          <div className="brand-text">
            <h2>UEMSSRS</h2>
            <span>Bahir Dar University</span>
          </div>
        </Link>

        <button
          type="button"
          className="menu-toggle"
          onClick={() => setMenuOpen(!menuOpen)}
          aria-label="Toggle navigation"
          aria-expanded={menuOpen}
        >
          {menuOpen ? <X size={25} /> : <Menu size={25} />}
        </button>

        <nav className={`nav-links ${menuOpen ? "active" : ""}`}>
          <NavLink to="/" end onClick={closeMenu}>
            Home
          </NavLink>

          <NavLink to="/about" onClick={closeMenu}>
            About
          </NavLink>

          <NavLink to="/report" onClick={closeMenu}>
            Submit Report
          </NavLink>

          <NavLink to="/track-case" onClick={closeMenu}>
            Track Case
          </NavLink>

          <NavLink
            to={showPortalLink ? getDefaultHomeForUser(user) : "/login"}
            className="nav-login-button"
            onClick={closeMenu}
          >
            {showPortalLink ? "Officer Portal" : "Login"}
          </NavLink>
        </nav>
      </div>
    </header>
  );
}

export default Navbar;
