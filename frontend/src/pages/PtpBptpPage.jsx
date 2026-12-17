import { useState } from 'react';
import { Handshake, AlertTriangle } from 'lucide-react';
import PtpManagementPage from './PtpManagementPage';
import BptpManagementPage from './BptpManagementPage';

export default function PtpBptpPage() {
  const [tab, setTab] = useState('ptp');

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center gap-2 border-b border-slate-200 pb-3">
        <button
          type="button"
          onClick={() => setTab('ptp')}
          className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition-colors ${
            tab === 'ptp'
              ? 'bg-blue-600 text-white shadow-sm'
              : 'bg-white text-slate-600 ring-1 ring-slate-200 hover:bg-slate-50'
          }`}
        >
          <Handshake className="h-4 w-4" />
          PTP Management
        </button>
        <button
          type="button"
          onClick={() => setTab('bptp')}
          className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition-colors ${
            tab === 'bptp'
              ? 'bg-rose-600 text-white shadow-sm'
              : 'bg-white text-slate-600 ring-1 ring-slate-200 hover:bg-slate-50'
          }`}
        >
          <AlertTriangle className="h-4 w-4" />
          BPTP History & Verification
        </button>
      </div>

      {tab === 'ptp' ? <PtpManagementPage /> : <BptpManagementPage />}
    </div>
  );
}
