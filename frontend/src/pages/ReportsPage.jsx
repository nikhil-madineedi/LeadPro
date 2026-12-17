import { useCallback, useEffect, useState } from 'react';
import { Download, FileBarChart2, RotateCcw } from 'lucide-react';
import PageHeader from '../components/PageHeader';
import DataTable from '../components/DataTable';
import { useAppData } from '../context/AppDataContext';
import {
  downloadReportExcel,
  extractApiError,
  fetchRegions,
  fetchReportPreview,
} from '../services/api';

const REPORT_TYPES = [
  { key: 'N1_CUSTOMERS', label: 'All N1 Customers' },
  { key: 'N2_CUSTOMERS', label: 'All N2 Customers' },
  { key: 'N3_CUSTOMERS', label: 'All N3 Customers' },
  { key: 'ALL_CUSTOMERS', label: 'All Customers (N1 / N2 / N3)' },
  { key: 'PAID_UNPAID', label: 'Paid & Unpaid Customers' },
  { key: 'PAYMENT_HISTORY', label: 'Payment History' },
  { key: 'PTP_HISTORY', label: 'PTP History' },
  { key: 'BPTP_HISTORY', label: 'BPTP History' },
  { key: 'DAILY_ACTIVITIES', label: 'Daily Activities & Feedback' },
  { key: 'CALLER_PERFORMANCE', label: 'Caller Performance Report' },
  { key: 'REGION_PERFORMANCE', label: 'Region-wise Performance Report' },
  { key: 'OCBC_DAILY_PERFORMANCE', label: 'OCBC NPA Daily Performance' },
  { key: 'DAILY_COLLECTION_TRACKER', label: 'Daily Collection Tracker (MIS)' },
];

export default function ReportsPage() {
  const { refreshVersion, notify } = useAppData();

  const [filters, setFilters] = useState({
    type: 'N1_CUSTOMERS',
    regionId: '',
    callerName: '',
    cdBucket: '',
    paymentStatus: '',
    ptpStatus: '',
    fromDate: '',
    toDate: '',
    asOfDate: '',
  });

  const [regions, setRegions] = useState([]);
  const [columns, setColumns] = useState([]);
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [exporting, setExporting] = useState(false);

  useEffect(() => {
    fetchRegions()
      .then((regs) => setRegions(regs || []))
      .catch(() => {});
  }, [refreshVersion]);

  const buildQueryParams = useCallback(() => ({
    type: filters.type,
    regionId: filters.regionId ? Number(filters.regionId) : undefined,
    callerName: filters.callerName || undefined,
    cdBucket: filters.cdBucket || undefined,
    paymentStatus: filters.paymentStatus || undefined,
    ptpStatus: filters.ptpStatus || undefined,
    fromDate: filters.fromDate || undefined,
    toDate: filters.toDate || undefined,
    asOfDate: filters.asOfDate || undefined,
  }), [filters]);

  const loadPreview = useCallback(async () => {
    setLoading(true);
    try {
      const res = await fetchReportPreview(buildQueryParams());
      setColumns(res?.columns || []);
      setRows(res?.rows || []);
    } catch (err) {
      notify(extractApiError(err, 'Failed to load report preview.'), 'error');
    } finally {
      setLoading(false);
    }
  }, [buildQueryParams, notify]);

  useEffect(() => {
    loadPreview();
  }, [loadPreview, refreshVersion]);

  const handleDownload = async () => {
    setExporting(true);
    try {
      await downloadReportExcel(buildQueryParams());
      notify('Downloaded Excel (.xlsx) report.');
    } catch (err) {
      notify(extractApiError(err, 'Failed to export report.'), 'error');
    } finally {
      setExporting(false);
    }
  };

  const resetFilters = () =>
    setFilters((f) => ({
      ...f,
      regionId: '',
      callerName: '',
      cdBucket: '',
      paymentStatus: '',
      ptpStatus: '',
      fromDate: '',
      toDate: '',
      asOfDate: '',
    }));

  const tableColumns = columns.map((col) => ({
    key: col.key,
    label: col.label,
    render: (row) => {
      const val = row[col.key];
      if (val === null || val === undefined || val === '') return '—';
      if (typeof val === 'number') {
        return <span className="tabular-nums">{val.toLocaleString('en-IN')}</span>;
      }
      return String(val);
    },
  }));

  return (
    <div className="space-y-5">
      <PageHeader
        title="Download Reports"
        subtitle="Export N1/N2/N3 customers, paid/unpaid lists, payment/PTP/BPTP/activity history, and OCBC reports with historical as-of-date cutoffs"
        actions={
          <button
            type="button"
            disabled={exporting}
            onClick={handleDownload}
            className="inline-flex items-center gap-2 rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white shadow-sm hover:bg-emerald-700 disabled:opacity-50"
          >
            <Download className="h-4 w-4" />
            {exporting ? 'Generating Excel...' : 'Download Excel (.xlsx)'}
          </button>
        }
      />

      <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-5">
          <div className="sm:col-span-2 lg:col-span-2">
            <label className="mb-1 block text-xs font-medium text-slate-600">Report Type (13 Available)</label>
            <select
              value={filters.type}
              onChange={(e) => setFilters((f) => ({ ...f, type: e.target.value }))}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-medium text-slate-800"
            >
              {REPORT_TYPES.map((rt) => (
                <option key={rt.key} value={rt.key}>
                  {rt.label}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-slate-600">As-Of Date (Historical)</label>
            <input
              type="date"
              value={filters.asOfDate}
              onChange={(e) => setFilters((f) => ({ ...f, asOfDate: e.target.value }))}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-slate-600">From Date</label>
            <input
              type="date"
              value={filters.fromDate}
              onChange={(e) => setFilters((f) => ({ ...f, fromDate: e.target.value }))}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-slate-600">To Date</label>
            <input
              type="date"
              value={filters.toDate}
              onChange={(e) => setFilters((f) => ({ ...f, toDate: e.target.value }))}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-slate-600">Region</label>
            <select
              value={filters.regionId}
              onChange={(e) => setFilters((f) => ({ ...f, regionId: e.target.value }))}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              <option value="">All Regions</option>
              {regions.map((r) => (
                <option key={r.id} value={r.id}>
                  {r.name}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-slate-600">Caller Name</label>
            <input
              type="text"
              placeholder="e.g. Devi, Priya..."
              value={filters.callerName}
              onChange={(e) => setFilters((f) => ({ ...f, callerName: e.target.value }))}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-slate-600">CD Bucket</label>
            <select
              value={filters.cdBucket}
              onChange={(e) => setFilters((f) => ({ ...f, cdBucket: e.target.value }))}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              <option value="">All Buckets (N1/N2/N3)</option>
              <option value="N1">N1</option>
              <option value="N2">N2</option>
              <option value="N3">N3</option>
            </select>
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-slate-600">Payment Status</label>
            <select
              value={filters.paymentStatus}
              onChange={(e) => setFilters((f) => ({ ...f, paymentStatus: e.target.value }))}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              <option value="">All (Paid + Unpaid)</option>
              <option value="PAID">Paid Only</option>
              <option value="UNPAID">Unpaid Only</option>
            </select>
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-slate-600">PTP Status</label>
            <div className="flex gap-2">
              <select
                value={filters.ptpStatus}
                onChange={(e) => setFilters((f) => ({ ...f, ptpStatus: e.target.value }))}
                className="w-full rounded-lg border border-slate-300 px-2.5 py-2 text-sm"
              >
                <option value="">All PTP Statuses</option>
                <option value="ACTIVE">Active</option>
                <option value="FULFILLED">Fulfilled</option>
                <option value="PARTIAL_PAYMENT">Partial Payment</option>
                <option value="BROKEN">Broken</option>
                <option value="REVISED">Revised</option>
              </select>
              <button
                type="button"
                onClick={resetFilters}
                title="Reset Filters"
                className="inline-flex items-center justify-center rounded-lg border border-slate-300 px-2.5 py-2 text-slate-600 hover:bg-slate-50"
              >
                <RotateCcw className="h-4 w-4" />
              </button>
            </div>
          </div>
        </div>
      </div>

      <div className="flex items-center gap-2 text-xs text-slate-500">
        <FileBarChart2 className="h-4 w-4 text-blue-600" />
        <span>
          Previewing <strong>{rows.length}</strong> record(s) for{' '}
          <strong>{REPORT_TYPES.find((r) => r.key === filters.type)?.label}</strong>
          {filters.asOfDate ? ` · As of ${filters.asOfDate}` : ''}
        </span>
      </div>

      <DataTable
        columns={tableColumns}
        rows={rows.slice(0, 150)}
        loading={loading}
        emptyMessage="No matching records for the selected report type and filters."
      />
    </div>
  );
}
