import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { MapPin, Plus, Edit3, RefreshCw, Power, Users } from 'lucide-react';
import PageHeader from '../components/PageHeader';
import StatusBadge from '../components/StatusBadge';
import Modal from '../components/Modal';
import DataTable from '../components/DataTable';
import { useAppData } from '../context/AppDataContext';
import {
  bulkAssignRegionHead,
  createRegion,
  extractApiError,
  fetchRegionalHeads,
  fetchRegions,
  syncRegionalHeadAssignments,
  updateRegion,
} from '../services/api';

const emptyForm = {
  id: null,
  name: '',
  code: '',
  description: '',
  status: 'ACTIVE',
  regionalHeadId: '',
  regionalHeadName: '',
};

export default function RegionsPage() {
  const { refreshVersion, triggerRefresh, notify } = useAppData();
  const [regions, setRegions] = useState([]);
  const [regionalHeads, setRegionalHeads] = useState([]);
  const [statusFilter, setStatusFilter] = useState('ALL'); // ALL | ACTIVE | INACTIVE
  const [selectedIds, setSelectedIds] = useState([]);
  const [bulkModalOpen, setBulkModalOpen] = useState(false);
  const [bulkRhId, setBulkRhId] = useState('');
  const [bulkRhName, setBulkRhName] = useState('');

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [syncing, setSyncing] = useState(false);
  const [modalOpen, setModalOpen] = useState(false);
  const [form, setForm] = useState(emptyForm);

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [regData, rhData] = await Promise.all([fetchRegions(), fetchRegionalHeads()]);
      setRegions(regData || []);
      setRegionalHeads((rhData || []).filter((u) => u.active !== false));
    } catch (err) {
      notify(extractApiError(err, 'Failed to load regions.'), 'error');
    } finally {
      setLoading(false);
    }
  }, [notify]);

  useEffect(() => {
    loadData();
  }, [loadData, refreshVersion]);

  const filteredRegions = useMemo(() => {
    if (statusFilter === 'ALL') return regions;
    return regions.filter((r) => r.status === statusFilter);
  }, [regions, statusFilter]);

  const openCreate = () => {
    setForm(emptyForm);
    setModalOpen(true);
  };

  const openEdit = (reg) => {
    setForm({
      id: reg.id,
      name: reg.name,
      code: reg.code || '',
      description: reg.description || '',
      status: reg.status || 'ACTIVE',
      regionalHeadId: reg.regionalHeadId ? String(reg.regionalHeadId) : '',
      regionalHeadName: reg.regionalHeadName || '',
    });
    setModalOpen(true);
  };

  const handleToggleStatus = async (reg) => {
    const nextStatus = reg.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    try {
      await updateRegion(reg.id, {
        name: reg.name,
        code: reg.code || '',
        description: reg.description || '',
        status: nextStatus,
        regionalHeadId: reg.regionalHeadId || null,
      });
      notify(`Region "${reg.name}" set to ${nextStatus}.`);
      triggerRefresh();
      await loadData();
    } catch (err) {
      notify(extractApiError(err, 'Failed to update region status.'), 'error');
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!form.name.trim()) {
      notify('Region name is required.', 'error');
      return;
    }
    setSaving(true);
    try {
      const payload = {
        name: form.name.trim(),
        code: form.code.trim().toUpperCase(),
        description: form.description,
        status: form.status,
        regionalHeadId: form.regionalHeadId ? Number(form.regionalHeadId) : null,
        regionalHeadName: !form.regionalHeadId && form.regionalHeadName.trim() ? form.regionalHeadName.trim() : null,
      };
      if (form.id) {
        await updateRegion(form.id, payload);
        notify(`Region "${payload.name}" updated.`);
      } else {
        await createRegion(payload);
        notify(`Region "${payload.name}" added.`);
      }
      setModalOpen(false);
      triggerRefresh();
      await loadData();
    } catch (err) {
      notify(extractApiError(err, 'Failed to save region.'), 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleBulkAssign = async (e) => {
    e.preventDefault();
    if (!bulkRhId && !bulkRhName.trim()) {
      notify('Select or enter a Regional Head.', 'error');
      return;
    }
    setSaving(true);
    try {
      await bulkAssignRegionHead({
        regionIds: selectedIds,
        regionalHeadId: bulkRhId ? Number(bulkRhId) : null,
        regionalHeadName: !bulkRhId ? bulkRhName.trim() : null,
      });
      notify(`Updated Regional Head across ${selectedIds.length} region(s). Historical reports remain untouched.`);
      setBulkModalOpen(false);
      setSelectedIds([]);
      setBulkRhId('');
      setBulkRhName('');
      triggerRefresh();
      await loadData();
    } catch (err) {
      notify(extractApiError(err, 'Bulk assignment failed.'), 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleSync = async (includeReassign) => {
    setSyncing(true);
    try {
      const res = await syncRegionalHeadAssignments(includeReassign);
      notify(
        includeReassign
          ? `Reassigned ${res.reassignedCount || 0} & assigned ${res.newlyAssignedCount || 0} customer(s) cleanly (assignment history preserved).`
          : `Assigned ${res.newlyAssignedCount || 0} unassigned customer(s) via current region mappings.`
      );
      triggerRefresh();
      await loadData();
    } catch (err) {
      notify(extractApiError(err, 'Sync failed.'), 'error');
    } finally {
      setSyncing(false);
    }
  };

  const toggleSelect = (id, e) => {
    e.stopPropagation();
    setSelectedIds((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  };

  const toggleAll = (e) => {
    if (e.target.checked) {
      setSelectedIds(filteredRegions.map((r) => r.id));
    } else {
      setSelectedIds([]);
    }
  };

  const columns = [
    {
      key: '_select',
      label: (
        <input
          type="checkbox"
          checked={filteredRegions.length > 0 && filteredRegions.every((r) => selectedIds.includes(r.id))}
          onChange={toggleAll}
          aria-label="Select all regions"
        />
      ),
      render: (row) => (
        <input
          type="checkbox"
          checked={selectedIds.includes(row.id)}
          onChange={(e) => toggleSelect(row.id, e)}
          onClick={(e) => e.stopPropagation()}
          aria-label={`Select ${row.name}`}
        />
      ),
    },
    {
      key: 'name',
      label: 'Region',
      render: (row) => (
        <div className="flex items-center gap-2">
          <MapPin className="h-4 w-4 text-blue-600" />
          <div>
            <p className="font-semibold text-slate-900">{row.name}</p>
            <p className="text-xs text-slate-500">{row.code || '—'}</p>
          </div>
        </div>
      ),
    },
    {
      key: 'regionalHeadName',
      label: 'Current Regional Head',
      render: (row) =>
        row.regionalHeadName ? (
          <span className="font-semibold text-slate-900">{row.regionalHeadName}</span>
        ) : (
          <span className="text-xs italic text-amber-600">Unassigned</span>
        ),
    },
    {
      key: 'customerCount',
      label: 'Customers',
      align: 'right',
      render: (row) => (
        <Link
          to={`/customers?regionId=${row.id}`}
          onClick={(e) => e.stopPropagation()}
          className="font-semibold text-blue-700 hover:underline"
        >
          {row.customerCount ?? 0}
        </Link>
      ),
    },
    { key: 'status', label: 'Status', render: (row) => <StatusBadge status={row.status} /> },
    {
      key: 'actions',
      label: 'Actions',
      render: (row) => (
        <div className="flex flex-wrap items-center gap-1.5">
          <button
            type="button"
            onClick={(e) => {
              e.stopPropagation();
              openEdit(row);
            }}
            className="inline-flex items-center gap-1 rounded-lg border border-slate-200 bg-white px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100"
          >
            <Edit3 className="h-3.5 w-3.5" /> Edit / Assign RH
          </button>
          <button
            type="button"
            onClick={(e) => {
              e.stopPropagation();
              handleToggleStatus(row);
            }}
            className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-xs font-medium ${
              row.status === 'ACTIVE'
                ? 'bg-amber-50 text-amber-800 hover:bg-amber-100'
                : 'bg-emerald-50 text-emerald-700 hover:bg-emerald-100'
            }`}
          >
            <Power className="h-3.5 w-3.5" />
            {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
          </button>
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-5">
      <PageHeader
        title="Regions & Regional Head Mapping"
        subtitle="Manage region-to-Regional-Head assignments stored in MySQL; historical assignments & reports remain preserved"
        actions={
          <div className="flex flex-wrap items-center gap-2">
            {selectedIds.length > 0 && (
              <button
                type="button"
                onClick={() => setBulkModalOpen(true)}
                className="inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 px-3.5 py-2 text-sm font-medium text-white shadow-sm hover:bg-indigo-700"
              >
                <Users className="h-4 w-4" /> Assign RH to {selectedIds.length} Region(s)
              </button>
            )}
            <button
              type="button"
              disabled={syncing}
              onClick={() => handleSync(true)}
              className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              <RefreshCw className={`h-4 w-4 ${syncing ? 'animate-spin' : ''}`} />
              {syncing ? 'Syncing...' : 'Reassign Customers by Region'}
            </button>
            <button
              type="button"
              onClick={openCreate}
              className="inline-flex items-center gap-2 rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white shadow-sm hover:bg-blue-700"
            >
              <Plus className="h-4 w-4" /> Add Region
            </button>
          </div>
        }
      />

      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex gap-1.5">
          {[
            ['ALL', `All Regions (${regions.length})`],
            ['ACTIVE', `Active (${regions.filter((r) => r.status === 'ACTIVE').length})`],
            ['INACTIVE', `Inactive (${regions.filter((r) => r.status === 'INACTIVE').length})`],
          ].map(([key, label]) => (
            <button
              key={key}
              type="button"
              onClick={() => setStatusFilter(key)}
              className={`rounded-lg px-3 py-1.5 text-xs font-medium ${
                statusFilter === key
                  ? 'bg-slate-900 text-white'
                  : 'bg-white text-slate-600 ring-1 ring-slate-200 hover:bg-slate-50'
              }`}
            >
              {label}
            </button>
          ))}
        </div>
        <p className="text-xs text-slate-500">
          Changing a region mapping updates future imports without overwriting past assignment or report history.
        </p>
      </div>

      <DataTable columns={columns} rows={filteredRegions} loading={loading} emptyMessage="No regions found." />

      <Modal
        isOpen={modalOpen}
        onClose={() => setModalOpen(false)}
        title={form.id ? 'Edit Region & Regional Head' : 'Add Region'}
        subtitle="Select an existing Regional Head or enter a Regional Head name."
      >
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Region Name *</label>
            <input
              type="text"
              required
              value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value })}
              placeholder="e.g., Andhra Pradesh"
              className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
            />
          </div>

          <div className="space-y-2">
            <label className="block text-xs font-medium text-slate-700">Regional Head Name</label>
            <select
              value={form.regionalHeadId}
              onChange={(e) => {
                const val = e.target.value;
                const found = regionalHeads.find((rh) => String(rh.id) === val);
                setForm({
                  ...form,
                  regionalHeadId: val,
                  regionalHeadName: found ? found.fullName : '',
                });
              }}
              className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
            >
              <option value="">-- Enter new Regional Head name below (or leave Unassigned) --</option>
              {regionalHeads.map((rh) => (
                <option key={rh.id} value={rh.id}>
                  {rh.fullName}
                </option>
              ))}
            </select>

            {!form.regionalHeadId && (
              <input
                type="text"
                value={form.regionalHeadName}
                onChange={(e) => setForm({ ...form, regionalHeadName: e.target.value })}
                placeholder="Type Regional Head Name (e.g., Meghana, Priya, Devi)"
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
              />
            )}
          </div>

          {form.id && (
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Region Code</label>
                <input
                  type="text"
                  value={form.code}
                  onChange={(e) => setForm({ ...form, code: e.target.value })}
                  placeholder="AP"
                  className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm uppercase focus:border-blue-500 focus:outline-none"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Region Status</label>
                <select
                  value={form.status}
                  onChange={(e) => setForm({ ...form, status: e.target.value })}
                  className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                >
                  <option value="ACTIVE">ACTIVE</option>
                  <option value="INACTIVE">INACTIVE</option>
                </select>
              </div>
            </div>
          )}

          <div className="flex justify-end gap-2 border-t border-slate-100 pt-4">
            <button
              type="button"
              onClick={() => setModalOpen(false)}
              className="rounded-lg border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={saving}
              className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700 disabled:opacity-50"
            >
              {saving ? 'Saving...' : 'Save'}
            </button>
          </div>
        </form>
      </Modal>

      <Modal
        isOpen={bulkModalOpen}
        onClose={() => setBulkModalOpen(false)}
        title={`Assign Regional Head to ${selectedIds.length} Selected Region(s)`}
      >
        <form onSubmit={handleBulkAssign} className="space-y-4">
          <div className="space-y-2">
            <label className="block text-xs font-medium text-slate-700">Select or Enter Regional Head</label>
            <select
              value={bulkRhId}
              onChange={(e) => {
                setBulkRhId(e.target.value);
                if (e.target.value) setBulkRhName('');
              }}
              className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
            >
              <option value="">-- Enter new Regional Head name below --</option>
              {regionalHeads.map((rh) => (
                <option key={rh.id} value={rh.id}>
                  {rh.fullName}
                </option>
              ))}
            </select>
            {!bulkRhId && (
              <input
                type="text"
                value={bulkRhName}
                onChange={(e) => setBulkRhName(e.target.value)}
                placeholder="Type Regional Head Name..."
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              />
            )}
          </div>
          <div className="flex justify-end gap-2 border-t border-slate-100 pt-4">
            <button
              type="button"
              onClick={() => setBulkModalOpen(false)}
              className="rounded-lg border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={saving}
              className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700"
            >
              {saving ? 'Saving...' : 'Save'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
