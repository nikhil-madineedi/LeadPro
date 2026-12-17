import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { Plus, Search } from 'lucide-react';
import PageHeader from '../components/PageHeader';
import DataTable from '../components/DataTable';
import StatusBadge from '../components/StatusBadge';
import Modal from '../components/Modal';
import { useAppData } from '../context/AppDataContext';
import {
  createActivityLog,
  createPtp,
  extractApiError,
  fetchActivities,
  fetchCustomers,
} from '../services/api';
import { formatDateTime, formatDateValue } from '../utils/formatters';

export default function DailyLogbookPage() {
  const { currentUser, refreshVersion, notify } = useAppData();

  const [activities, setActivities] = useState([]);
  const [customers, setCustomers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  const [search, setSearch] = useState('');
  const [methodFilter, setMethodFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [modalOpen, setModalOpen] = useState(false);

  const [form, setForm] = useState({
    customerId: '',
    contactMethod: 'Phone Call',
    contactOutcome: 'Contacted',
    recoveryStatus: 'Follow-up Required',
    remarks: '',
    customerNotes: '',
    nextFollowUpDate: '',
    additionalNotes: '',
    createPtp: false,
    promisedAmount: '',
    promiseDate: '',
  });

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [acts, custPage] = await Promise.all([
        fetchActivities(),
        fetchCustomers({ page: 0, size: 200 }),
      ]);
      setActivities(acts || []);
      setCustomers(custPage?.content || []);
    } catch (err) {
      notify(extractApiError(err, 'Failed to load activity logs.'), 'error');
    } finally {
      setLoading(false);
    }
  }, [notify]);

  useEffect(() => {
    loadData();
  }, [loadData, currentUser.id, refreshVersion]);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return activities.filter((a) => {
      const matchesQ =
        !q ||
        (a.customerName || '').toLowerCase().includes(q) ||
        (a.customerId || '').toLowerCase().includes(q) ||
        (a.realid || '').toLowerCase().includes(q) ||
        (a.employeeName || '').toLowerCase().includes(q) ||
        (a.remarks || '').toLowerCase().includes(q);
      const matchesMethod = !methodFilter || a.contactMethod === methodFilter;
      const matchesStatus = !statusFilter || a.recoveryStatus === statusFilter;
      return matchesQ && matchesMethod && matchesStatus;
    });
  }, [activities, search, methodFilter, statusFilter]);

  const selectedCustomer = customers.find((c) => c.id === Number(form.customerId));

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!form.customerId) return;
    setSaving(true);
    try {
      await createActivityLog(Number(form.customerId), {
        contactMethod: form.contactMethod,
        contactOutcome: form.contactOutcome,
        recoveryStatus: form.recoveryStatus,
        remarks: form.remarks,
        customerNotes: form.customerNotes,
        nextFollowUpDate: form.nextFollowUpDate || null,
        additionalNotes: form.additionalNotes,
      });
      if (form.createPtp && form.promisedAmount && form.promiseDate) {
        await createPtp({
          customerDbId: Number(form.customerId),
          promisedAmount: Number(form.promisedAmount),
          promiseDate: form.promiseDate,
          promiseRemarks: form.remarks,
        });
      }
      notify('Daily activity record saved to MySQL.');
      setModalOpen(false);
      setForm({
        customerId: '',
        contactMethod: 'Phone Call',
        contactOutcome: 'Contacted',
        recoveryStatus: 'Follow-up Required',
        remarks: '',
        customerNotes: '',
        nextFollowUpDate: '',
        additionalNotes: '',
        createPtp: false,
        promisedAmount: '',
        promiseDate: '',
      });
      loadData();
    } catch (err) {
      notify(extractApiError(err, 'Failed to save activity log.'), 'error');
    } finally {
      setSaving(false);
    }
  };

  const columns = [
    { key: 'contactDateTime', label: 'Date & Time', render: (r) => formatDateTime(r.contactDateTime) },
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
    { key: 'employeeName', label: 'Employee' },
    { key: 'regionName', label: 'Region', render: (r) => r.regionName || '—' },
    { key: 'contactMethod', label: 'Method' },
    { key: 'contactOutcome', label: 'Outcome', render: (r) => <StatusBadge status={r.contactOutcome} /> },
    { key: 'recoveryStatus', label: 'Recovery Status', render: (r) => <StatusBadge status={r.recoveryStatus} /> },
    { key: 'remarks', label: 'Remarks', render: (r) => <span className="block max-w-xs truncate">{r.remarks || '—'}</span> },
    { key: 'nextFollowUpDate', label: 'Next Follow-up', render: (r) => formatDateValue(r.nextFollowUpDate) },
  ];

  return (
    <div className="space-y-5">
      <PageHeader
        title="Daily Customer Logbook"
        subtitle="Immutable chronological history of customer calls, field visits, and recovery notes in MySQL"
        actions={
          <button
            type="button"
            onClick={() => {
              setForm((prev) => ({
                ...prev,
                customerId: customers[0]?.id ? String(customers[0].id) : '',
              }));
              setModalOpen(true);
            }}
            className="inline-flex items-center gap-2 rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white shadow-sm hover:bg-blue-700"
          >
            <Plus className="h-4 w-4" /> Log Interaction
          </button>
        }
      />

      <div className="grid grid-cols-1 gap-3 rounded-xl border border-slate-200 bg-white p-4 shadow-sm sm:grid-cols-3">
        <div className="relative">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search customer, employee, remarks..."
            className="w-full rounded-lg border border-slate-200 bg-slate-50 py-2 pl-9 pr-3 text-sm focus:border-blue-500 focus:bg-white focus:outline-none"
          />
        </div>
        <select
          value={methodFilter}
          onChange={(e) => setMethodFilter(e.target.value)}
          className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm"
        >
          <option value="">All Contact Methods</option>
          <option>Phone Call</option>
          <option>Field Visit</option>
          <option>Other</option>
        </select>
        <select
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm"
        >
          <option value="">All Recovery Statuses</option>
          <option>Interested</option>
          <option>Not Interested</option>
          <option>Payment Committed</option>
          <option>Payment Made</option>
          <option>Follow-up Required</option>
          <option>Unable to Contact</option>
          <option>Other</option>
        </select>
      </div>

      <DataTable columns={columns} rows={filtered} loading={loading} emptyMessage="No activity records in MySQL for current scope." />

      <Modal
        isOpen={modalOpen}
        onClose={() => setModalOpen(false)}
        title="New Daily Customer Activity"
        subtitle="Every submission creates a new immutable record without overwriting previous logs."
      >
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Customer *</label>
            <select
              required
              value={form.customerId}
              onChange={(e) => setForm({ ...form, customerId: e.target.value })}
              className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
            >
              <option value="">Select customer...</option>
              {customers.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.customerId} — {c.fullName} ({c.cdBucket1})
                </option>
              ))}
            </select>
          </div>

          <div className="grid grid-cols-2 gap-3 rounded-lg bg-slate-50 p-3 text-xs">
            <div>
              <span className="text-slate-500">Logged-in Employee:</span>{' '}
              <span className="font-semibold text-slate-900">{currentUser.fullName}</span>
            </div>
            <div>
              <span className="text-slate-500">Region:</span>{' '}
              <span className="font-semibold text-slate-900">{selectedCustomer?.regionName || selectedCustomer?.state || '—'}</span>
            </div>
          </div>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Contact Method</label>
              <select
                value={form.contactMethod}
                onChange={(e) => setForm({ ...form, contactMethod: e.target.value })}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              >
                <option>Phone Call</option>
                <option>Field Visit</option>
                <option>Other</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Contact Outcome</label>
              <select
                value={form.contactOutcome}
                onChange={(e) => setForm({ ...form, contactOutcome: e.target.value })}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              >
                <option>Contacted</option>
                <option>No Response</option>
                <option>Number Switched Off</option>
                <option>Wrong Number</option>
                <option>Customer Unavailable</option>
                <option>Requested Callback</option>
                <option>Other</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Recovery Status</label>
              <select
                value={form.recoveryStatus}
                onChange={(e) => setForm({ ...form, recoveryStatus: e.target.value })}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              >
                <option>Interested</option>
                <option>Not Interested</option>
                <option>Payment Committed</option>
                <option>Payment Made</option>
                <option>Follow-up Required</option>
                <option>Unable to Contact</option>
                <option>Other</option>
              </select>
            </div>
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Remarks *</label>
            <textarea
              required
              rows={2}
              value={form.remarks}
              onChange={(e) => setForm({ ...form, remarks: e.target.value })}
              className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
            />
          </div>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Customer Notes</label>
              <input
                type="text"
                value={form.customerNotes}
                onChange={(e) => setForm({ ...form, customerNotes: e.target.value })}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Next Follow-up Date</label>
              <input
                type="date"
                value={form.nextFollowUpDate}
                onChange={(e) => setForm({ ...form, nextFollowUpDate: e.target.value })}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Additional Notes</label>
            <input
              type="text"
              value={form.additionalNotes}
              onChange={(e) => setForm({ ...form, additionalNotes: e.target.value })}
              className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
            />
          </div>

          <label className="flex items-center gap-2 text-xs font-medium text-slate-700">
            <input
              type="checkbox"
              checked={form.createPtp}
              onChange={(e) => setForm({ ...form, createPtp: e.target.checked })}
            />
            Customer promised to pay — also create a PTP record
          </label>

          {form.createPtp && (
            <div className="grid grid-cols-1 gap-3 rounded-lg bg-slate-50 p-3 sm:grid-cols-2">
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Promised Amount (INR) *</label>
                <input
                  type="number"
                  required
                  min="1"
                  value={form.promisedAmount}
                  onChange={(e) => setForm({ ...form, promisedAmount: e.target.value })}
                  className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Promise Date *</label>
                <input
                  type="date"
                  required
                  value={form.promiseDate}
                  onChange={(e) => setForm({ ...form, promiseDate: e.target.value })}
                  className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
                />
              </div>
            </div>
          )}

          <div className="flex justify-end gap-2 border-t border-slate-100 pt-3">
            <button type="button" onClick={() => setModalOpen(false)} className="rounded-lg border border-slate-200 px-4 py-2 text-sm">
              Cancel
            </button>
            <button type="submit" disabled={saving} className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700 disabled:opacity-50">
              {saving ? 'Saving...' : 'Save Activity Record'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
