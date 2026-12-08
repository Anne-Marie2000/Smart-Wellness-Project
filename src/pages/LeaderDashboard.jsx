import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import Navbar from "../components/Navbar";
import EventChart from "../components/EventChart";
import UpcomingEvents from "../components/UpcomingEvents";
import { apiRequest } from "../api";

// Leader dashboard.
// Data comes from MySQL through the backend:
// Resources and events are shared with employees.

function LeaderDashboard() {
  const navigate = useNavigate();
  const [profile, setProfile] = useState(null);
  const [guides, setGuides] = useState([]);
  const [error, setError] = useState("");

  // Load once when the page opens
  useEffect(() => {
    apiRequest("GET", "/api/auth/me").then(data => setProfile(data)).catch(err => setError(err.message));
    apiRequest("GET", "/api/resources?audience=manager").then(data => setGuides(data.resources)).catch(err => setError(err.message));
  }, []);

  // "Lee Leader" -> "Lee"
  const firstName = profile ? profile.full_name.split(" ")[0] : "";

  return (
    <div className="dashboard-page">
      <Navbar />

      <main className="dashboard-container leader-dashboard">
        {error && <p className="form-error" role="alert">{error}</p>}
        <section className="dashboard-heading">
          <h1>Welcome back, {firstName}.</h1>
          <p>{profile ? profile.company_name : ""} · Leader dashboard</p>
        </section>

        <nav className="leader-shortcuts" aria-label="Leader shortcuts">
            <Link to="/surveys">
              <span><strong>Surveys</strong><small>Open your team’s wellness check-ins</small></span>
              <span aria-hidden="true">→</span>
            </Link>
            <Link to="/wellness-events">
              <span><strong>Events</strong><small>Browse workshops to share with your team</small></span>
              <span aria-hidden="true">→</span>
            </Link>
            <Link to="/education-materials">
              <span><strong>Leader resources</strong><small>Find guides for team conversations</small></span>
              <span aria-hidden="true">→</span>
            </Link>
          </nav>

          <section className="dashboard-grid leader-grid">
          <div className="dashboard-card">
            <p className="card-label">UPCOMING</p>
            <h2>Webinars &amp; Events</h2>
            <UpcomingEvents />
          </div>

          <div className="dashboard-card">
            <p className="card-label">LEADER TOOLS</p>
            <h2>Guides &amp; Scripts</h2>

            <div className="resource-list">
              {guides.length === 0 && <p>No guides yet.</p>}

              {guides.slice(0, 3).map(guide => (
                <div className="resource-item" key={guide.id}>
                  <h3>{guide.title}</h3>
                  <p>{guide.category}</p>
                  <button onClick={() => navigate("/education-materials")}>Open Guide →</button>
                </div>
              ))}
            </div>
          </div>

          <section className="dashboard-card benefits-card" aria-labelledby="leader-support">
              <h2 id="leader-support">Benefits and support</h2>
              <ul className="resource-links">
                <li><Link to="/contact"><span><strong>Wellness coaching</strong><small>Contact Smart Wellness about coaching for your team</small></span><span aria-hidden="true">→</span></Link></li>
                <li><Link to="/accommodations-benefits"><span><strong>Workplace benefits</strong><small>See what support your team can access</small></span><span aria-hidden="true">→</span></Link></li>
              </ul>
            </section>
          </section>

        <section className="dashboard-card" style={{ marginTop: "24px" }}>
          <p className="card-label">ENGAGEMENT</p>
          <h2>People Who Joined Each Event</h2>
          <EventChart />
        </section>
      </main>
    </div>
  );
}

export default LeaderDashboard;
