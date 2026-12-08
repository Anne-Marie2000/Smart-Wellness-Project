import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { apiRequest } from '../api';
import Navbar from '../components/Navbar';

export default function EmployeeWallet() {
  const [profile, setProfile] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    apiRequest('GET', '/api/auth/me')
      .then(data => { if (active) setProfile(data); })
      .catch(err => { if (active) setError(err.message); });
    return () => { active = false; };
  }, []);

  return (
    <>
      <Navbar />
      <main className="dashboard-container wallet-page">
        <header className="dashboard-heading">
          <h1>My Wallet</h1>
          <p>Your Academy membership and workplace benefits.</p>
        </header>
        {error && <p className="form-error" role="alert">{error}</p>}
        {!profile && !error && <p role="status">Loading your wallet…</p>}
        {profile && (
          <section className="wallet-membership" aria-labelledby="wallet-member">
            <p>Smart Employee Academy</p>
            <h2 id="wallet-member">{profile.full_name}</h2>
            <p>{profile.company_name || 'Employee member'}</p>
          </section>
        )}
        <section className="dashboard-card wallet-actions" aria-labelledby="wallet-support">
          <h2 id="wallet-support">Your access and benefits</h2>
          <ul className="resource-links">
            <li><Link to="/forgot-smart-id"><span><strong>Find your Smart ID</strong><small>Get help locating the ID you use to sign in</small></span><span aria-hidden="true">→</span></Link></li>
            <li><Link to="/accommodations-benefits"><span><strong>View workplace benefits</strong><small>Browse resources and support from your employer</small></span><span aria-hidden="true">→</span></Link></li>
          </ul>
        </section>
      </main>
    </>
  );
}
