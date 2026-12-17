import { useState } from 'react';
import { Outlet, useLocation } from 'react-router-dom';
import { CheckCircle2, AlertCircle, WifiOff } from 'lucide-react';
import Sidebar from '../components/Sidebar';
import TopBar from '../components/TopBar';
import { useAppData } from '../context/AppDataContext';

const routeMeta = [
  { match: /^\/$/, title: 'Head Operations Dashboard', subtitle: 'Consolidated N1/N2/N3 portfolio, collections, PTP/BPTP, caller performance, and OCBC snapshot' },
  { match: /^\/customers$/, title: 'Customers', subtitle: 'Search, filter N1/N2/N3 buckets & payment status, view assignments, and export' },
  { match: /^\/customers\/.+/, title: 'Customer Profile', subtitle: 'Original bank data preserved separately from daily recovery history' },
  { match: /^\/regions$/, title: 'Regional Management', subtitle: 'Manage regions, Regional Head assignments, and region-wise performance' },
  { match: /^\/logbook$/, title: 'Daily Activities', subtitle: 'Append-only customer interactions, dispositions, and call feedback history' },
  { match: /^\/payments$/, title: 'Payments', subtitle: 'Historical customer payment ledger with caller, type, and date filters' },
  { match: /^\/ptp-bptp$/, title: 'PTP & BPTP', subtitle: 'Promise to Pay tracking, partial payments, and Broken Promise verification' },
  { match: /^\/followups$/, title: 'Follow-ups', subtitle: 'Due today, tomorrow, overdue, and upcoming customer follow-ups' },
  { match: /^\/ocbc-report$/, title: 'OCBC NPA Reports', subtitle: 'Auto-generated OCBC NPA Daily Performance and Daily Collection Tracker (MIS)' },
  { match: /^\/upload$/, title: 'Excel Upload', subtitle: 'Main Bank NPA Customer Import & Daily Regional Multi-Sheet Workbook Processor' },
  { match: /^\/reports$/, title: 'Download Reports', subtitle: 'Flexible historical & as-of-date Excel downloads across all modules' },
  { match: /^\/import-history$/, title: 'Import History', subtitle: 'Uploaded workbooks, validation summaries, unmatched row review, and reconciliation' },
  { match: /^\/settings$/, title: 'Settings', subtitle: 'System preferences, backend connection health, and configuration' },
];

export default function DashboardLayout() {
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const { pathname } = useLocation();
  const { toast, backendError, triggerRefresh } = useAppData();

  const meta = routeMeta.find((r) => r.match.test(pathname)) || {
    title: 'FinRecover CRM',
    subtitle: 'Bank Customer Recovery Management System',
  };

  return (
    <div className="flex min-h-screen bg-slate-50 text-slate-900">
      <Sidebar isOpen={sidebarOpen} onClose={() => setSidebarOpen(false)} />

      <div className="flex min-w-0 flex-1 flex-col">
        <TopBar
          title={meta.title}
          subtitle={meta.subtitle}
          onMenuClick={() => setSidebarOpen(true)}
        />

        {backendError && (
          <div className="flex flex-wrap items-center justify-between gap-2 border-b border-rose-200 bg-rose-50 px-4 py-2.5 text-xs text-rose-800 sm:px-6">
            <div className="flex items-center gap-2">
              <WifiOff className="h-4 w-4 shrink-0 text-rose-600" />
              <span>{backendError}</span>
            </div>
            <button
              type="button"
              onClick={triggerRefresh}
              className="rounded-md border border-rose-300 bg-white px-2.5 py-1 font-medium text-rose-700 hover:bg-rose-100"
            >
              Retry Connection
            </button>
          </div>
        )}

        {toast && (
          <div className="fixed bottom-5 right-5 z-50 flex max-w-sm items-center gap-2.5 rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm font-medium text-slate-800 shadow-lg">
            {toast.type === 'error' ? (
              <AlertCircle className="h-4 w-4 shrink-0 text-rose-600" />
            ) : (
              <CheckCircle2 className="h-4 w-4 shrink-0 text-emerald-600" />
            )}
            <span>{toast.message}</span>
          </div>
        )}

        <main className="flex-1 p-4 sm:p-6">
          <div className="mx-auto max-w-[1440px]">
            <Outlet />
          </div>
        </main>
      </div>
    </div>
  );
}
