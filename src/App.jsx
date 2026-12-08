import { BrowserRouter, Routes, Route } from 'react-router-dom';
import RequireRole from './components/RequireRole';
import ForgotSmartId from './pages/ForgotSmartID';
import AccommodationsBenefits from './pages/AccommodationsBenefits';
import EmployeeManagement from './pages/EmployeeManagement';

import ExecutiveDashboard from './pages/ExecutiveDashboard';
import WellnessEvents from './pages/WellnessEvents';
import WellnessChat from './pages/WellnessChat';
import Surveys from './pages/Surveys';
import ContactUs from './pages/ContactUs';
import EducationMaterials from './pages/EducationMaterials';

import CreateAccount from './pages/CreateAccount';
import CompanyAccount from './pages/CompanyAccount';
import LeaderAccount from './pages/LeaderAccount';
import EmployeeAccount from './pages/EmployeeAccount';
import SignIn from './pages/SignIn';

import CompanyDashboard from './pages/CompanyDashboard';
import LeaderDashboard from './pages/LeaderDashboard';
import EmployeeDashboard from './pages/EmployeeDashboard';
import EmployeeWallet from './pages/EmployeeWallet';
import AdminDashboard from './pages/AdminDashboard';

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<CreateAccount />} />
        <Route path="/employee-management" element={
          <RequireRole roles={['company_admin']}><EmployeeManagement /></RequireRole>
        } />
        <Route path="/executive-dashboard" element={
          <RequireRole roles={['executive_sponsor']}><ExecutiveDashboard /></RequireRole>
        } />
        <Route path="/accommodations-benefits" element={
          <RequireRole><AccommodationsBenefits /></RequireRole>
        } />
        <Route path="/wellness-events" element={
          <RequireRole><WellnessEvents /></RequireRole>
        } />
        <Route path="/wellness-chat" element={
          <RequireRole roles={['employee', 'leader', 'company_admin']}><WellnessChat /></RequireRole>
        } />
        <Route path="/surveys" element={<RequireRole><Surveys /></RequireRole>} />
        <Route path="/contact" element={<ContactUs />} />
        <Route path="/education-materials" element={
          <RequireRole><EducationMaterials /></RequireRole>
        } />

        <Route path="/create-account" element={<CreateAccount />} />
        <Route path="/create-company" element={<CompanyAccount />} />
        <Route path="/create-leader" element={<LeaderAccount />} />
        <Route path="/create-employee" element={<EmployeeAccount />} />
        <Route path="/sign-in" element={<SignIn />} />
        <Route path="/forgot-smart-id" element={<ForgotSmartId />} />

        {/* Each dashboard shows real data, so only its own role can open it */}
        <Route path="/company-dashboard" element={
          <RequireRole roles={['company_admin']}><CompanyDashboard /></RequireRole>
        } />
        <Route path="/leader-dashboard" element={
          <RequireRole roles={['leader']}><LeaderDashboard /></RequireRole>
        } />
        <Route path="/wallet" element={
            <RequireRole roles={['employee']}><EmployeeWallet /></RequireRole>
          } />
          <Route path="/employee-dashboard" element={
          <RequireRole roles={['employee']}><EmployeeDashboard /></RequireRole>
        } />
        {/* Sprint 3: system analytics for the Smart Wellness Admin (story #14) */}
        <Route path="/admin-dashboard" element={
          <RequireRole roles={['smart_wellness_admin']}><AdminDashboard /></RequireRole>
        } />

      </Routes>
    </BrowserRouter>
  );
}
