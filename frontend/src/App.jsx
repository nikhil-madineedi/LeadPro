import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AppDataProvider } from './context/AppDataContext';
import DashboardLayout from './layouts/DashboardLayout';
import DashboardPage from './pages/DashboardPage';
import CustomersPage from './pages/CustomersPage';
import CustomerDetailPage from './pages/CustomerDetailPage';
import RegionalManagementPage from './pages/RegionalManagementPage';
import DailyLogbookPage from './pages/DailyLogbookPage';
import PaymentsPage from './pages/PaymentsPage';
import PtpBptpPage from './pages/PtpBptpPage';
import FollowUpsPage from './pages/FollowUpsPage';
import OcbcReportPage from './pages/OcbcReportPage';
import UploadExcelPage from './pages/UploadExcelPage';
import ReportsPage from './pages/ReportsPage';
import ImportHistoryPage from './pages/ImportHistoryPage';
import SettingsPage from './pages/SettingsPage';

export default function App() {
  return (
    <AppDataProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<DashboardLayout />}>
            <Route index element={<DashboardPage />} />
            <Route path="customers" element={<CustomersPage />} />
            <Route path="customers/:id" element={<CustomerDetailPage />} />
            <Route path="regions" element={<RegionalManagementPage />} />
            <Route path="regional-heads" element={<Navigate to="/regions" replace />} />
            <Route path="logbook" element={<DailyLogbookPage />} />
            <Route path="payments" element={<PaymentsPage />} />
            <Route path="ptp-bptp" element={<PtpBptpPage />} />
            <Route path="ptp" element={<Navigate to="/ptp-bptp" replace />} />
            <Route path="bptp" element={<Navigate to="/ptp-bptp" replace />} />
            <Route path="followups" element={<FollowUpsPage />} />
            <Route path="ocbc-report" element={<OcbcReportPage />} />
            <Route path="upload" element={<UploadExcelPage />} />
            <Route path="reports" element={<ReportsPage />} />
            <Route path="import-history" element={<ImportHistoryPage />} />
            <Route path="email-automation" element={<Navigate to="/upload" replace />} />
            <Route path="settings" element={<SettingsPage />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Route>
        </Routes>
      </BrowserRouter>
    </AppDataProvider>
  );
}
