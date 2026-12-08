import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import Navbar from "../components/Navbar";
import UpcomingEvents from "../components/UpcomingEvents";
import { apiRequest } from "../api";

// Employee dashboard.
// Data comes from MySQL through the backend:
// Shows resources and activities for the employee's company.

function EmployeeDashboard() {
  const navigate = useNavigate();
  const [profile, setProfile] = useState(null);
  const [guides, setGuides] = useState([]);
  const [error, setError] = useState("");

  // Load once when the page opens
  useEffect(() => {
    apiRequest("GET", "/api/auth/me").then(data => setProfile(data)).catch(err => setError(err.message));
    apiRequest("GET", "/api/resources?audience=employee").then(data => setGuides(data.resources)).catch(err => setError(err.message));
  }, []);

  // "Emma Employee" -> "Emma"
  const firstName = profile ? profile.full_name.split(" ")[0] : "";

  return (
    <div className="dashboard-page">
      <Navbar />

      <main className="dashboard-container employee-dashboard">
        {error && <p className="form-error" role="alert">{error}</p>}
        <section className="employee-heading">
          <p className="card-label">YOUR WELLNESS</p>

          <h1>Hi {firstName}, glad you're here.</h1>

          <p>Today's a good day for something small and kind.</p>

          <div className="heading-buttons">
            <button onClick={() => navigate("/wellness-chat")}>Ask AI</button>
            <button onClick={() => navigate("/contact")}>Ask About Coaching</button>
          </div>
        </section>

        <section className="employee-top-grid">
          <div className="dashboard-card wallet-card">
            <p className="card-label">WORKPLACE SUPPORT</p>
            <h2>Your Benefits</h2>
            <p>Find the accommodations and benefits available through your employer.</p>
            <button className="text-button" onClick={() => navigate("/accommodations-benefits")}>View Benefits →</button>
          </div>

          <div className="dashboard-card recommended-card">
            <p className="card-label">FOR YOU</p>
            <h2>Recommended for You</h2>

            {guides.length === 0 && <p>No guides yet.</p>}

            {/* show the first 2 guides */}
            {guides.slice(0, 2).map(guide => (
              <div className="recommendation" key={guide.id}>
                <h3>{guide.title}</h3>
                <p>{guide.category}</p>
                {guide.media_url ? (
                      <a className="text-button" href={guide.media_url} target="_blank" rel="noopener noreferrer">
                        {guide.media_type === 'video' ? 'Watch video' : 'Open PDF'} <span aria-hidden="true">↗</span>
                      </a>
                    ) : (
                      <button onClick={() => navigate("/education-materials")}>Read guide →</button>
                    )}
              </div>
            ))}
          </div>
        </section>

        <section className="dashboard-grid employee-grid">
          <div className="dashboard-card ai-card">
            <p className="card-label">PERSONAL SUPPORT</p>
            <h2>AI Wellness Assistant</h2>
            <p>Ask questions and find wellness resources based on what you need today.</p>
            <button className="dashboard-action-button" onClick={() => navigate("/wellness-chat")}>
              Ask the Wellness Assistant
            </button>
          </div>

          <div className="dashboard-card">
            <p className="card-label">UPCOMING</p>
            <h2>Upcoming Events</h2>
            <UpcomingEvents />
          </div>

          <div className="dashboard-card">
            <p className="card-label">SURVEYS</p>
            <h2>Required Surveys</h2>
            <p>Share feedback about your workplace wellness experience.</p>
            <button className="text-button" onClick={() => navigate("/surveys")}>Start Survey →</button>
          </div>

          <div className="dashboard-card resources-card">
            <p className="card-label">LEARN &amp; EXPLORE</p>
            <h2>Resources Library</h2>

            <div className="resources-grid">
              <div>
                <h3>Menopause &amp; Midlife</h3>
                <p>Articles, guides, and educational resources.</p>
                <button onClick={() => navigate("/education-materials")}>Explore →</button>
              </div>

              <div>
                <h3>Accommodations &amp; Benefits</h3>
                <p>Support and benefits at your workplace.</p>
                <button onClick={() => navigate("/accommodations-benefits")}>Explore →</button>
              </div>

              <div>
                <h3>Wellness Events</h3>
                <p>Workshops and sessions you can join.</p>
                <button onClick={() => navigate("/wellness-events")}>Explore →</button>
              </div>
            </div>
          </div>
        </section>
      </main>
    </div>
  );
}

export default EmployeeDashboard;
