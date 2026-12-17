import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Edit3, MapPin, Plus, RefreshCw, UserCheck, Users } from 'lucide-react';
import PageHeader from '../components/PageHeader';
import StatusBadge from '../components/StatusBadge';
import Modal from '../components/Modal';
import DataTable from '../components/DataTable';
import { useAppData } from '../context/AppDataContext';
import {
  createRegionalHead,
  extractApiError,
  fetchRegionalHeads,
  fetchRegions,
  syncRegionalHeadAssignments,
  updateRegionalHead,
} from '../services/api';
import { formatCurrency, formatNumber } from '../utils/formatters';

const emptyForm = {
  id: null,
  employeeCode: '',
  fullName: '',
  email: '',
  phone: '',
  regionIds: [],
  active: true,
};

export default function RegionalHeadsPage() {
  const { refreshVersion, triggerRefresh, notify } = useAppData();
  const [heads, setHeads] = useState([]);
  const [regions, setRegions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [syncing, setSyncing] = useState(false);
  const [modalOpen, setModalOpen] = useState(false);
  const [form, setForm] = useState(emptyForm);

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [rhList, regList] = await Promise.all([fetchRegionalHeads(), fetchRegions()]);
      setHeads(rhList || []);
      setRegions(regList || []);
    } catch (err) {
      notify(extractApiError(err, 'Failed to load Regional Heads.'), 'error');
    } finally {
      setLoading(false);
    }
  }, [notify]);

  useEffect(() => {
    loadData();
  }, [loadData, refreshVersion]);

  const openCreate = () => {
    setForm(emptyForm);
    setModalOpen(true);
  };

  const openEdit = (rh) => {
    setForm({
      id: rh.id,
      employeeCode: rh.employeeCode || '',
      fullName: rh.fullName || '',
      email: rh.email || '',
      phone: rh.phone || '',
      regionIds: rh.assignedRegionIds || [],
      active: rh.active !== false,
    });
    setModalOpen(true);
  };

  const toggleRegion = (regId) => {
    setForm((prev) => {
      const exists = prev.regionIds.includes(regId);
      return {
        ...prev,
        regionIds: exists ? prev.regionIds.filter((id) => id !== regId) : [...prev.regionIds, regId],
      };
    });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!form.fullName.trim()) {
      notify('Regional Head name is required.', 'error');
      return;
    }
    setSaving(true);
    try {
      if (form.id) {
        await updateRegionalHead(form.id, {
          fullName: form.fullName.trim(),
          email: form.email.trim(),
          phone: form.phone.trim(),
          regionIds: form.regionIds,
          active: form.active,
        });
        notify(`Updated Regional Head "${form.fullName}".`);
      } else {
        await createRegionalHead({
          employeeCode: form.employeeCode.trim(),
          fullName: form.fullName.trim(),
          email: form.email.trim(),
          phone: form.phone.trim(),
          regionIds: form.regionIds,
          active: form.active,
        });
        notify(`Created Regional Head "${form.fullName}".`);
      }
      setModalOpen(false);
      triggerRefresh();
      await loadData();
    } catch (err) {
      notify(extractApiError(err, 'Failed to save Regional Head.'), 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleSync = async () => {
    setSyncing(true);
    try {
      const res = await syncRegionalHeadAssignments();
      notify(`Synced region assignments: ${res.newlyAssignedCount} customer(s) newly assigned, ${res.flaggedCount} remaining for review.`);
      triggerRefresh();
      await loadData();
    } catch (err) {
      notify(extractApiError(err, 'Failed to sync assignments.'), 'error');
    } finally {
      setSyncing(false);
    }
  };

  const columns = [
    {
      key: 'fullName',
      label: 'Regional Head',
      render: (r) => (
        <div className="flex items-center gap-2.5">
          <div className="flex h-8 w-8 items-center justify-center rounded-full bg-blue-50 text-blue-700">
            <UserCheck className="h-4 w-4" />
          </div>
          <div>
            <p className="font-semibold text-slate-900">{r.fullName}</p>
            <p className="text-xs text-slate-500">{r.employeeCode} • {r.phone || r.email}</p>
          </div>
        </div>
      ),
    },
    {
      key: 'assignedRegions',
      label: 'Assigned Regions',
      render: (r) =>
        r.assignedRegions && r.assignedRegions.length > 0 ? (
          <div className="flex flex-wrap gap-1.5">
            {r.assignedRegions.map((reg) => (
              <span
                key={reg.id}
                className="inline-flex items-center gap-1 rounded-full bg-blue-50 px-2.5 py-0.5 text-xs font-medium text-blue-700"
              >
                <MapPin className="h-3 w-3" /> {reg.name}
              </span>
            ))}
          </div>
        ) : (
          <span className="text-xs italic text-amber-600">No regions mapped</span>
        ),
    },
    {
      key: 'assignedCustomerCount',
      label: 'Customers',
      align: 'right',
      render: (r) => (
        <Link
          to={`/customers?employeeId=${r.id}`}
          className="inline-flex items-center gap-1 font-semibold text-blue-700 hover:underline"
          onClick={(e) => e.stopPropagation()}
        >
          <Users className="h-3.5 w-3.5" /> {formatNumber(r.assignedCustomerCount || 0)}
        </Link>
      ),
    },
    { key: 'activePtpCount', label: 'Active PTPs', align: 'right', render: (r) => formatNumber(r.activePtpCount || 0) },
    { key: 'fulfilledPtpCount', label: 'Fulfilled', align: 'right', render: (r) => <span className="text-emerald-700">{r.fulfilledPtpCount || 0}</span> },
    { key: 'bptpCount', label: 'BPTPs', align: 'right', render: (r) => <span className="text-rose-600">{r.bptpCount || 0}</span> },
    { key: 'totalCollectedAmount', label: 'Collected', align: 'right', render: (r) => formatCurrency(r.totalCollectedAmount || 0) },
    {
      key: 'active',
      label: 'Status',
      render: (r) => <StatusBadge status={r.active ? 'ACTIVE' : 'INACTIVE'} />,
    },
    {
      key: 'actions',
      label: 'Actions',
      render: (r) => (
        <button
          type="button"
          onClick={(e) => {
            e.stopPropagation();
            openEdit(r);
          }}
          className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100"
        >
          <Edit3 className="h-3.5 w-3.5" /> Edit &amp; Regions
        </button>
      ),
    },
  ];

  return (
    <div className="space-y-5">
      <PageHeader
        title="Regional Head Management"
        subtitle="Maintain Regional Head records (non-login), manage their region mappings, and monitor region-wise recovery metrics"
        actions={
          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              disabled={syncing}
              onClick={handleSync}
              className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
            >
              <RefreshCw className={`h-4 w-4 ${syncing ? 'animate-spin' : ''}`} />
              {syncing ? 'Syncing...' : 'Auto-Assign Unassigned Customers'}
            </button>
            <button
              type="button"
              onClick={openCreate}
              className="inline-flex items-center gap-2 rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white shadow-sm hover:bg-blue-700"
            >
              <Plus className="h-4 w-4" /> Add Regional Head
            </button>
          </div>
        }
      />

      <DataTable
        columns={columns}
        rows={heads}
        loading={loading}
        emptyMessage="No Regional Heads registered yet."
      />

      <Modal
        isOpen={modalOpen}
        onClose={() => setModalOpen(false)}
        title={form.id ? 'Edit Regional Head & Regions' : 'Add Regional Head Record'}
      >
        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Full Name *</label>
              <input
                type="text"
                required
                value={form.fullName}
                onChange={(e) => setForm({ ...form, fullName: e.target.value })}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Code</label>
              <input
                type="text"
                disabled={Boolean(form.id)}
                value={form.employeeCode}
                onChange={(e) => setForm({ ...form, employeeCode: e.target.value })}
                placeholder="Auto-generated if blank"
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm disabled:bg-slate-50"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Email</label>
              <input
                type="email"
                value={form.email}
                onChange={(e) => setForm({ ...form, email: e.target.value })}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Phone</label>
              <input
                type="text"
                value={form.phone}
                onChange={(e) => setForm({ ...form, phone: e.target.value })}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
          </div>

          <div>
            <label className="mb-2 block text-xs font-medium text-slate-700">
              Assigned Regions (Used for automatic customer assignment during Excel upload)
            </label>
            <div className="grid max-h-44 grid-cols-2 gap-2 overflow-y-auto rounded-lg border border-slate-200 bg-slate-50 p-3">
              {regions.map((reg) => {
                const checked = form.regionIds.includes(reg.id);
                return (
                  <label
                    key={reg.id}
                    className={`flex cursor-pointer items-center gap-2 rounded-md border px-2.5 py-1.5 text-xs ${
                      checked ? 'border-blue-500 bg-blue-50 font-semibold text-blue-800' : 'border-slate-200 bg-white text-slate-700'
                    }`}
                  >
                    <input
                      type="checkbox"
                      checked={checked}
                      onChange={() => toggleRegion(reg.id)}
                    />
                    <span className="truncate">{reg.name}</span>
                  </label>
                );
              })}
              {regions.length === 0 && <p className="col-span-2 text-xs text-slate-500">Create regions first.</p>}
            </div>
          </div>

          {form.id && (
            <label className="flex items-center gap-2 text-xs font-medium text-slate-700">
              <input
                type="checkbox"
                checked={form.active}
                onChange={(e) => setForm({ ...form, active: e.target.checked })}
              />
              Active Regional Head record
            </label>
          )}

          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setModalOpen(false)} className="rounded-lg border border-slate-200 px-4 py-2 text-sm">
              Cancel
            </button>
            <button type="submit" disabled={saving} className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white">
              {saving ? 'Saving...' : 'Save Regional Head'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
