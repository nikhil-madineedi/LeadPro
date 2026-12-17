import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertTriangle, Handshake, ShieldCheck } from 'lucide-react';
import PageHeader from '../components/PageHeader';
import DataTable from '../components/DataTable';
import StatusBadge from '../components/StatusBadge';
import Modal from '../components/Modal';
import { useAppData } from '../context/AppDataContext';
import { createBptp, createPtp, extractApiError, fetchBptps, fetchFollowUps } from '../services/api';
import { formatCurrency, formatDateValue } from '../utils/formatters';

export default function BptpManagementPage() {
  const { currentUser, refreshVersion, notify } = useAppData();

  const [bptps, setBptps] = useState([]);
  const [overduePtps, setOverduePtps] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  const [verifyTarget, setVerifyTarget] = useState(null);
  const [newPtpCustomer, setNewPtpCustomer] = useState(null);
  const [verifyForm, setVerifyForm] = useState({ reason: '', remarks: '', nextFollowUpDate: '' });
  const [newPtpForm, setNewPtpForm] = useState({ promisedAmount: '', promiseDate: '', promiseRemarks: '' });

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [bptpList, followUps] = await Promise.all([fetchBptps(), fetchFollowUps()]);
      setBptps(bptpList || []);
      setOverduePtps(followUps?.overduePtpsForVerification || []);
    } catch (err) {
      notify(extractApiError(err, 'Failed to load BPTP records.'), 'error');
    } finally {
      setLoading(false);
    }
  }, [notify]);

  useEffect(() => {
    loadData();
  }, [loadData, currentUser.id, refreshVersion]);

  const bptpColumns = [
    { key: 'id', label: 'BPTP ID', render: (r) => <span className="font-mono text-xs font-semibold">#{r.id}</span> },
    { key: 'ptpId', label: 'Original PTP', render: (r) => <span className="font-mono text-xs text-slate-700">#{r.ptpId}</span> },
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
    { key: 'promisedAmount', label: 'Promised Amount', align: 'right', render: (r) => formatCurrency(r.promisedAmount) },
    { key: 'originalPromisedDate', label: 'Original Date', render: (r) => formatDateValue(r.originalPromisedDate) },
    { key: 'brokenDate', label: 'Broken Date', render: (r) => formatDateValue(r.brokenDate) },
    { key: 'regionName', label: 'Region', render: (r) => r.regionName || '—' },
    { key: 'employeeName', label: 'Verified By' },
    { key: 'reason', label: 'Reason' },
    { key: 'nextFollowUpDate', label: 'Next Follow-up', render: (r) => formatDateValue(r.nextFollowUpDate) },
    {
      key: 'actions',
      label: 'Follow-up Action',
      render: (r) => (
        <button
          type="button"
          onClick={() => {
            setNewPtpCustomer(r.customerDbId);
            setNewPtpForm({ promisedAmount: '', promiseDate: '', promiseRemarks: `Follow-up PTP after BPTP #${r.id}` });
          }}
          className="inline-flex items-center gap-1 rounded-md bg-blue-50 px-2.5 py-1 text-xs font-medium text-blue-700 hover:bg-blue-100"
        >
          <Handshake className="h-3.5 w-3.5" /> New PTP
        </button>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        title="Broken Promise to Pay (BPTP) Management"
        subtitle="Overdue PTPs require manual verification before recording a BPTP; all prior PTPs remain preserved in MySQL"
      />

      <div className="rounded-xl border border-amber-200 bg-amber-50/70 p-5">
        <div className="mb-3 flex items-center gap-2">
          <AlertTriangle className="h-5 w-5 text-amber-600" />
          <div>
            <h3 className="text-sm font-semibold text-amber-950">
              Overdue PTPs Flagged for Verification ({overduePtps.length})
            </h3>
            <p className="text-xs text-amber-800">
              Promises are never automatically marked broken when the date passes. Verify payment status first.
            </p>
          </div>
        </div>

        {overduePtps.length === 0 ? (
          <p className="text-sm text-amber-900">All overdue promises have been verified.</p>
        ) : (
          <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
            {overduePtps.map((p) => (
              <div key={p.id} className="flex items-center justify-between gap-3 rounded-lg border border-amber-200 bg-white p-3.5">
                <div>
                  <p className="text-sm font-semibold text-slate-900">
                    PTP #{p.id} • {p.customerName}
                  </p>
                  <p className="text-xs text-slate-500">
                    Customer ID: {p.customerId || '—'} • Real ID: {p.realid || '—'}
                  </p>
                  <p className="text-xs text-slate-600">
                    Amount: {formatCurrency(p.promisedAmount)} • Due: {formatDateValue(p.promiseDate)}
                  </p>
                </div>
                <div className="flex items-center gap-2">
                  <StatusBadge status={p.status} />
                  <button
                    type="button"
                    onClick={() => {
                      setVerifyTarget(p);
                      setVerifyForm({ reason: '', remarks: '', nextFollowUpDate: '' });
                    }}
                    className="inline-flex items-center gap-1 rounded-lg bg-rose-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-rose-700"
                  >
                    <ShieldCheck className="h-3.5 w-3.5" /> Verify &amp; Mark Broken
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      <DataTable
        columns={bptpColumns}
        rows={bptps}
        loading={loading}
        emptyMessage="No broken promise records in current scope."
      />

      <Modal
        isOpen={Boolean(verifyTarget)}
        onClose={() => setVerifyTarget(null)}
        title={verifyTarget ? `Record BPTP for PTP #${verifyTarget.id}` : ''}
      >
        <form
          onSubmit={async (e) => {
            e.preventDefault();
            setSaving(true);
            try {
              await createBptp({
                ptpId: verifyTarget.id,
                reason: verifyForm.reason,
                remarks: verifyForm.remarks,
                nextFollowUpDate: verifyForm.nextFollowUpDate || null,
              });
              notify(`PTP #${verifyTarget.id} verified and recorded as BPTP.`);
              setVerifyTarget(null);
              loadData();
            } catch (err) {
              notify(extractApiError(err, 'Failed to create BPTP.'), 'error');
            } finally {
              setSaving(false);
            }
          }}
          className="space-y-4"
        >
          <input
            type="text"
            required
            placeholder="Reason (e.g., No payment confirmed in bank MIS)"
            value={verifyForm.reason}
            onChange={(e) => setVerifyForm({ ...verifyForm, reason: e.target.value })}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
          />
          <textarea
            rows={2}
            placeholder="Verification remarks..."
            value={verifyForm.remarks}
            onChange={(e) => setVerifyForm({ ...verifyForm, remarks: e.target.value })}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
          />
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Next Follow-up Date</label>
            <input
              type="date"
              value={verifyForm.nextFollowUpDate}
              onChange={(e) => setVerifyForm({ ...verifyForm, nextFollowUpDate: e.target.value })}
              className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setVerifyTarget(null)} className="rounded-lg border border-slate-200 px-4 py-2 text-sm">Cancel</button>
            <button type="submit" disabled={saving} className="rounded-lg bg-rose-600 px-4 py-2 text-sm font-medium text-white disabled:opacity-50">
              {saving ? 'Saving...' : 'Record BPTP'}
            </button>
          </div>
        </form>
      </Modal>

      <Modal
        isOpen={Boolean(newPtpCustomer)}
        onClose={() => setNewPtpCustomer(null)}
        title="Create New PTP After BPTP"
      >
        <form
          onSubmit={async (e) => {
            e.preventDefault();
            setSaving(true);
            try {
              await createPtp({
                customerDbId: newPtpCustomer,
                promisedAmount: Number(newPtpForm.promisedAmount),
                promiseDate: newPtpForm.promiseDate,
                promiseRemarks: newPtpForm.promiseRemarks,
              });
              notify('Follow-up PTP created.');
              setNewPtpCustomer(null);
              loadData();
            } catch (err) {
              notify(extractApiError(err, 'Failed to create PTP.'), 'error');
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
              placeholder="Promised Amount (INR)"
              value={newPtpForm.promisedAmount}
              onChange={(e) => setNewPtpForm({ ...newPtpForm, promisedAmount: e.target.value })}
              className="rounded-lg border border-slate-200 px-3 py-2 text-sm"
            />
            <input
              type="date"
              required
              value={newPtpForm.promiseDate}
              onChange={(e) => setNewPtpForm({ ...newPtpForm, promiseDate: e.target.value })}
              className="rounded-lg border border-slate-200 px-3 py-2 text-sm"
            />
          </div>
          <textarea
            rows={2}
            value={newPtpForm.promiseRemarks}
            onChange={(e) => setNewPtpForm({ ...newPtpForm, promiseRemarks: e.target.value })}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
          />
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setNewPtpCustomer(null)} className="rounded-lg border border-slate-200 px-4 py-2 text-sm">Cancel</button>
            <button type="submit" disabled={saving} className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white disabled:opacity-50">
              {saving ? 'Saving...' : 'Create PTP'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
