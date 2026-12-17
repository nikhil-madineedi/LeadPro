import { useState } from 'react';
import { MapPin, UserCheck } from 'lucide-react';
import RegionsPage from './RegionsPage';
import RegionalHeadsPage from './RegionalHeadsPage';

export default function RegionalManagementPage() {
  const [tab, setTab] = useState('regions');

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center gap-2 border-b border-slate-200 pb-3">
        <button
          type="button"
          onClick={() => setTab('regions')}
          className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition-colors ${
            tab === 'regions'
              ? 'bg-blue-600 text-white shadow-sm'
              : 'bg-white text-slate-600 ring-1 ring-slate-200 hover:bg-slate-50'
          }`}
        >
          <MapPin className="h-4 w-4" />
          Regions & Routing
        </button>
        <button
          type="button"
          onClick={() => setTab('heads')}
          className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition-colors ${
            tab === 'heads'
              ? 'bg-blue-600 text-white shadow-sm'
              : 'bg-white text-slate-600 ring-1 ring-slate-200 hover:bg-slate-50'
          }`}
        >
          <UserCheck className="h-4 w-4" />
          Regional Heads
        </button>
      </div>

      {tab === 'regions' ? <RegionsPage /> : <RegionalHeadsPage />}
    </div>
  );
}
