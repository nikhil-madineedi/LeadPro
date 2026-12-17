import { NavLink } from 'react-router-dom';
import {
  LayoutDashboard,
  Users,
  MapPin,
  BookOpen,
  IndianRupee,
  Handshake,
  CalendarClock,
  TrendingUp,
  FileSpreadsheet,
  Download,
  History,
  Settings,
  ShieldCheck,
  X,
} from 'lucide-react';
import { useAppData } from '../context/AppDataContext';

const navItems = [
  { to: '/', label: 'Dashboard', icon: LayoutDashboard, end: true },
  { to: '/customers', label: 'Customers', icon: Users },
  { to: '/regions', label: 'Regional Management', icon: MapPin },
  { to: '/logbook', label: 'Daily Activities', icon: BookOpen },
  { to: '/payments', label: 'Payments', icon: IndianRupee },
  { to: '/ptp-bptp', label: 'PTP & BPTP', icon: Handshake },
  { to: '/followups', label: 'Follow-ups', icon: CalendarClock },
  { to: '/ocbc-report', label: 'OCBC NPA Reports', icon: TrendingUp },
  { to: '/upload', label: 'Excel Upload', icon: FileSpreadsheet },
  { to: '/reports', label: 'Download Reports', icon: Download },
  { to: '/import-history', label: 'Import History', icon: History },
  { to: '/settings', label: 'Settings', icon: Settings },
];

export default function Sidebar({ isOpen, onClose }) {
  const { currentUser } = useAppData();

  return (
    <>
      {isOpen && (
        <div
          className="fixed inset-0 z-30 bg-slate-900/50 lg:hidden"
          onClick={onClose}
        />
      )}

      <aside
        className={`fixed inset-y-0 left-0 z-40 flex w-64 flex-col bg-[#0F2342] text-slate-100 transition-transform duration-200 lg:static lg:translate-x-0 ${
          isOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="flex h-16 items-center justify-between border-b border-slate-700/60 px-5">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-blue-600 text-white shadow-sm">
              <ShieldCheck className="h-5 w-5" />
            </div>
            <div>
              <p className="text-sm font-semibold tracking-tight text-white">FinRecover CRM</p>
              <p className="text-[11px] text-slate-400">Head Operations Portal</p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="rounded-md p-1 text-slate-400 hover:bg-slate-800 hover:text-white lg:hidden"
            aria-label="Close navigation"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <nav className="flex-1 space-y-1 overflow-y-auto px-3 py-4">
          {navItems.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                onClick={onClose}
                className={({ isActive }) =>
                  `flex items-center gap-3 rounded-lg px-3.5 py-2.5 text-sm font-medium transition-colors ${
                    isActive
                      ? 'bg-blue-600 text-white shadow-sm'
                      : 'text-slate-300 hover:bg-slate-800/80 hover:text-white'
                  }`
                }
              >
                <Icon className="h-4 w-4 shrink-0" />
                <span>{item.label}</span>
              </NavLink>
            );
          })}
        </nav>

        <div className="border-t border-slate-700/60 p-4">
          <div className="rounded-lg bg-slate-800/70 px-3.5 py-3">
            <p className="text-xs font-medium text-slate-200">{currentUser.fullName}</p>
            <p className="mt-0.5 text-[11px] text-slate-400">
              Organization Head • Single Console
            </p>
          </div>
        </div>
      </aside>
    </>
  );
}
