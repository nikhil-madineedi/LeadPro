import { useState } from 'react';
import { Activity, Save } from 'lucide-react';
import PageHeader from '../components/PageHeader';
import { useAppData } from '../context/AppDataContext';
import { extractApiError, fetchHealth } from '../services/api';

export default function SettingsPage() {
  const { currentUser, notify } = useAppData();
  const [defaultPageSize, setDefaultPageSize] = useState(
    Number(localStorage.getItem('crm_page_size')) || 25
  );
  const [healthResult, setHealthResult] = useState(null);
  const [checking, setChecking] = useState(false);

  const handleSavePrefs = () => {
    localStorage.setItem('crm_page_size', String(defaultPageSize));
    notify(`Default customer table page size saved (${defaultPageSize}).`);
  };

  const handleHealthCheck = async () => {
    setChecking(true);
    try {
      const data = await fetchHealth();
      setHealthResult(data);
      notify(`Backend connected (${data.database} ${data.databaseVersion || ''}).`);
    } catch (err) {
      setHealthResult({ status: 'DOWN', database: extractApiError(err, 'Backend unreachable on :8080') });
      notify('Could not reach Spring Boot /api/health endpoint.', 'error');
    } finally {
      setChecking(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Settings"
        subtitle="Display preferences and live Spring Boot + MySQL connectivity check"
      />

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <h3 className="text-base font-semibold text-slate-900">Display &amp; Table Preferences</h3>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">
              Default Customer Table Page Size
            </label>
            <select
              value={defaultPageSize}
              onChange={(e) => setDefaultPageSize(Number(e.target.value))}
              className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
            >
              {[10, 25, 50, 100].map((opt) => (
                <option key={opt} value={opt}>{opt} records per page</option>
              ))}
            </select>
          </div>
          <button
            type="button"
            onClick={handleSavePrefs}
            className="inline-flex items-center gap-2 rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700"
          >
            <Save className="h-4 w-4" /> Save Preferences
          </button>
        </div>

        <div className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <h3 className="text-base font-semibold text-slate-900">Backend &amp; MySQL Connectivity</h3>
          <p className="text-xs text-slate-500">
            Operating Mode: <span className="font-semibold text-slate-800">{currentUser.fullName}</span> (Organization Head • Single Console)
          </p>
          <button
            type="button"
            onClick={handleHealthCheck}
            disabled={checking}
            className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            <Activity className="h-4 w-4 text-blue-600" />
            {checking ? 'Checking...' : 'Test /api/health'}
          </button>
          {healthResult && (
            <pre className="overflow-x-auto rounded-lg bg-slate-900 p-3 text-xs text-emerald-300">
              {JSON.stringify(healthResult, null, 2)}
            </pre>
          )}
        </div>
      </div>
    </div>
  );
}
