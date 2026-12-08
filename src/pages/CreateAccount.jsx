import { Link } from "react-router-dom";
import Navbar from "../components/Navbar";

const accountTypes = [
  {
    name: "Company",
    description: "Set up your organization and manage workplace wellness programs.",
    action: "Create company account",
    path: "/create-company",
  },
  {
    name: "Leader",
    description: "Find wellness tools, events, and guides for your team.",
    action: "Create leader account",
    path: "/create-leader",
  },
  {
    name: "Employee",
    description: "Use your Smart ID to access workplace wellness resources and benefits.",
    action: "Activate employee account",
    path: "/create-employee",
  },
];

export default function CreateAccount() {
  return (
    <>
      <Navbar />
      <main className="create-account-page">
        <div className="create-account-container academy-entry">
          <header className="academy-intro">
            <h1 className="create-heading">Smart Employee Academy</h1>
            <p>Choose an account to get started with workplace wellness.</p>
          </header>

          <ul className="account-cards" aria-label="Account types">
            {accountTypes.map(({ name, description, action, path }) => (
              <li className="account-card" key={name}>
                <h2>{name}</h2>
                <p>{description}</p>
                <Link to={path}>
                  {action} <span aria-hidden="true">→</span>
                </Link>
              </li>
            ))}
          </ul>

          <p className="already-account">
            Already have an account? <Link to="/sign-in">Sign in</Link>
          </p>
        </div>
      </main>
    </>
  );
}
