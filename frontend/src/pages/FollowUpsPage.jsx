import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { CalendarClock, BookOpen } from 'lucide-react';
import PageHeader from '../components/PageHeader';
import DataTable from '../components/DataTable';
import StatusBadge from '../components/StatusBadge';
import Modal from '../components/Modal';
import { useAppData } from '../context/AppDataContext';
import { createActivityLog, extractApiError, fetchFollowUps } from '../services/api';
import { formatDateValue } from '../utils/formatters';

export default function FollowUpsPage() {
  const { currentUser, refreshVersion, notify } = useAppData();
  const [data, setData] = useState({ overdue: [], today: [], tomorrow: [], upcoming: [], completed: [] });
  const [loading, setLoading] = useState(true);
  const [activeTab, setActiveTab] = useState('today');
  const [logTarget, setLogTarget] = useState(null);
  const [saving, setSaving] = useState(false);
  const [logForm, setLogForm] = useState({
    contactMethod: 'Phone Call',
    contactOutcome: 'Contacted',
    recoveryStatus: 'Follow-up Required',
    remarks: '',
    nextFollowUpDate: '',
  });

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const res = await fetchFollowUps();
      setData({
        overdue: res?.overdue || [],
        today: res?.today || [],
        tomorrow: res?.tomorrow || [],
        upcoming: res?.upcoming || [],
        completed: res?.completed || [],
      });
    } catch (err) {
      notify(extractApiError(err, 'Failed to load follow-ups.'), 'error');
    } finally {
      setLoading(false);
    }
  }, [notify]);

  useEffect(() => {
    loadData();
  }, [loadData, currentUser.id, refreshVersion]);

  const tabs = [
    { key: 'overdue', label: 'Overdue', count: data.overdue.length },
    { key: 'today', label: 'Due Today', count: data.today.length },
    { key: 'tomorrow', label: 'Tomorrow', count: data.tomorrow.length },
    { key: 'upcoming', label: 'Upcoming', count: data.upcoming.length },
    { key: 'completed', label: 'Completed', count: data.completed.length },
  ];

  const handleQuickLog = async (e) => {
    e.preventDefault();
    if (!logTarget) return;
    setSaving(true);
    try {
      await createActivityLog(logTarget.customerDbId, {
        contactMethod: logForm.contactMethod,
        contactOutcome: logForm.contactOutcome,
        recoveryStatus: logForm.recoveryStatus,
        remarks: logForm.remarks,
        nextFollowUpDate: logForm.nextFollowUpDate || null,
      });
      notify('Follow-up activity logged in MySQL.');
      setLogTarget(null);
      setLogForm({
        contactMethod: 'Phone Call',
        contactOutcome: 'Contacted',
        recoveryStatus: 'Follow-up Required',
        remarks: '',
        nextFollowUpDate: '',
      });
      loadData();
    } catch (err) {
      notify(extractApiError(err, 'Failed to log activity.'), 'error');
    } finally {
      setSaving(false);
    }
  };

  const columns = [
    {
      key: 'customerName',
      label: 'Customer',
      render: (r) => (
        <Link to={`/customers/${r.customerDbId}`} className="font-medium text-blue-700 hover:underline">
          {r.customerName}
        </Link>
      ),
    },
    {
      key: 'customerId',
      label: 'Customer ID',
      render: (r) => <span className="font-mono text-xs font-semibold text-blue-700">{r.customerId || '—'}</span>,
    },
    {
      key: 'realid',
      label: 'Real ID',
      render: (r) => <span className="font-mono text-xs text-slate-700">{r.realid || '—'}</span>,
    },
    { key: 'primaryPhoneNo', label: 'Phone Number' },
    {
      key: 'assignedEmployeeName',
      label: 'Assigned Regional Head',
      render: (r) => r.assignedEmployeeName || 'Unassigned',
    },
    { key: 'regionName', label: 'Region', render: (r) => r.regionName || '—' },
    {
      key: 'previousRemarks',
      label: 'Previous Remarks',
      render: (r) => <span className="block max-w-xs truncate text-slate-600">{r.previousRemarks || 'No previous remarks'}</span>,
    },
    { key: 'nextFollowUpDate', label: 'Follow-up Date', render: (r) => formatDateValue(r.nextFollowUpDate) },
    {
      key: 'latestRecoveryStatus',
      label: 'Recovery Status',
      render: (r) => <StatusBadge status={r.latestRecoveryStatus || 'Pending'} />,
    },
    {
      key: 'actions',
      label: 'Quick Action',
      render: (r) => (
        <button
          type="button"
          onClick={() => setLogTarget(r)}
          className="inline-flex items-center gap-1 rounded-lg bg-blue-50 px-2.5 py-1 text-xs font-medium text-blue-700 hover:bg-blue-100"
        >
          <BookOpen className="h-3.5 w-3.5" /> Log Call
        </button>
      ),
    },
  ];

  return (
    <div className="space-y-5">
      <PageHeader
        title="Follow-up Management"
        subtitle="Track overdue, due today, tomorrow, upcoming, and completed customer follow-ups from MySQL"
      />

      <div className="flex flex-wrap gap-2">
        {tabs.map((tab) => (
          <button
            key={tab.key}
            type="button"
            onClick={() => setActiveTab(tab.key)}
            className={`inline-flex items-center gap-2 rounded-lg border px-3.5 py-2 text-sm font-medium transition-colors ${
              activeTab === tab.key
                ? 'border-blue-600 bg-blue-600 text-white shadow-sm'
                : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
            }`}
          >
            <CalendarClock className="h-4 w-4" />
            <span>{tab.label}</span>
            <span
              className={`rounded-full px-2 py-0.5 text-xs ${
                activeTab === tab.key ? 'bg-blue-500 text-white' : 'bg-slate-100 text-slate-700'
              }`}
            >
              {tab.count}
            </span>
          </button>
        ))}
      </div>

      <DataTable
        columns={columns}
        rows={data[activeTab]}
        rowKey="customerDbId"
        loading={loading}
        emptyMessage="No follow-ups in this category."
      />

      <Modal
        isOpen={Boolean(logTarget)}
        onClose={() => setLogTarget(null)}
        title={logTarget ? `Log Follow-up: ${logTarget.customerName}` : ''}
      >
        <form onSubmit={handleQuickLog} className="space-y-3.5">
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
            <select
              value={logForm.contactMethod}
              onChange={(e) => setLogForm({ ...logForm, contactMethod: e.target.value })}
              className="rounded-lg border border-slate-200 px-3 py-2 text-sm"
            >
              <option>Phone Call</option>
              <option>Field Visit</option>
              <option>Other</option>
            </select>
            <select
              value={logForm.contactOutcome}
              onChange={(e) => setLogForm({ ...logForm, contactOutcome: e.target.value })}
              className="rounded-lg border border-slate-200 px-3 py-2 text-sm"
            >
              <option>Contacted</option>
              <option>No Response</option>
              <option>Number Switched Off</option>
              <option>Requested Callback</option>
            </select>
            <select
              value={logForm.recoveryStatus}
              onChange={(e) => setLogForm({ ...logForm, recoveryStatus: e.target.value })}
              className="rounded-lg border border-slate-200 px-3 py-2 text-sm"
            >
              <option>Follow-up Required</option>
              <option>Payment Committed</option>
              <option>Payment Made</option>
              <option>Interested</option>
              <option>Not Interested</option>
            </select>
          </div>
          <textarea
            required
            rows={2}
            placeholder="Interaction remarks..."
            value={logForm.remarks}
            onChange={(e) => setLogForm({ ...logForm, remarks: e.target.value })}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
          />
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Next Follow-up Date</label>
            <input
              type="date"
              value={logForm.nextFollowUpDate}
              onChange={(e) => setLogForm({ ...logForm, nextFollowUpDate: e.target.value })}
              className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setLogTarget(null)} className="rounded-lg border border-slate-200 px-4 py-2 text-sm">
              Cancel
            </button>
            <button type="submit" disabled={saving} className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white disabled:opacity-50">
              {saving ? 'Saving...' : 'Save Follow-up Activity'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
