import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { IndianRupee, Search, Download, RotateCcw, Calendar, Users } from 'lucide-react';
import PageHeader from '../components/PageHeader';
import SummaryCard from '../components/SummaryCard';
import DataTable from '../components/DataTable';
import StatusBadge from '../components/StatusBadge';
import { useAppData } from '../context/AppDataContext';
import {
  downloadReportExcel,
  extractApiError,
  fetchPayments,
  fetchRegions,
} from '../services/api';
import { formatCurrency, formatDateValue, formatNumber } from '../utils/formatters';

export default function PaymentsPage() {
  const { refreshVersion, notify } = useAppData();

  const [data, setData] = useState({ totalCount: 0, totalCollected: 0, payments: [] });
  const [regions, setRegions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [downloading, setDownloading] = useState(false);

  const [filters, setFilters] = useState({
    search: '',
    regionId: '',
    callerName: '',
    cdBucket: '',
    paymentType: '',
    fromDate: '',
    toDate: '',
  });

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [payRes, regRes] = await Promise.all([
        fetchPayments(filters),
        fetchRegions(),
      ]);
      setData(payRes || { totalCount: 0, totalCollected: 0, payments: [] });
      setRegions(regRes || []);
    } catch (err) {
      notify(extractApiError(err, 'Failed to load payment records.'), 'error');
    } finally {
      setLoading(false);
    }
  }, [filters, notify]);

  useEffect(() => {
    loadData();
  }, [loadData, refreshVersion]);

  const handleExport = async () => {
    setDownloading(true);
    try {
      await downloadReportExcel({
        type: 'PAYMENT_HISTORY',
        regionId: filters.regionId || undefined,
        callerName: filters.callerName || undefined,
        cdBucket: filters.cdBucket || undefined,
        fromDate: filters.fromDate || undefined,
        toDate: filters.toDate || undefined,
      });
      notify('Payment history Excel exported.');
    } catch (err) {
      notify(extractApiError(err, 'Failed to export payment history.'), 'error');
    } finally {
      setDownloading(false);
    }
  };

  const resetFilters = () =>
    setFilters({ search: '', regionId: '', callerName: '', cdBucket: '', paymentType: '', fromDate: '', toDate: '' });

  const columns = [
    {
      key: 'paymentDate',
      label: 'Paid Date',
      render: (row) => (
        <span className="font-medium text-slate-800">{formatDateValue(row.paymentDate)}</span>
      ),
    },
    {
      key: 'customerName',
      label: 'Customer',
      render: (row) => (
        <Link
          to={`/customers/${row.customerDbId}`}
          className="font-semibold text-blue-600 hover:underline"
        >
          {row.customerName || 'Unknown'}
        </Link>
      ),
    },
    {
      key: 'customerId',
      label: 'Customer ID',
      render: (row) => <span className="font-mono text-xs font-semibold text-blue-700">{row.customerId || '—'}</span>,
    },
    {
      key: 'realid',
      label: 'Real ID',
      render: (row) => <span className="font-mono text-xs text-slate-700">{row.realid || '—'}</span>,
    },
    {
      key: 'cdBucket',
      label: 'Bucket',
      render: (row) => (row.cdBucket ? <StatusBadge value={row.cdBucket} /> : '—'),
    },
    {
      key: 'regionName',
      label: 'Region',
      render: (row) => row.regionName || '—',
    },
    {
      key: 'amountPaid',
      label: 'Paid Amount',
      render: (row) => (
        <span className="font-semibold text-emerald-700">{formatCurrency(row.amountPaid)}</span>
      ),
    },
    {
      key: 'paymentType',
      label: 'Payment Type / Mode',
      render: (row) => (
        <div>
          <p className="text-sm font-medium text-slate-800">{row.paymentType || row.paymentMode || '—'}</p>
          {row.referenceNumber && <p className="text-xs text-slate-500">Ref: {row.referenceNumber}</p>}
        </div>
      ),
    },
    {
      key: 'callerName',
      label: 'Caller',
      render: (row) => row.callerName || row.verifiedByName || '—',
    },
    {
      key: 'enrAmount',
      label: 'ENR',
      render: (row) => (row.enrAmount ? formatCurrency(row.enrAmount) : '—'),
    },
  ];

  const avgPayment = data.totalCount > 0 ? Number(data.totalCollected || 0) / data.totalCount : 0;

  return (
    <div className="space-y-6">
      <PageHeader
        title="Payment & Collection Ledger"
        subtitle="Append-only payment transactions imported from Daily Excel Payment sheets and PTP settlements"
        actions={
          <button
            type="button"
            onClick={handleExport}
            disabled={downloading}
            className="inline-flex items-center gap-2 rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700 disabled:opacity-60"
          >
            <Download className="h-4 w-4" />
            {downloading ? 'Exporting...' : 'Export Payment Excel'}
          </button>
        }
      />

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <SummaryCard
          title="Total Payment Transactions"
          value={formatNumber(data.totalCount || 0)}
          subtitle="Filtered matching records"
          icon={Calendar}
          accent="blue"
        />
        <SummaryCard
          title="Total Collected Value"
          value={formatCurrency(data.totalCollected || 0)}
          subtitle="Sum of matched payments"
          icon={IndianRupee}
          accent="emerald"
        />
        <SummaryCard
          title="Average Collection"
          value={formatCurrency(avgPayment)}
          subtitle="Across displayed transactions"
          icon={Users}
          accent="indigo"
        />
      </div>

      <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
            <input
              type="text"
              placeholder="Search name, ID, RealID, ref..."
              value={filters.search}
              onChange={(e) => setFilters((f) => ({ ...f, search: e.target.value }))}
              className="w-full rounded-lg border border-slate-300 py-2 pl-9 pr-3 text-sm"
            />
          </div>
          <select
            value={filters.regionId}
            onChange={(e) => setFilters((f) => ({ ...f, regionId: e.target.value }))}
            className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
          >
            <option value="">All Regions</option>
            {regions.map((r) => (
              <option key={r.id} value={r.id}>{r.name}</option>
            ))}
          </select>
          <input
            type="text"
            placeholder="Filter by Caller Name..."
            value={filters.callerName}
            onChange={(e) => setFilters((f) => ({ ...f, callerName: e.target.value }))}
            className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
          />
          <select
            value={filters.cdBucket}
            onChange={(e) => setFilters((f) => ({ ...f, cdBucket: e.target.value }))}
            className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
          >
            <option value="">All Buckets</option>
            <option value="N1">N1</option>
            <option value="N2">N2</option>
            <option value="N3">N3</option>
          </select>
          <input
            type="text"
            placeholder="Payment Type (Full/Norm/Settlement)"
            value={filters.paymentType}
            onChange={(e) => setFilters((f) => ({ ...f, paymentType: e.target.value }))}
            className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
          />
          <input
            type="date"
            value={filters.fromDate}
            onChange={(e) => setFilters((f) => ({ ...f, fromDate: e.target.value }))}
            className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
            aria-label="From Date"
          />
          <input
            type="date"
            value={filters.toDate}
            onChange={(e) => setFilters((f) => ({ ...f, toDate: e.target.value }))}
            className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
            aria-label="To Date"
          />
          <button
            type="button"
            onClick={resetFilters}
            className="inline-flex items-center justify-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            <RotateCcw className="h-4 w-4" />
            Reset Filters
          </button>
        </div>
      </div>

      <DataTable
        columns={columns}
        rows={data.payments || []}
        loading={loading}
        emptyMessage="No payments recorded yet. Upload a Daily Excel workbook or record a PTP settlement."
      />
    </div>
  );
}
