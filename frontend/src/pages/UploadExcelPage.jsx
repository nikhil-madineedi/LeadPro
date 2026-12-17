import { useCallback, useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  FileSpreadsheet,
  UploadCloud,
  ShieldCheck,
  AlertTriangle,
  UserCheck,
  CheckCircle2,
  XCircle,
} from 'lucide-react';
import PageHeader from '../components/PageHeader';
import DataTable from '../components/DataTable';
import StatusBadge from '../components/StatusBadge';
import ReconciliationDiscrepanciesPanel from '../components/ReconciliationDiscrepanciesPanel';
import Modal from '../components/Modal';
import { useAppData } from '../context/AppDataContext';
import {
  approveDailyExcelBatch,
  extractApiError,
  fetchDailyExcelBatchById,
  fetchDailyExcelBatches,
  fetchImportHistory,
  rejectDailyExcelBatch,
  stageDailyExcel,
  uploadExcelFile,
} from '../services/api';
import { formatCurrency, formatDateTime, formatNumber } from '../utils/formatters';

export default function UploadExcelPage() {
  const { triggerRefresh, notify } = useAppData();
  const [mode, setMode] = useState('daily'); // 'daily' | 'master'

  // Daily Excel Stage / Review / Approve State
  const dailyInputRef = useRef(null);
  const [dailyFile, setDailyFile] = useState(null);
  const [reportingDate, setReportingDate] = useState('');
  const [stagingDaily, setStagingDaily] = useState(false);
  const [dailyBatches, setDailyBatches] = useState([]);
  const [activeBatch, setActiveBatch] = useState(null);
  const [batchFilter, setBatchFilter] = useState('ALL'); // ALL | UNMATCHED
  const [applyingBatch, setApplyingBatch] = useState(false);

  // Master Bank Allocation Excel Upload State
  const fileInputRef = useRef(null);
  const [selectedFile, setSelectedFile] = useState(null);
  const [uploading, setUploading] = useState(false);
  const [progress, setProgress] = useState(0);
  const [duplicateInfo, setDuplicateInfo] = useState(null);
  const [history, setHistory] = useState([]);
  const [loadingHistory, setLoadingHistory] = useState(true);
  const [lastSummary, setLastSummary] = useState(null);

  const loadAll = useCallback(async () => {
    setLoadingHistory(true);
    try {
      const [masterHist, batches] = await Promise.all([
        fetchImportHistory(),
        fetchDailyExcelBatches(),
      ]);
      setHistory(masterHist || []);
      setDailyBatches(batches || []);
      if (masterHist && masterHist.length > 0 && !lastSummary) {
        setLastSummary(masterHist[0]);
      }
      if (batches && batches.length > 0 && !activeBatch) {
        const detailed = await fetchDailyExcelBatchById(batches[0].id).catch(() => batches[0]);
        setActiveBatch(detailed);
      }
    } catch (err) {
      notify(extractApiError(err, 'Failed to load upload history.'), 'error');
    } finally {
      setLoadingHistory(false);
    }
  }, [activeBatch, lastSummary, notify]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const handleStageDaily = async () => {
    if (!dailyFile) return;
    setStagingDaily(true);
    try {
      const batch = await stageDailyExcel(dailyFile, reportingDate || undefined);
      setActiveBatch(batch);
      setDailyFile(null);
      if (dailyInputRef.current) dailyInputRef.current.value = '';
      notify(
        `Staged "${batch.originalFileName}": ${(batch.sheetsDetected || []).length} sheet(s) scanned, ${batch.paymentUpdatesCount} payments, ${batch.newPtpsCount} PTPs, ${batch.newBptpsCount} BPTPs, ${batch.unmatchedCustomersCount} unmatched.`
      );
      await loadAll();
    } catch (err) {
      notify(extractApiError(err, 'Failed to stage daily Excel file.'), 'error');
    } finally {
      setStagingDaily(false);
    }
  };

  const handleApproveBatch = async (batchId) => {
    setApplyingBatch(true);
    try {
      const updated = await approveDailyExcelBatch(batchId);
      setActiveBatch(updated);
      notify(`Approved & applied Daily Excel batch #${batchId} into database!`);
      triggerRefresh();
      await loadAll();
    } catch (err) {
      notify(extractApiError(err, 'Approval failed.'), 'error');
    } finally {
      setApplyingBatch(false);
    }
  };

  const handleRejectBatch = async (batchId) => {
    setApplyingBatch(true);
    try {
      const updated = await rejectDailyExcelBatch(batchId);
      setActiveBatch(updated);
      notify(`Rejected Daily Excel batch #${batchId}. No database records changed.`);
      await loadAll();
    } catch (err) {
      notify(extractApiError(err, 'Reject failed.'), 'error');
    } finally {
      setApplyingBatch(false);
    }
  };

  const inspectDailyBatch = async (id) => {
    try {
      const detail = await fetchDailyExcelBatchById(id);
      setActiveBatch(detail);
    } catch (err) {
      notify(extractApiError(err, 'Could not load batch details.'), 'error');
    }
  };

  const handleMasterPick = (file) => {
    if (!file) return;
    const lower = file.name.toLowerCase();
    if (!lower.endsWith('.xlsx') && !lower.endsWith('.csv')) {
      notify('Only .xlsx and .csv files are supported.', 'error');
      return;
    }
    setSelectedFile(file);
  };

  const executeMasterImport = async (forceDuplicate = false) => {
    if (!selectedFile) return;
    setUploading(true);
    setProgress(0);
    setDuplicateInfo(null);
    try {
      const result = await uploadExcelFile(selectedFile, forceDuplicate, (evt) => {
        if (evt.total) setProgress(Math.round((evt.loaded * 100) / evt.total));
      });
      setLastSummary(result);
      setSelectedFile(null);
      if (fileInputRef.current) fileInputRef.current.value = '';
      notify(
        `Imported ${result.successfulRecords} N1/N2/N3 customers (Auto-assigned to Regional Heads: ${result.autoAssignedCount || 0}, Flagged: ${result.flaggedCount || 0}, Duplicates skipped: ${result.duplicateSkippedCount || 0}).`
      );
      triggerRefresh();
      await loadAll();
    } catch (err) {
      if (err?.response?.status === 409 && err?.response?.data?.duplicate) {
        setDuplicateInfo(err.response.data);
      } else {
        notify(extractApiError(err, 'Excel upload failed.'), 'error');
      }
    } finally {
      setUploading(false);
    }
  };

  const historyColumns = [
    { key: 'originalFileName', label: 'Original File', render: (r) => <span className="font-medium text-slate-900">{r.originalFileName}</span> },
    { key: 'totalRecords', label: 'Total', align: 'right', render: (r) => formatNumber(r.totalRecords) },
    { key: 'n1Count', label: 'N1', align: 'right', render: (r) => formatNumber(r.n1Count) },
    { key: 'n2Count', label: 'N2', align: 'right', render: (r) => formatNumber(r.n2Count) },
    { key: 'n3Count', label: 'N3', align: 'right', render: (r) => formatNumber(r.n3Count) },
    { key: 'successfulRecords', label: 'Selected', align: 'right', render: (r) => <span className="font-semibold text-emerald-700">{formatNumber(r.successfulRecords)}</span> },
    { key: 'autoAssignedRecords', label: 'RH Assigned', align: 'right', render: (r) => <span className="font-medium text-blue-700">{formatNumber(r.autoAssignedRecords || 0)}</span> },
    { key: 'flaggedRecords', label: 'Flagged', align: 'right', render: (r) => <span className={r.flaggedRecords > 0 ? 'font-semibold text-amber-700' : 'text-slate-500'}>{formatNumber(r.flaggedRecords || 0)}</span> },
    { key: 'duplicateSkippedRecords', label: 'Dup Skipped', align: 'right', render: (r) => formatNumber(r.duplicateSkippedRecords || 0) },
    { key: 'excludedRecords', label: 'Excluded', align: 'right', render: (r) => formatNumber(r.excludedRecords) },
    { key: 'uploadDate', label: 'Upload Time', render: (r) => formatDateTime(r.uploadDate) },
    { key: 'importStatus', label: 'Status', render: (r) => <StatusBadge status={r.importStatus} /> },
  ];

  const batchColumns = [
    { key: 'id', label: 'Batch #', render: (r) => <span className="font-mono text-xs font-semibold">#{r.id}</span> },
    { key: 'originalFileName', label: 'Daily Report File', render: (r) => <span className="font-medium text-slate-900">{r.originalFileName}</span> },
    { key: 'totalRowsProcessed', label: 'Rows', align: 'right' },
    { key: 'updatedCustomersCount', label: 'Updated', align: 'right' },
    { key: 'paymentUpdatesCount', label: 'Payments', align: 'right' },
    { key: 'newPtpsCount', label: 'New PTPs', align: 'right' },
    { key: 'newActivitiesCount', label: 'Activities', align: 'right' },
    { key: 'manualReviewCount', label: 'Manual Review', align: 'right', render: (r) => <span className={r.manualReviewCount > 0 ? 'font-semibold text-amber-700' : ''}>{r.manualReviewCount}</span> },
    { key: 'uploadedAt', label: 'Uploaded', render: (r) => formatDateTime(r.uploadedAt) },
    { key: 'status', label: 'Status', render: (r) => <StatusBadge status={r.status} /> },
    {
      key: 'actions',
      label: 'Review',
      render: (r) => (
        <button
          type="button"
          onClick={() => inspectDailyBatch(r.id)}
          className="rounded border border-slate-200 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100"
        >
          Open Summary
        </button>
      ),
    },
  ];

  const displayName = lastSummary?.fileName || lastSummary?.originalFileName;

  return (
    <div className="space-y-6">
      <PageHeader
        title="Excel Upload"
        subtitle="Option A: Daily Regional Multi-Sheet Workbook (Master, Payment, PTP, BPTP, MIS, Feedback, Sheet1) · Option B: Main Bank NPA Master Import"
      />

      <div className="flex flex-wrap gap-2">
        <button
          type="button"
          onClick={() => setMode('daily')}
          className={`rounded-lg px-4 py-2 text-sm font-medium ${
            mode === 'daily' ? 'bg-blue-600 text-white shadow-sm' : 'border border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
          }`}
        >
          Daily Regional Excel Upload (Multi-Sheet &amp; Auto OCBC Reports)
        </button>
        <button
          type="button"
          onClick={() => setMode('master')}
          className={`rounded-lg px-4 py-2 text-sm font-medium ${
            mode === 'master' ? 'bg-blue-600 text-white shadow-sm' : 'border border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
          }`}
        >
          Main Bank NPA Excel Upload (First cd_bucket N1/N2/N3)
        </button>
      </div>

      {mode === 'daily' && (
        <div className="space-y-6">
          <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <div
              onClick={() => !stagingDaily && dailyInputRef.current?.click()}
              className="flex cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-dashed border-blue-200 bg-blue-50/30 px-6 py-8 text-center hover:border-blue-500"
            >
              <UploadCloud className="h-9 w-9 text-blue-600" />
              <p className="mt-2.5 text-sm font-semibold text-slate-900">
                {dailyFile ? dailyFile.name : 'Select Daily Regional Excel Workbook (.xlsx / .csv)'}
              </p>
              <p className="mt-1 text-xs text-slate-500">
                Matches by realid across Master, Payment, PTP, BPTP, Feedback, MIS &amp; Sheet1 and auto-generates OCBC NPA Reports
              </p>
              <input
                ref={dailyInputRef}
                type="file"
                accept=".xlsx,.csv"
                className="hidden"
                onChange={(e) => setDailyFile(e.target.files?.[0] || null)}
              />
            </div>

            <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
              <div className="flex flex-wrap items-center gap-3 text-xs text-slate-600">
                <div className="flex items-center gap-1.5">
                  <ShieldCheck className="h-4 w-4 text-emerald-600" />
                  <span>Historical records never overwritten; duplicates skipped &amp; unmatched rows flagged.</span>
                </div>
                <div className="flex items-center gap-2">
                  <label className="font-medium text-slate-700">Reporting Date (Optional):</label>
                  <input
                    type="date"
                    value={reportingDate}
                    onChange={(e) => setReportingDate(e.target.value)}
                    className="rounded-md border border-slate-300 px-2.5 py-1 text-xs"
                  />
                </div>
              </div>
              <button
                type="button"
                disabled={!dailyFile || stagingDaily}
                onClick={handleStageDaily}
                className="inline-flex items-center gap-2 rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white shadow-sm hover:bg-blue-700 disabled:opacity-50"
              >
                <FileSpreadsheet className="h-4 w-4" /> {stagingDaily ? 'Scanning Workbook...' : 'Stage & Validate Workbook'}
              </button>
            </div>
          </div>

          {activeBatch && (
            <div className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-3">
                <div>
                  <div className="flex flex-wrap items-center gap-2">
                    <h3 className="text-base font-semibold text-slate-900">
                      Daily Import Summary — Batch #{activeBatch.id} ({activeBatch.originalFileName})
                    </h3>
                    <StatusBadge status={activeBatch.status} />
                  </div>
                  <p className="mt-1 text-xs text-slate-500">
                    Uploaded {formatDateTime(activeBatch.uploadedAt)} by {activeBatch.uploadedBy}
                    {activeBatch.reportingDate ? ` · Reporting Date: ${activeBatch.reportingDate}` : ''}
                    {activeBatch.sheetsDetected?.length > 0 ? ` · Sheets: ${activeBatch.sheetsDetected.join(', ')}` : ''}
                  </p>
                </div>
                <div className="flex flex-wrap items-center gap-2">
                  {activeBatch.status === 'APPROVED' && (
                    <Link
                      to="/ocbc-report"
                      className="inline-flex items-center gap-1.5 rounded-lg bg-blue-600 px-3.5 py-2 text-xs font-semibold text-white hover:bg-blue-700"
                    >
                      View Auto-Generated OCBC NPA Reports →
                    </Link>
                  )}
                  {activeBatch.status === 'PENDING_APPROVAL' && (
                    <>
                      <button
                        type="button"
                        disabled={applyingBatch}
                        onClick={() => handleRejectBatch(activeBatch.id)}
                        className="inline-flex items-center gap-1.5 rounded-lg border border-rose-200 bg-rose-50 px-3.5 py-2 text-xs font-semibold text-rose-700 hover:bg-rose-100"
                      >
                        <XCircle className="h-4 w-4" /> Reject
                      </button>
                      <button
                        type="button"
                        disabled={applyingBatch || activeBatch.identicalFile}
                        onClick={() => handleApproveBatch(activeBatch.id)}
                        className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-4 py-2 text-xs font-semibold text-white hover:bg-emerald-700 disabled:cursor-not-allowed disabled:opacity-50"
                      >
                        <CheckCircle2 className="h-4 w-4" />
                        {activeBatch.identicalFile
                          ? 'Already Processed (Identical File)'
                          : applyingBatch
                          ? 'Applying...'
                          : 'Approve & Generate OCBC Reports'}
                      </button>
                    </>
                  )}
                </div>
              </div>

              {activeBatch.identicalFile && (
                <div className="rounded-lg border border-blue-200 bg-blue-50 p-3 text-xs text-blue-900">
                  <p className="font-semibold">
                    Exact File Already Processed (Batch #{activeBatch.changeSummary?.previousBatchId || 'Previous'})
                  </p>
                  <p className="mt-0.5 text-blue-800">
                    All rows and report figures match the previously approved workbook. Duplicate imports and unchanged re-writes are blocked.
                  </p>
                </div>
              )}

              {(activeBatch.changeSummary?.reportChanges?.length > 0 || activeBatch.changeSummary?.trackerChanges?.length > 0) && (
                <div className="rounded-lg border border-slate-200 bg-slate-50 p-3 text-xs">
                  <p className="mb-1.5 font-semibold text-slate-800">Report Change Detection Summary</p>
                  <div className="flex flex-wrap gap-2">
                    {(activeBatch.changeSummary?.reportChanges || []).map((rc, i) => (
                      <span key={`rc_${i}`} className="inline-flex items-center gap-1.5 rounded-md bg-white px-2.5 py-1 ring-1 ring-slate-200">
                        <span className="font-medium text-slate-800">OCBC Daily ({rc.reportDate}):</span>
                        <StatusBadge status={rc.status} />
                      </span>
                    ))}
                    {(activeBatch.changeSummary?.trackerChanges || []).map((tc, i) => (
                      <span key={`tc_${i}`} className="inline-flex items-center gap-1.5 rounded-md bg-white px-2.5 py-1 ring-1 ring-slate-200">
                        <span className="font-medium text-slate-800">Tracker ({tc.trackerDate}):</span>
                        <StatusBadge status={tc.status} />
                      </span>
                    ))}
                  </div>
                </div>
              )}

              <ReconciliationDiscrepanciesPanel
                discrepancies={activeBatch.reconciliationDiscrepancies}
                title="Reconciliation Discrepancies Detected"
              />

              <div className="grid grid-cols-2 gap-3 sm:grid-cols-6">
                {[
                  ['Total Rows', activeBatch.totalRowsProcessed, 'text-slate-900'],
                  ['New Records', activeBatch.changeSummary?.newCount ?? activeBatch.newRecordsCreatedCount, 'text-emerald-700'],
                  ['Modified Values', activeBatch.modifiedCount ?? activeBatch.changeSummary?.modifiedCount ?? 0, 'text-blue-700'],
                  ['Unchanged (Skipped)', activeBatch.unchangedCount ?? activeBatch.changeSummary?.unchangedCount ?? 0, 'text-slate-600'],
                  ['Duplicates (Skipped)', activeBatch.duplicateRecordsSkippedCount, 'text-slate-600'],
                  ['Unmatched / Invalid', `${activeBatch.unmatchedCustomersCount} / ${activeBatch.invalidRowsCount}`, 'text-amber-700'],
                ].map(([label, val, cls]) => (
                  <div key={label} className="rounded-lg border border-slate-100 bg-slate-50 px-3 py-2">
                    <p className="text-[11px] font-medium text-slate-500">{label}</p>
                    <p className={`mt-0.5 text-base font-bold ${cls}`}>{val}</p>
                  </div>
                ))}
              </div>

              {activeBatch.changeSummary?.modifications?.length > 0 && (
                <div className="space-y-1.5">
                  <p className="text-xs font-semibold text-slate-800">
                    Detected Value Modifications ({activeBatch.changeSummary.modifications.length}) — Previous vs New
                  </p>
                  <div className="max-h-56 overflow-auto rounded-lg border border-blue-200">
                    <table className="min-w-full divide-y divide-slate-200 text-xs">
                      <thead className="bg-blue-50 text-left text-slate-700">
                        <tr>
                          <th className="px-3 py-2">Sheet / Row</th>
                          <th className="px-3 py-2">Identifier / Customer</th>
                          <th className="px-3 py-2">Field Changed</th>
                          <th className="px-3 py-2">Previous Value</th>
                          <th className="px-3 py-2">New Value</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100">
                        {activeBatch.changeSummary.modifications.map((m, idx) => (
                          <tr key={idx} className="bg-white">
                            <td className="px-3 py-1.5 font-mono">{m.sheet}{m.rowNumber ? ` #${m.rowNumber}` : ''}</td>
                            <td className="px-3 py-1.5 font-medium text-slate-900">
                              {m.customerName} ({m.identifier})
                            </td>
                            <td className="px-3 py-1.5 font-semibold text-slate-700">{m.field}</td>
                            <td className="px-3 py-1.5 text-rose-700 line-through">{m.previousValue}</td>
                            <td className="px-3 py-1.5 font-semibold text-emerald-700">{m.newValue}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              )}

              {activeBatch.stagedRows?.length > 0 && (
                <div className="space-y-2">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="text-xs font-semibold text-slate-700">
                      Staged Rows ({activeBatch.stagedRows.length})
                    </span>
                    <div className="flex flex-wrap gap-1.5">
                      {[
                        ['ALL', 'All Rows'],
                        ['READY', `Changes Only (${activeBatch.stagedRows.filter((r) => r.status === 'READY').length})`],
                        ['UNCHANGED', `Unchanged / Dup (${activeBatch.stagedRows.filter((r) => r.status === 'UNCHANGED' || r.status === 'SKIPPED').length})`],
                        ['UNMATCHED', `Unmatched / Review (${activeBatch.stagedRows.filter((r) => r.status === 'UNMATCHED' || r.status === 'INVALID' || r.status === 'MANUAL_REVIEW').length})`],
                      ].map(([key, label]) => (
                        <button
                          key={key}
                          type="button"
                          onClick={() => setBatchFilter(key)}
                          className={`rounded px-2.5 py-1 text-xs font-medium ${
                            batchFilter === key ? 'bg-slate-900 text-white' : 'bg-slate-100 text-slate-600'
                          }`}
                        >
                          {label}
                        </button>
                      ))}
                    </div>
                  </div>
                  <div className="max-h-72 overflow-auto rounded-lg border border-slate-200">
                    <table className="min-w-full divide-y divide-slate-200 text-xs">
                      <thead className="bg-slate-50 text-left text-slate-600">
                        <tr>
                          <th className="px-3 py-2">Sheet / Row</th>
                          <th className="px-3 py-2">Customer / Real ID</th>
                          <th className="px-3 py-2">Caller</th>
                          <th className="px-3 py-2">Change / Action</th>
                          <th className="px-3 py-2">Updates Extracted</th>
                          <th className="px-3 py-2">Status / Notes</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100">
                        {activeBatch.stagedRows
                          .filter((row) => {
                            if (batchFilter === 'ALL') return true;
                            if (batchFilter === 'READY') return row.status === 'READY';
                            if (batchFilter === 'UNCHANGED') return row.status === 'UNCHANGED' || row.status === 'SKIPPED';
                            return row.status === 'UNMATCHED' || row.status === 'INVALID' || row.status === 'MANUAL_REVIEW';
                          })
                          .slice(0, 150)
                          .map((row, idx) => (
                            <tr key={idx} className={row.status === 'UNMATCHED' || row.status === 'MANUAL_REVIEW' ? 'bg-amber-50/70' : row.changeType === 'MODIFIED' ? 'bg-blue-50/50' : ''}>
                              <td className="px-3 py-2 font-mono">{row.sheet ? `${row.sheet} #${row.rowNumber}` : row.rowNumber}</td>
                              <td className="px-3 py-2 font-medium text-slate-900">
                                {row.customerName || '—'} {row.realid ? `(${row.realid})` : row.customerId ? `(${row.customerId})` : ''}
                              </td>
                              <td className="px-3 py-2">{row.callerName || '—'}</td>
                              <td className="px-3 py-2">
                                <div className="flex flex-wrap gap-1">
                                  {row.changeType && <StatusBadge status={row.changeType} />}
                                  <StatusBadge status={row.action || row.status} />
                                </div>
                              </td>
                              <td className="px-3 py-2 text-slate-700">
                                {[
                                  row.paidAmount ? `Pay ${formatCurrency(row.paidAmount)}` : null,
                                  row.ptpAmount ? `PTP ${formatCurrency(row.ptpAmount)} (${row.ptpDate || ''})` : null,
                                  row.isBptp ? 'BPTP' : null,
                                  row.recoveryStatus ? row.recoveryStatus : null,
                                  row.nextFollowUpDate ? `FU ${row.nextFollowUpDate}` : null,
                                ].filter(Boolean).join(' • ') || '—'}
                              </td>
                              <td className="px-3 py-2 text-slate-600">{row.reason || row.status}</td>
                            </tr>
                          ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              )}
            </div>
          )}

          <div>
            <h3 className="mb-3 text-sm font-semibold text-slate-900">Daily Report Upload &amp; Approval History</h3>
            <DataTable columns={batchColumns} rows={dailyBatches} loading={loadingHistory} emptyMessage="No daily Excel batches staged yet." />
          </div>
        </div>
      )}

      {mode === 'master' && (
        <div className="space-y-6">
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
            <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm lg:col-span-2">
              <div
                onClick={() => !uploading && fileInputRef.current?.click()}
                onDragOver={(e) => e.preventDefault()}
                onDrop={(e) => {
                  e.preventDefault();
                  if (!uploading) handleMasterPick(e.dataTransfer.files?.[0]);
                }}
                className="flex cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-dashed border-slate-300 bg-slate-50 px-6 py-10 text-center transition-colors hover:border-blue-500 hover:bg-blue-50/30"
              >
                <UploadCloud className="h-10 w-10 text-blue-600" />
                <p className="mt-3 text-sm font-semibold text-slate-900">
                  {selectedFile ? selectedFile.name : 'Click to choose or drag & drop Bank Allocation Excel / CSV'}
                </p>
                <p className="mt-1 text-xs text-slate-500">
                  Filters FIRST cd_bucket (N1/N2/N3) • Automatically assigns Regional Heads by Region • Prevents duplicates
                </p>
                <input
                  ref={fileInputRef}
                  type="file"
                  accept=".xlsx,.csv"
                  className="hidden"
                  onChange={(e) => handleMasterPick(e.target.files?.[0])}
                />
              </div>

              {uploading && (
                <div className="mt-4">
                  <div className="mb-1 flex justify-between text-xs text-slate-600">
                    <span>Uploading &amp; processing in Spring Boot...</span>
                    <span>{progress}%</span>
                  </div>
                  <div className="h-2 w-full overflow-hidden rounded-full bg-slate-100">
                    <div className="h-full bg-blue-600 transition-all" style={{ width: `${progress}%` }} />
                  </div>
                </div>
              )}

              <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
                <div className="flex items-center gap-2 text-xs text-slate-600">
                  <ShieldCheck className="h-4 w-4 text-emerald-600" />
                  <span>Preserves both cd_bucket columns, original Excel source data &amp; TC/Caller names.</span>
                </div>
                <button
                  type="button"
                  disabled={!selectedFile || uploading}
                  onClick={() => executeMasterImport(false)}
                  className="inline-flex items-center gap-2 rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white shadow-sm hover:bg-blue-700 disabled:opacity-50"
                >
                  <FileSpreadsheet className="h-4 w-4" /> {uploading ? 'Importing...' : 'Process & Import'}
                </button>
              </div>
            </div>

            <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <h3 className="text-sm font-semibold text-slate-900">Latest Master Import Summary</h3>
              {lastSummary ? (
                <dl className="mt-4 space-y-2.5 text-sm">
                  <div className="flex justify-between gap-2"><dt className="text-slate-500">File</dt><dd className="truncate font-medium text-slate-900">{displayName}</dd></div>
                  <div className="flex justify-between"><dt className="text-slate-500">Total Received</dt><dd className="font-semibold">{formatNumber(lastSummary.totalRecords)}</dd></div>
                  <div className="flex justify-between"><dt className="text-slate-500">N1 / N2 / N3</dt><dd className="font-semibold text-blue-700">{lastSummary.n1Count} / {lastSummary.n2Count} / {lastSummary.n3Count}</dd></div>
                  <div className="flex justify-between"><dt className="text-slate-500">Selected Active</dt><dd className="font-semibold text-emerald-700">{formatNumber(lastSummary.successfulRecords)}</dd></div>
                  <div className="flex justify-between"><dt className="text-slate-500">Auto-Assigned (RH)</dt><dd className="font-semibold text-blue-700">{formatNumber(lastSummary.autoAssignedCount ?? lastSummary.autoAssignedRecords ?? 0)}</dd></div>
                  <div className="flex justify-between"><dt className="text-slate-500">Flagged for Review</dt><dd className="font-semibold text-amber-700">{formatNumber(lastSummary.flaggedCount ?? lastSummary.flaggedRecords ?? 0)}</dd></div>
                  <div className="flex justify-between"><dt className="text-slate-500">Duplicates Skipped</dt><dd className="font-medium text-slate-700">{formatNumber(lastSummary.duplicateSkippedCount ?? lastSummary.duplicateSkippedRecords ?? 0)}</dd></div>
                  <div className="flex justify-between"><dt className="text-slate-500">Excluded Other Buckets</dt><dd className="font-medium text-slate-700">{formatNumber(lastSummary.excludedRecords)}</dd></div>
                </dl>
              ) : (
                <p className="mt-4 text-sm text-slate-500">No master imports recorded yet.</p>
              )}
            </div>
          </div>

          {lastSummary?.regionTcMappings?.length > 0 && (
            <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="mb-3 flex items-center gap-2">
                <UserCheck className="h-4 w-4 text-blue-600" />
                <h3 className="text-sm font-semibold text-slate-900">Region → Regional Head Mappings Applied</h3>
              </div>
              <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2 lg:grid-cols-4">
                {lastSummary.regionTcMappings.map((m, idx) => (
                  <div key={idx} className="rounded-lg border border-slate-200 bg-slate-50 px-3 py-2 text-xs">
                    <p className="font-semibold text-slate-900">{m.regionName}</p>
                    <p className="mt-0.5 text-slate-600">
                      Regional Head: <span className="font-medium text-blue-700">{m.regionalHeadName || m.employeeName}</span>
                    </p>
                  </div>
                ))}
              </div>
            </div>
          )}

          {lastSummary?.assignmentIssues?.length > 0 && (
            <div className="rounded-xl border border-amber-200 bg-amber-50 p-5 shadow-sm">
              <div className="mb-2 flex items-center gap-2 text-amber-900">
                <AlertTriangle className="h-4 w-4 text-amber-600" />
                <h3 className="text-sm font-semibold">
                  Flagged Records Requiring Manual Review ({lastSummary.assignmentIssues.length})
                </h3>
              </div>
              <div className="max-h-56 overflow-auto rounded-lg border border-amber-200 bg-white">
                <table className="min-w-full divide-y divide-amber-100 text-xs">
                  <thead className="bg-amber-50/70 text-left text-slate-600">
                    <tr>
                      <th className="px-3 py-2">Row</th>
                      <th className="px-3 py-2">Customer ID</th>
                      <th className="px-3 py-2">Region</th>
                      <th className="px-3 py-2">Flag</th>
                      <th className="px-3 py-2">Reason</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {lastSummary.assignmentIssues.map((iss, idx) => (
                      <tr key={idx}>
                        <td className="px-3 py-1.5 font-mono">{iss.rowNumber}</td>
                        <td className="px-3 py-1.5 font-medium">{iss.customerId || '—'}</td>
                        <td className="px-3 py-1.5">{iss.regionName || 'Missing'}</td>
                        <td className="px-3 py-1.5">{iss.flag}</td>
                        <td className="px-3 py-1.5 text-amber-800">{iss.reason}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          <div>
            <h3 className="mb-3 text-sm font-semibold text-slate-900">Master Import History</h3>
            <DataTable columns={historyColumns} rows={history} loading={loadingHistory} emptyMessage="No master upload history yet." />
          </div>
        </div>
      )}

      <Modal
        isOpen={Boolean(duplicateInfo)}
        onClose={() => setDuplicateInfo(null)}
        title="Duplicate Monthly File Detected"
      >
        <div className="space-y-4">
          <div className="flex items-start gap-2.5 rounded-lg bg-amber-50 p-3 text-sm text-amber-900">
            <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0 text-amber-600" />
            <p>{duplicateInfo?.message}</p>
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setDuplicateInfo(null)} className="rounded-lg border border-slate-200 px-4 py-2 text-sm">Cancel</button>
            <button type="button" onClick={() => executeMasterImport(true)} className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white">Confirm Re-Import</button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
