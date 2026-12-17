import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { Plus, IndianRupee, Handshake, CheckCircle2, CalendarClock } from 'lucide-react';
import PageHeader from '../components/PageHeader';
import SummaryCard from '../components/SummaryCard';
import DataTable from '../components/DataTable';
import StatusBadge from '../components/StatusBadge';
import Modal from '../components/Modal';
import { useAppData } from '../context/AppDataContext';
import {
  createBptp,
  createPtp,
  extractApiError,
  fetchCustomers,
  fetchPtps,
  fetchRegionalHeads,
  fetchRegions,
  updatePtpStatus,
} from '../services/api';
import { formatCurrency, formatDateValue } from '../utils/formatters';

export default function PtpManagementPage() {
  const { currentUser, refreshVersion, notify } = useAppData();

  const [ptps, setPtps] = useState([]);
  const [customers, setCustomers] = useState([]);
  const [regions, setRegions] = useState([]);
  const [employees, setEmployees] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  const [regionFilter, setRegionFilter] = useState('');
  const [employeeFilter, setEmployeeFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [dateFilter, setDateFilter] = useState('');

  const [createModal, setCreateModal] = useState(false);
  const [reviseTarget, setReviseTarget] = useState(null);
  const [payTarget, setPayTarget] = useState(null);
  const [brokenTarget, setBrokenTarget] = useState(null);

  const [ptpForm, setPtpForm] = useState({ customerDbId: '', promisedAmount: '', promiseDate: '', promiseRemarks: '' });
  const [payForm, setPayForm] = useState({ amount: '', paymentMode: 'UPI', referenceNumber: '' });
  const [brokenForm, setBrokenForm] = useState({ reason: '', remarks: '', nextFollowUpDate: '' });

  const today = new Date().toISOString().slice(0, 10);

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [ptpList, custPage, regs, rhs] = await Promise.all([
        fetchPtps(),
        fetchCustomers({ page: 0, size: 200 }),
        fetchRegions(),
        fetchRegionalHeads(),
      ]);
      setPtps(ptpList || []);
      setCustomers(custPage?.content || []);
      setRegions(regs || []);
      setEmployees(rhs || []);
    } catch (err) {
      notify(extractApiError(err, 'Failed to load PTP records.'), 'error');
    } finally {
      setLoading(false);
    }
  }, [currentUser.role, notify]);

  useEffect(() => {
    loadData();
  }, [loadData, currentUser.id, refreshVersion]);

  const metrics = useMemo(() => {
    const active = ptps.filter((p) => p.status === 'ACTIVE' || p.status === 'PARTIAL_PAYMENT');
    const dueToday = active.filter((p) => p.promiseDate === today);
    const upcoming = active.filter((p) => p.promiseDate > today);
    const fulfilled = ptps.filter((p) => p.status === 'FULFILLED');
    const broken = ptps.filter((p) => p.status === 'BROKEN');
    const totalPromised = ptps.reduce((s, p) => s + Number(p.promisedAmount || 0), 0);
    const totalCollected = ptps.reduce((s, p) => s + Number(p.paidAmount || 0), 0);
    return {
      activeCount: active.length,
      dueTodayCount: dueToday.length,
      upcomingCount: upcoming.length,
      fulfilledCount: fulfilled.length,
      brokenCount: broken.length,
      totalPromised,
      totalCollected,
    };
  }, [ptps, today]);

  const filtered = useMemo(() => {
    return ptps.filter((p) => {
      const mReg = !regionFilter || String(p.regionId || '') === regionFilter;
      const mEmp = !employeeFilter || String(p.employeeId || '') === employeeFilter;
      const mStat = !statusFilter || p.status === statusFilter;
      const mDate = !dateFilter || p.promiseDate === dateFilter;
      return mReg && mEmp && mStat && mDate;
    });
  }, [ptps, regionFilter, employeeFilter, statusFilter, dateFilter]);

  const columns = [
    {
      key: 'id',
      label: 'PTP ID',
      render: (r) => (
        <span className="font-mono text-xs font-semibold text-slate-800">
          #{r.id}
          {r.originalPtpId ? <span className="ml-1 text-[10px] text-amber-700">(from #{r.originalPtpId})</span> : null}
        </span>
      ),
    },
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
    { key: 'promisedAmount', label: 'Promised', align: 'right', render: (r) => formatCurrency(r.promisedAmount) },
    { key: 'paidAmount', label: 'Collected', align: 'right', render: (r) => formatCurrency(r.paidAmount) },
    {
      key: 'promiseDate',
      label: 'Promise Date',
      render: (r) => {
        const isOverdue = (r.status === 'ACTIVE' || r.status === 'PARTIAL_PAYMENT') && r.promiseDate < today;
        return (
          <span className={isOverdue ? 'font-semibold text-rose-600' : ''}>
            {formatDateValue(r.promiseDate)} {isOverdue ? '(Overdue)' : ''}
          </span>
        );
      },
    },
    { key: 'regionName', label: 'Region', render: (r) => r.regionName || '—' },
    { key: 'employeeName', label: 'Created By' },
    { key: 'status', label: 'Status', render: (r) => <StatusBadge status={r.status} /> },
    {
      key: 'actions',
      label: 'Actions',
      render: (r) =>
        r.status === 'ACTIVE' || r.status === 'PARTIAL_PAYMENT' ? (
          <div className="flex flex-wrap gap-1.5">
            <button
              type="button"
              onClick={() => {
                setPayTarget(r);
                setPayForm({ amount: '', paymentMode: 'UPI', referenceNumber: '' });
              }}
              className="rounded-md bg-emerald-50 px-2 py-1 text-xs font-medium text-emerald-700 hover:bg-emerald-100"
            >
              Record Pay
            </button>
            <button
              type="button"
              onClick={() => {
                setReviseTarget(r);
                setPtpForm({
                  customerDbId: String(r.customerDbId),
                  promisedAmount: String(r.promisedAmount),
                  promiseDate: '',
                  promiseRemarks: '',
                });
              }}
              className="rounded-md bg-amber-50 px-2 py-1 text-xs font-medium text-amber-700 hover:bg-amber-100"
            >
              Revise
            </button>
            <button
              type="button"
              onClick={() => {
                setBrokenTarget(r);
                setBrokenForm({ reason: '', remarks: '', nextFollowUpDate: '' });
              }}
              className="rounded-md bg-rose-50 px-2 py-1 text-xs font-medium text-rose-700 hover:bg-rose-100"
            >
              Verify Broken
            </button>
          </div>
        ) : (
          <span className="text-xs text-slate-400">History Preserved</span>
        ),
    },
  ];

  return (
    <div className="space-y-5">
      <PageHeader
        title="Promise to Pay (PTP) Management"
        subtitle="Track active commitments, partial payments, and revised promises in MySQL"
        actions={
          <button
            type="button"
            onClick={() => {
              setPtpForm({
                customerDbId: customers[0]?.id ? String(customers[0].id) : '',
                promisedAmount: '',
                promiseDate: today,
                promiseRemarks: '',
              });
              setCreateModal(true);
            }}
            className="inline-flex items-center gap-2 rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white shadow-sm hover:bg-blue-700"
          >
            <Plus className="h-4 w-4" /> Create PTP
          </button>
        }
      />

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <SummaryCard title="Active PTPs" value={metrics.activeCount} subtitle={`Due Today: ${metrics.dueTodayCount} • Upcoming: ${metrics.upcomingCount}`} icon={Handshake} accent="blue" />
        <SummaryCard title="Fulfilled / Broken" value={`${metrics.fulfilledCount} / ${metrics.brokenCount}`} subtitle="Fulfilled vs verified broken" icon={CheckCircle2} accent="emerald" />
        <SummaryCard title="Total Promised" value={formatCurrency(metrics.totalPromised)} icon={CalendarClock} accent="indigo" />
        <SummaryCard title="Total Collected" value={formatCurrency(metrics.totalCollected)} icon={IndianRupee} accent="amber" />
      </div>

      <div className="grid grid-cols-1 gap-3 rounded-xl border border-slate-200 bg-white p-4 shadow-sm sm:grid-cols-4">
        <select value={regionFilter} onChange={(e) => setRegionFilter(e.target.value)} className="rounded-lg border border-slate-200 px-3 py-2 text-sm">
          <option value="">All Regions</option>
          {regions.map((r) => (
            <option key={r.id} value={r.id}>{r.name}</option>
          ))}
        </select>
        <select value={employeeFilter} onChange={(e) => setEmployeeFilter(e.target.value)} className="rounded-lg border border-slate-200 px-3 py-2 text-sm">
          <option value="">All Regional Heads</option>
          {employees.map((u) => (
            <option key={u.id} value={u.id}>{u.fullName}</option>
          ))}
        </select>
        <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} className="rounded-lg border border-slate-200 px-3 py-2 text-sm">
          <option value="">All Statuses</option>
          <option value="ACTIVE">Active</option>
          <option value="PARTIAL_PAYMENT">Partial Payment</option>
          <option value="FULFILLED">Fulfilled</option>
          <option value="REVISED">Revised</option>
          <option value="BROKEN">Broken</option>
        </select>
        <input type="date" value={dateFilter} onChange={(e) => setDateFilter(e.target.value)} className="rounded-lg border border-slate-200 px-3 py-2 text-sm" />
      </div>

      <DataTable columns={columns} rows={filtered} loading={loading} emptyMessage="No PTP records match the selected filters." />

      <Modal isOpen={createModal} onClose={() => setCreateModal(false)} title="Create New PTP">
        <form
          onSubmit={async (e) => {
            e.preventDefault();
            setSaving(true);
            try {
              await createPtp({
                customerDbId: Number(ptpForm.customerDbId),
                promisedAmount: Number(ptpForm.promisedAmount),
                promiseDate: ptpForm.promiseDate,
                promiseRemarks: ptpForm.promiseRemarks,
              });
              notify('PTP created.');
              setCreateModal(false);
              loadData();
            } catch (err) {
              notify(extractApiError(err, 'Failed to create PTP.'), 'error');
            } finally {
              setSaving(false);
            }
          }}
          className="space-y-4"
        >
          <select
            required
            value={ptpForm.customerDbId}
            onChange={(e) => setPtpForm({ ...ptpForm, customerDbId: e.target.value })}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
          >
            <option value="">Select customer...</option>
            {customers.map((c) => (
              <option key={c.id} value={c.id}>
                {c.customerId} — {c.fullName}
              </option>
            ))}
          </select>
          <div className="grid grid-cols-2 gap-3">
            <input
              type="number"
              required
              min="1"
              placeholder="Promised Amount (INR)"
              value={ptpForm.promisedAmount}
              onChange={(e) => setPtpForm({ ...ptpForm, promisedAmount: e.target.value })}
              className="rounded-lg border border-slate-200 px-3 py-2 text-sm"
            />
            <input
              type="date"
              required
              value={ptpForm.promiseDate}
              onChange={(e) => setPtpForm({ ...ptpForm, promiseDate: e.target.value })}
              className="rounded-lg border border-slate-200 px-3 py-2 text-sm"
            />
          </div>
          <textarea
            rows={2}
            placeholder="Remarks..."
            value={ptpForm.promiseRemarks}
            onChange={(e) => setPtpForm({ ...ptpForm, promiseRemarks: e.target.value })}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
          />
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setCreateModal(false)} className="rounded-lg border border-slate-200 px-4 py-2 text-sm">Cancel</button>
            <button type="submit" disabled={saving} className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white disabled:opacity-50">
              {saving ? 'Saving...' : 'Save PTP'}
            </button>
          </div>
        </form>
      </Modal>

      <Modal
        isOpen={Boolean(reviseTarget)}
        onClose={() => setReviseTarget(null)}
        title={reviseTarget ? `Revise PTP #${reviseTarget.id}` : ''}
        subtitle="Marks old PTP as REVISED and creates a linked new promise without overwriting history."
      >
        <form
          onSubmit={async (e) => {
            e.preventDefault();
            setSaving(true);
            try {
              await updatePtpStatus(reviseTarget.id, {
                status: 'REVISED',
                revisedPromisedAmount: Number(ptpForm.promisedAmount),
                revisedPromiseDate: ptpForm.promiseDate,
                remarks: ptpForm.promiseRemarks,
              });
              notify(`Revised PTP created (linked to #${reviseTarget.id}).`);
              setReviseTarget(null);
              loadData();
            } catch (err) {
              notify(extractApiError(err, 'Failed to revise PTP.'), 'error');
            } finally {
              setSaving(false);
            }
          }}
          className="space-y-4"
        >
          <div className="grid grid-cols-2 gap-3">
            <input
              type="number"
              required
              min="1"
              value={ptpForm.promisedAmount}
              onChange={(e) => setPtpForm({ ...ptpForm, promisedAmount: e.target.value })}
              className="rounded-lg border border-slate-200 px-3 py-2 text-sm"
            />
            <input
              type="date"
              required
              value={ptpForm.promiseDate}
              onChange={(e) => setPtpForm({ ...ptpForm, promiseDate: e.target.value })}
              className="rounded-lg border border-slate-200 px-3 py-2 text-sm"
            />
          </div>
          <textarea
            rows={2}
            placeholder="Reason for revision..."
            value={ptpForm.promiseRemarks}
            onChange={(e) => setPtpForm({ ...ptpForm, promiseRemarks: e.target.value })}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
          />
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setReviseTarget(null)} className="rounded-lg border border-slate-200 px-4 py-2 text-sm">Cancel</button>
            <button type="submit" disabled={saving} className="rounded-lg bg-amber-600 px-4 py-2 text-sm font-medium text-white disabled:opacity-50">
              {saving ? 'Saving...' : 'Create Revised PTP'}
            </button>
          </div>
        </form>
      </Modal>

      <Modal
        isOpen={Boolean(payTarget)}
        onClose={() => setPayTarget(null)}
        title={payTarget ? `Record Payment for PTP #${payTarget.id}` : ''}
        subtitle={payTarget ? `Promised: ${formatCurrency(payTarget.promisedAmount)} • Already Paid: ${formatCurrency(payTarget.paidAmount)}` : ''}
      >
        <form
          onSubmit={async (e) => {
            e.preventDefault();
            setSaving(true);
            try {
              const paidNum = Number(payForm.amount);
              const totalPaid = Number(payTarget.paidAmount || 0) + paidNum;
              const newStatus = totalPaid >= Number(payTarget.promisedAmount) ? 'FULFILLED' : 'PARTIAL_PAYMENT';
              await updatePtpStatus(payTarget.id, {
                status: newStatus,
                paidAmount: paidNum,
                paymentMode: payForm.paymentMode,
                referenceNumber: payForm.referenceNumber,
              });
              notify(`Payment recorded (${newStatus}).`);
              setPayTarget(null);
              loadData();
            } catch (err) {
              notify(extractApiError(err, 'Failed to record payment.'), 'error');
            } finally {
              setSaving(false);
            }
          }}
          className="space-y-4"
        >
          <input
            type="number"
            required
            min="1"
            placeholder="Amount Paid (INR)"
            value={payForm.amount}
            onChange={(e) => setPayForm({ ...payForm, amount: e.target.value })}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
          />
          <div className="grid grid-cols-2 gap-3">
            <select
              value={payForm.paymentMode}
              onChange={(e) => setPayForm({ ...payForm, paymentMode: e.target.value })}
              className="rounded-lg border border-slate-200 px-3 py-2 text-sm"
            >
              <option>UPI</option>
              <option>NEFT</option>
              <option>Cash</option>
              <option>Card</option>
            </select>
            <input
              type="text"
              placeholder="Reference No."
              value={payForm.referenceNumber}
              onChange={(e) => setPayForm({ ...payForm, referenceNumber: e.target.value })}
              className="rounded-lg border border-slate-200 px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setPayTarget(null)} className="rounded-lg border border-slate-200 px-4 py-2 text-sm">Cancel</button>
            <button type="submit" disabled={saving} className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white disabled:opacity-50">
              {saving ? 'Saving...' : 'Record Payment'}
            </button>
          </div>
        </form>
      </Modal>

      <Modal
        isOpen={Boolean(brokenTarget)}
        onClose={() => setBrokenTarget(null)}
        title={brokenTarget ? `Verify Broken Promise (PTP #${brokenTarget.id})` : ''}
        subtitle="Confirm payment status was checked before recording a BPTP."
      >
        <form
          onSubmit={async (e) => {
            e.preventDefault();
            setSaving(true);
            try {
              await createBptp({
                ptpId: brokenTarget.id,
                reason: brokenForm.reason,
                remarks: brokenForm.remarks,
                nextFollowUpDate: brokenForm.nextFollowUpDate || null,
              });
              notify(`PTP #${brokenTarget.id} verified and recorded as BPTP.`);
              setBrokenTarget(null);
              loadData();
            } catch (err) {
              notify(extractApiError(err, 'Failed to record BPTP.'), 'error');
            } finally {
              setSaving(false);
            }
          }}
          className="space-y-4"
        >
          <input
            type="text"
            required
            placeholder="Verified reason (e.g., No bank credit received)..."
            value={brokenForm.reason}
            onChange={(e) => setBrokenForm({ ...brokenForm, reason: e.target.value })}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
          />
          <textarea
            rows={2}
            placeholder="Remarks..."
            value={brokenForm.remarks}
            onChange={(e) => setBrokenForm({ ...brokenForm, remarks: e.target.value })}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
          />
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Next Follow-up Date</label>
            <input
              type="date"
              value={brokenForm.nextFollowUpDate}
              onChange={(e) => setBrokenForm({ ...brokenForm, nextFollowUpDate: e.target.value })}
              className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setBrokenTarget(null)} className="rounded-lg border border-slate-200 px-4 py-2 text-sm">Cancel</button>
            <button type="submit" disabled={saving} className="rounded-lg bg-rose-600 px-4 py-2 text-sm font-medium text-white disabled:opacity-50">
              {saving ? 'Saving...' : 'Confirm BPTP'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
