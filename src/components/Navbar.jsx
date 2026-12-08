
import { useEffect, useState } from "react";
import { Link, NavLink, useLocation, useNavigate } from "react-router-dom";
import { apiRequest, getRole, signOut } from "../api";
import { dashboardFor } from "../roles";

function Navbar() {
  const navigate = useNavigate();
  const location = useLocation();
  const role = getRole(); // null if nobody is signed in
  const [userName, setUserName] = useState("");

  // If someone is signed in, ask the backend for their real name
  // (GET /api/auth/me reads it from the users table in MySQL)
  useEffect(() => {
    if (getRole()) {
      apiRequest("GET", "/api/auth/me")
        .then(data => setUserName(data.full_name))
        .catch(() => setUserName(""));
    }
  }, []);

  function handleSignOut() {
    signOut();
    navigate("/sign-in");
  }

  return (
    <header className={role ? "navbar" : "navbar navbar-public"}>
      <div className="nav-container">

        <Link to="/" className="logo">
          <img src="/smart-wellness-logo.png" alt="Smart Wellness Canada" />
        </Link>

        {role && (
          <nav className="nav-links" aria-label="Main navigation">
            <NavLink to={dashboardFor(role)}>Dashboard</NavLink>
            {role === 'employee' && <NavLink to="/wallet">Wallet</NavLink>}
            {role === "company_admin" && (
              <NavLink to="/employee-management">Employees</NavLink>
            )}
            <NavLink to="/wellness-events">Events</NavLink>
            {role !== "smart_wellness_admin" && (
              <NavLink to="/accommodations-benefits">Benefits</NavLink>
            )}
            <NavLink to="/education-materials">Education</NavLink>
            <NavLink to="/surveys">Surveys</NavLink>
            <NavLink to="/contact">Contact</NavLink>
          </nav>
        )}

        {role && (
          <details key={location.pathname} className="mobile-menu">
            <summary>Menu</summary>

            <nav>
              <NavLink to={dashboardFor(role)}>Dashboard</NavLink>
            {role === 'employee' && <NavLink to="/wallet">Wallet</NavLink>}
              {role === "company_admin" && (
                <NavLink to="/employee-management">Employees</NavLink>
              )}
              <NavLink to="/wellness-events">Events</NavLink>
              {role !== "smart_wellness_admin" && (
                <NavLink to="/accommodations-benefits">Benefits</NavLink>
              )}
              <NavLink to="/education-materials">Education</NavLink>
              <NavLink to="/surveys">Surveys</NavLink>
              <NavLink to="/contact">Contact</NavLink>
            </nav>
          </details>
        )}

        <div className="nav-actions">
          {role ? (
            <>
              {/* the signed-in person's real name */}
              {userName && <span className="nav-user">Hi, {userName}</span>}

              <button type="button" className="nav-btn" onClick={handleSignOut}>
                Sign Out
              </button>
            </>
          ) : (
            <>
              <NavLink to="/" end className="nav-home">Home</NavLink>
              <Link to="/sign-in" className="nav-btn">
                Sign In
              </Link>

              <Link to="/contact" className="nav-btn">
                Contact Us
              </Link>
            </>
          )}
        </div>
      </div>
    </header>
  );
}

export default Navbar;
