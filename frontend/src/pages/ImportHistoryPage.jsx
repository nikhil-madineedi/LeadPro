import { useCallback, useEffect, useState } from 'react';
import { CheckCircle2, XCircle, AlertTriangle, FileSpreadsheet, Eye } from 'lucide-react';
import PageHeader from '../components/PageHeader';
import StatusBadge from '../components/StatusBadge';
import DataTable from '../components/DataTable';
import { useAppData } from '../context/AppDataContext';
import {
  approveDailyExcelBatch,
  extractApiError,
  fetchDailyExcelBatchById,
  fetchDailyExcelBatches,
  fetchImportHistory,
  rejectDailyExcelBatch,
} from '../services/api';
import { formatDateValue, formatNumber } from '../utils/formatters';

export default function ImportHistoryPage() {
  const { notify, triggerRefresh, refreshVersion } = useAppData();

  const [tab, setTab] = useState('daily');
  const [dailyBatches, setDailyBatches] = useState([]);
  const [masterHistory, setMasterHistory] = useState([]);
  const [selectedBatch, setSelectedBatch] = useState(null);
  const [loading, setLoading] = useState(true);
  const [acting, setActing] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [batches, masters] = await Promise.all([
        fetchDailyExcelBatches(),
        fetchImportHistory(),
      ]);
      setDailyBatches(batches || []);
      setMasterHistory(masters || []);
    } catch (err) {
      notify(extractApiError(err, 'Failed to load import history.'), 'error');
    } finally {
      setLoading(false);
    }
  }, [notify]);

  useEffect(() => {
    loadData();
  }, [loadData, refreshVersion]);

  const inspectBatch = async (id) => {
    try {
      const detail = await fetchDailyExcelBatchById(id);
      setSelectedBatch(detail);
    } catch (err) {
      notify(extractApiError(err, 'Failed to inspect daily batch details.'), 'error');
    }
  };

  const handleApprove = async (id) => {
    setActing(true);
    try {
      const updated = await approveDailyExcelBatch(id);
      setSelectedBatch(updated);
      notify('Daily Excel batch approved — database & OCBC NPA Reports updated.');
      triggerRefresh();
      await loadData();
    } catch (err) {
      notify(extractApiError(err, 'Approval failed.'), 'error');
    } finally {
      setActing(false);
    }
  };

  const handleReject = async (id) => {
    setActing(true);
    try {
      const updated = await rejectDailyExcelBatch(id);
      setSelectedBatch(updated);
      notify('Daily Excel batch rejected.');
      await loadData();
    } catch (err) {
      notify(extractApiError(err, 'Rejection failed.'), 'error');
    } finally {
      setActing(false);
    }
  };

  const dailyCols = [
    {
      key: 'originalFileName',
      label: 'Workbook File',
      render: (r) => (
        <div>
          <p className="font-semibold text-slate-800">{r.originalFileName}</p>
          <p className="text-xs text-slate-500">
            Report Date: {r.reportingDate ? formatDateValue(r.reportingDate) : '—'} · Uploaded {formatDateValue(r.uploadedAt)}
          </p>
        </div>
      ),
    },
    {
      key: 'status',
      label: 'Status',
      render: (r) => (
        <div className="flex flex-wrap items-center gap-1.5">
          <StatusBadge value={r.status} />
          {r.hasDiscrepancies && (
            <span className="inline-flex items-center gap-1 rounded-full bg-amber-100 px-2 py-0.5 text-[11px] font-medium text-amber-800">
              <AlertTriangle className="h-3 w-3" /> Discrepancies
            </span>
          )}
        </div>
      ),
    },
    {
      key: 'counts',
      label: 'Extracted Rows',
      render: (r) => (
        <div className="text-xs text-slate-600">
          <span className="font-medium text-slate-800">{formatNumber(r.totalRowsProcessed)}</span> total ·{' '}
          <span className="text-emerald-700">{r.paymentUpdatesCount} pay</span> ·{' '}
          <span className="text-blue-700">{r.newPtpsCount} PTP</span> ·{' '}
          <span className="text-rose-700">{r.newBptpsCount} BPTP</span> ·{' '}
          <span>{r.newActivitiesCount} feedback</span>
        </div>
      ),
    },
    {
      key: 'issues',
      label: 'Dup / Unmatched',
      render: (r) => (
        <div className="text-xs text-slate-600">
          {r.duplicateRecordsSkippedCount} dup ·{' '}
          <span className={r.unmatchedCustomersCount > 0 ? 'font-semibold text-amber-700' : ''}>
            {r.unmatchedCustomersCount} unmatched
          </span>
        </div>
      ),
    },
    {
      key: 'actions',
      label: 'Review',
      render: (r) => (
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => inspectBatch(r.id)}
            className="inline-flex items-center gap-1 rounded-md border border-slate-300 bg-white px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50"
          >
            <Eye className="h-3.5 w-3.5" /> Inspect
          </button>
          {r.status === 'PENDING_APPROVAL' && (
            <button
              type="button"
              disabled={acting}
              onClick={() => handleApprove(r.id)}
              className="inline-flex items-center gap-1 rounded-md bg-emerald-600 px-2.5 py-1 text-xs font-medium text-white hover:bg-emerald-700 disabled:opacity-50"
            >
              <CheckCircle2 className="h-3.5 w-3.5" /> Approve
            </button>
          )}
        </div>
      ),
    },
  ];

  const masterCols = [
    { key: 'originalFileName', label: 'Bank File', render: (r) => <span className="font-semibold text-slate-800">{r.originalFileName}</span> },
    { key: 'uploadDate', label: 'Uploaded At', render: (r) => formatDateValue(r.uploadDate) },
    { key: 'totalRecords', label: 'Total Rows', render: (r) => formatNumber(r.totalRecords) },
    {
      key: 'buckets',
      label: 'N1 / N2 / N3 Imported',
      render: (r) => (
        <span className="text-xs font-medium text-slate-700">
          N1: {r.n1Count} · N2: {r.n2Count} · N3: {r.n3Count} (Total {r.successfulRecords})
        </span>
      ),
    },
    { key: 'excludedRecords', label: 'Excluded', render: (r) => formatNumber(r.excludedRecords) },
    { key: 'autoAssignedRecords', label: 'Auto-Assigned', render: (r) => formatNumber(r.autoAssignedRecords) },
    { key: 'importStatus', label: 'Status', render: (r) => <StatusBadge value={r.importStatus} /> },
  ];

  const unmatchedRows = (selectedBatch?.stagedRows || []).filter(
    (s) => s.status === 'UNMATCHED' || s.status === 'INVALID' || s.status === 'MANUAL_REVIEW'
  );

  return (
    <div className="space-y-6">
      <PageHeader
        title="Import History, Validation & Unmatched Review"
        subtitle="Audit every uploaded Main NPA file and Daily Regional workbook, inspect unmatched rows, and verify reconciliations"
      />

      <div className="flex flex-wrap gap-2 border-b border-slate-200 pb-3">
        <button
          type="button"
          onClick={() => setTab('daily')}
          className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-medium ${
            tab === 'daily' ? 'bg-blue-600 text-white' : 'bg-white text-slate-600 ring-1 ring-slate-200 hover:bg-slate-50'
          }`}
        >
          <FileSpreadsheet className="h-4 w-4" />
          Daily Regional Workbooks ({dailyBatches.length})
        </button>
        <button
          type="button"
          onClick={() => setTab('master')}
          className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-medium ${
            tab === 'master' ? 'bg-blue-600 text-white' : 'bg-white text-slate-600 ring-1 ring-slate-200 hover:bg-slate-50'
          }`}
        >
          <FileSpreadsheet className="h-4 w-4" />
          Main Bank NPA Imports ({masterHistory.length})
        </button>
      </div>

      {tab === 'daily' ? (
        <DataTable
          columns={dailyCols}
          rows={dailyBatches}
          loading={loading}
          emptyMessage="No Daily Regional workbooks uploaded yet."
        />
      ) : (
        <DataTable
          columns={masterCols}
          rows={masterHistory}
          loading={loading}
          emptyMessage="No Main Bank NPA workbooks uploaded yet."
        />
      )}

      {selectedBatch && (
        <div className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-3">
            <div>
              <h3 className="text-base font-semibold text-slate-900">
                Batch #{selectedBatch.id}: {selectedBatch.originalFileName}
              </h3>
              <p className="text-xs text-slate-500">
                Sheets detected: {(selectedBatch.sheetsDetected || []).join(', ') || 'Single Sheet'} · Reporting Date:{' '}
                {selectedBatch.reportingDate || '—'}
              </p>
            </div>
            <div className="flex items-center gap-2">
              {selectedBatch.status === 'PENDING_APPROVAL' && (
                <>
                  <button
                    type="button"
                    disabled={acting}
                    onClick={() => handleApprove(selectedBatch.id)}
                    className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3.5 py-2 text-xs font-medium text-white hover:bg-emerald-700 disabled:opacity-50"
                  >
                    <CheckCircle2 className="h-4 w-4" /> Approve & Apply to Database
                  </button>
                  <button
                    type="button"
                    disabled={acting}
                    onClick={() => handleReject(selectedBatch.id)}
                    className="inline-flex items-center gap-1.5 rounded-lg border border-rose-300 bg-white px-3.5 py-2 text-xs font-medium text-rose-700 hover:bg-rose-50 disabled:opacity-50"
                  >
                    <XCircle className="h-4 w-4" /> Reject
                  </button>
                </>
              )}
              <button
                type="button"
                onClick={() => setSelectedBatch(null)}
                className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-medium text-slate-600 hover:bg-slate-50"
              >
                Close
              </button>
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3 sm:grid-cols-4 lg:grid-cols-8">
            <MetricPill label="Processed" value={selectedBatch.totalRowsProcessed} />
            <MetricPill label="Master Updates" value={selectedBatch.updatedCustomersCount} />
            <MetricPill label="Payments" value={selectedBatch.paymentUpdatesCount} />
            <MetricPill label="PTPs" value={selectedBatch.newPtpsCount} />
            <MetricPill label="BPTPs" value={selectedBatch.newBptpsCount} />
            <MetricPill label="Feedback Logs" value={selectedBatch.newActivitiesCount} />
            <MetricPill label="Duplicates Skipped" value={selectedBatch.duplicateRecordsSkippedCount} />
            <MetricPill label="Unmatched / Review" value={selectedBatch.unmatchedCustomersCount + selectedBatch.invalidRowsCount} warn={selectedBatch.unmatchedCustomersCount > 0} />
          </div>

          {(selectedBatch.reconciliationDiscrepancies || []).length > 0 && (
            <div className="rounded-lg border border-amber-200 bg-amber-50 p-4">
              <p className="mb-2 flex items-center gap-2 text-sm font-semibold text-amber-900">
                <AlertTriangle className="h-4 w-4 text-amber-600" />
                Reconciliation Discrepancies ({selectedBatch.reconciliationDiscrepancies.length})
              </p>
              <div className="space-y-1.5 text-xs text-amber-900">
                {selectedBatch.reconciliationDiscrepancies.map((d, i) => (
                  <div key={i} className="rounded bg-white/70 px-3 py-1.5">
                    <span className="font-semibold">{d.section} · {d.metric}:</span> Source = <b>{d.sourceValue}</b>, Calculated = <b>{d.calculatedValue}</b>
                    {d.note ? ` (${d.note})` : ''}
                  </div>
                ))}
              </div>
            </div>
          )}

          <div>
            <h4 className="mb-2 text-sm font-semibold text-slate-800">
              Unmatched & Manual Review Queue ({unmatchedRows.length})
            </h4>
            {unmatchedRows.length === 0 ? (
              <p className="rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2 text-xs text-emerald-800">
                All staged rows matched customers cleanly via realid / customer_id.
              </p>
            ) : (
              <div className="max-h-72 overflow-auto rounded-lg border border-slate-200">
                <table className="min-w-full divide-y divide-slate-200 text-xs">
                  <thead className="bg-slate-50 text-left font-semibold text-slate-600">
                    <tr>
                      <th className="px-3 py-2">Sheet / Row</th>
                      <th className="px-3 py-2">Real ID</th>
                      <th className="px-3 py-2">Customer / Phone</th>
                      <th className="px-3 py-2">Caller</th>
                      <th className="px-3 py-2">Status</th>
                      <th className="px-3 py-2">Reason</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {unmatchedRows.slice(0, 100).map((row, idx) => (
                      <tr key={idx}>
                        <td className="px-3 py-2 font-medium text-slate-800">{row.sheetName} #{row.rowNumber}</td>
                        <td className="px-3 py-2 font-mono text-slate-700">{row.realid || row.customerId || '—'}</td>
                        <td className="px-3 py-2">{row.customerName || row.mobileNo || '—'}</td>
                        <td className="px-3 py-2">{row.callerName || '—'}</td>
                        <td className="px-3 py-2"><StatusBadge value={row.status} /></td>
                        <td className="px-3 py-2 text-amber-800">{row.reason}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}

function MetricPill({ label, value, warn = false }) {
  return (
    <div className={`rounded-lg border p-2.5 ${warn ? 'border-amber-300 bg-amber-50' : 'border-slate-200 bg-slate-50'}`}>
      <p className="text-[11px] text-slate-500">{label}</p>
      <p className={`text-base font-bold ${warn ? 'text-amber-800' : 'text-slate-900'}`}>{value ?? 0}</p>
    </div>
  );
}
