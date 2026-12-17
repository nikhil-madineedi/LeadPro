import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Users,
  MapPin,
  UserCheck,
  IndianRupee,
  Handshake,
  AlertTriangle,
  CalendarClock,
  TrendingUp,
  ArrowRight,
  Loader2,
  RotateCcw,
} from 'lucide-react';
import SummaryCard from '../components/SummaryCard';
import StatusBadge from '../components/StatusBadge';
import PageHeader from '../components/PageHeader';
import { useAppData } from '../context/AppDataContext';
import { extractApiError, fetchDashboardStats, fetchRegions } from '../services/api';
import { formatCurrency, formatDateValue, formatNumber } from '../utils/formatters';

export default function DashboardPage() {
  const { currentUser, refreshVersion } = useAppData();
  const [filterDate, setFilterDate] = useState(new Date().toISOString().slice(0, 10));
  const [regionId, setRegionId] = useState('');
  const [regions, setRegions] = useState([]);
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    fetchRegions().then((r) => setRegions(r || [])).catch(() => {});
  }, [refreshVersion]);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');
    fetchDashboardStats({
      date: filterDate || undefined,
      regionId: regionId ? Number(regionId) : undefined,
    })
      .then((data) => {
        if (active) setStats(data);
      })
      .catch((err) => {
        if (active) setError(extractApiError(err, 'Failed to load dashboard statistics.'));
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [filterDate, regionId, refreshVersion]);

  const resetFilters = () => {
    setFilterDate(new Date().toISOString().slice(0, 10));
    setRegionId('');
  };

  if (loading && !stats) {
    return (
      <div className="flex items-center justify-center py-20 text-slate-500">
        <Loader2 className="mr-2 h-5 w-5 animate-spin text-blue-600" />
        <span>Loading consolidated Head dashboard from database...</span>
      </div>
    );
  }

  if (error && !stats) {
    return (
      <div className="rounded-xl border border-rose-200 bg-rose-50 p-6 text-sm text-rose-800">
        {error}
      </div>
    );
  }

  const regionPerf = stats?.regionPerformance || [];
  const rhAllocation = stats?.regionalHeadAllocation || [];
  const callerPerf = stats?.employeePerformance || [];
  const latestImport = stats?.latestImportStatus || {};
  const ocbcSummary = stats?.ocbcReportSummary || {};
  const ocbcRows = stats?.ocbcPerformanceRows || [];
  const upcomingFollowUps = stats?.upcomingFollowUps || [];

  return (
    <div className="space-y-6">
      <PageHeader
        title={`Head Operations Dashboard — ${currentUser?.fullName || 'M Ramakrishna'}`}
        subtitle="Consolidated organization-wide recovery, collections, Regional Head allocation, and OCBC NPA performance"
        actions={
          <div className="flex flex-wrap items-center gap-2">
            <Link
              to="/upload"
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Upload Daily Excel <ArrowRight className="h-4 w-4" />
            </Link>
            <Link
              to="/followups"
              className="inline-flex items-center gap-1.5 rounded-lg bg-blue-600 px-3.5 py-2 text-sm font-medium text-white hover:bg-blue-700"
            >
              Follow-ups Due ({stats?.followUpsDueToday || 0})
            </Link>
          </div>
        }
      />

      {/* Global Date & Region Filters */}
      <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-200 bg-white px-4 py-3 shadow-sm">
        <div className="flex flex-wrap items-center gap-4">
          <div className="flex items-center gap-2 text-xs">
            <label htmlFor="dash-date" className="font-semibold text-slate-700">Report / Activity Date:</label>
            <input
              id="dash-date"
              type="date"
              value={filterDate}
              onChange={(e) => setFilterDate(e.target.value)}
              className="rounded-lg border border-slate-200 px-2.5 py-1.5 text-sm"
            />
          </div>
          <div className="flex items-center gap-2 text-xs">
            <label htmlFor="dash-region" className="font-semibold text-slate-700">Region Scope:</label>
            <select
              id="dash-region"
              value={regionId}
              onChange={(e) => setRegionId(e.target.value)}
              className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-sm"
            >
              <option value="">All Regions ({regions.length})</option>
              {regions.map((r) => (
                <option key={r.id} value={r.id}>{r.name}</option>
              ))}
            </select>
          </div>
        </div>
        <button
          type="button"
          onClick={resetFilters}
          className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-600 hover:text-slate-900"
        >
          <RotateCcw className="h-3.5 w-3.5" /> Reset Filters
        </button>
      </div>

      {/* Primary KPI Row 1: Portfolio & Collections */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <SummaryCard
          title="Total Customers"
          value={formatNumber(stats?.totalCustomers || 0)}
          subtitle={`N1: ${formatNumber(stats?.n1Customers || 0)} • N2: ${formatNumber(stats?.n2Customers || 0)} • N3: ${formatNumber(stats?.n3Customers || 0)}`}
          icon={Users}
          accent="blue"
        />
        <SummaryCard
          title="Assigned vs Unassigned"
          value={`${formatNumber(stats?.assignedCustomers || 0)} / ${formatNumber(stats?.unassignedCustomers || 0)}`}
          subtitle={`Assigned to RH • Flagged review: ${formatNumber(stats?.flaggedCustomers || 0)}`}
          icon={UserCheck}
          accent="indigo"
        />
        <SummaryCard
          title="Total & MTD Collections"
          value={formatCurrency(stats?.totalCollections || 0)}
          subtitle={`MTD: ${formatCurrency(stats?.mtdCollections || 0)} • Today: ${formatCurrency(stats?.todayCollections || 0)}`}
          icon={IndianRupee}
          accent="emerald"
        />
        <SummaryCard
          title="Outstanding Principal"
          value={formatCurrency(stats?.totalOutstandingPrincipal || 0)}
          subtitle={`TAD: ${formatCurrency(stats?.totalMonthTad || 0)}`}
          icon={MapPin}
          accent="sky"
        />
      </div>

      {/* Primary KPI Row 2: PTP Stock, Fresh PTP, BPTP & Follow-ups */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <SummaryCard
          title="PTP Stock (Active / Partial)"
          value={`${formatNumber(stats?.ptpStockCount || 0)} PTPs`}
          subtitle={`Pending Stock Value: ${formatCurrency(stats?.ptpStockValue || 0)}`}
          icon={Handshake}
          accent="emerald"
        />
        <SummaryCard
          title="Fresh PTP Generation"
          value={`${formatNumber(stats?.freshPtpsToday || 0)} New`}
          subtitle={`Value on ${filterDate}: ${formatCurrency(stats?.freshPtpAmountToday || 0)}`}
          icon={TrendingUp}
          accent="blue"
        />
        <SummaryCard
          title="Broken PTPs & BPTPs"
          value={`${formatNumber(stats?.brokenPtps || 0)} Broken`}
          subtitle={`BPTP Logs: ${formatNumber(stats?.bptpCount || 0)} • Fulfilled: ${formatNumber(stats?.fulfilledPtps || 0)}`}
          icon={AlertTriangle}
          accent="rose"
        />
        <SummaryCard
          title="Upcoming Follow-ups"
          value={`${formatNumber(stats?.followUpsDueToday || 0)} Due Today`}
          subtitle={`Overdue: ${formatNumber(stats?.followUpsOverdue || 0)} • Contacted Today: ${formatNumber(stats?.contactedToday || 0)}`}
          icon={CalendarClock}
          accent="amber"
        />
      </div>

      {/* Region-wise & Regional Head-wise Allocation and Performance */}
      <div className="grid grid-cols-1 gap-6 xl:grid-cols-2">
        <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="mb-4 flex items-center justify-between">
            <div>
              <h3 className="text-base font-semibold text-slate-900">Region-wise Allocation &amp; Recovery Performance</h3>
              <p className="text-xs text-slate-500">Customer counts, Regional Head ownership, PTP outcomes &amp; collections</p>
            </div>
            <Link to="/regions" className="text-xs font-medium text-blue-600 hover:underline">Manage Regions</Link>
          </div>
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-sm">
              <thead className="bg-slate-50">
                <tr>
                  <th className="px-3 py-2 text-left text-xs font-semibold uppercase text-slate-600">Region</th>
                  <th className="px-3 py-2 text-left text-xs font-semibold uppercase text-slate-600">Regional Head</th>
                  <th className="px-3 py-2 text-right text-xs font-semibold uppercase text-slate-600">Cust.</th>
                  <th className="px-3 py-2 text-right text-xs font-semibold uppercase text-slate-600">Unassg.</th>
                  <th className="px-3 py-2 text-right text-xs font-semibold uppercase text-slate-600">Fulfilled</th>
                  <th className="px-3 py-2 text-right text-xs font-semibold uppercase text-slate-600">Broken</th>
                  <th className="px-3 py-2 text-right text-xs font-semibold uppercase text-slate-600">Collected</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {regionPerf.map((row) => (
                  <tr key={row.id} className="hover:bg-slate-50">
                    <td className="px-3 py-2 font-medium text-slate-900">
                      <div className="flex items-center gap-1.5">
                        <span>{row.name}</span>
                        <StatusBadge status={row.status} />
                      </div>
                    </td>
                    <td className="px-3 py-2 text-slate-600">{row.regionalHeadName}</td>
                    <td className="px-3 py-2 text-right tabular-nums">{formatNumber(row.customers)}</td>
                    <td className="px-3 py-2 text-right tabular-nums text-amber-700">{formatNumber(row.unassigned)}</td>
                    <td className="px-3 py-2 text-right tabular-nums text-emerald-700">{row.fulfilled}</td>
                    <td className="px-3 py-2 text-right tabular-nums text-rose-600">{row.broken}</td>
                    <td className="px-3 py-2 text-right font-medium tabular-nums">{formatCurrency(row.collected)}</td>
                  </tr>
                ))}
                {regionPerf.length === 0 && (
                  <tr>
                    <td colSpan={7} className="px-3 py-6 text-center text-slate-500">No regions match current filters.</td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="mb-4 flex items-center justify-between">
            <div>
              <h3 className="text-base font-semibold text-slate-900">Regional Head-wise Allocation</h3>
              <p className="text-xs text-slate-500">Non-login Regional Head records and assigned portfolio metrics</p>
            </div>
            <Link to="/regions" className="text-xs font-medium text-blue-600 hover:underline">Manage Regional Heads</Link>
          </div>
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-sm">
              <thead className="bg-slate-50">
                <tr>
                  <th className="px-3 py-2 text-left text-xs font-semibold uppercase text-slate-600">Regional Head</th>
                  <th className="px-3 py-2 text-left text-xs font-semibold uppercase text-slate-600">Regions</th>
                  <th className="px-3 py-2 text-right text-xs font-semibold uppercase text-slate-600">Customers</th>
                  <th className="px-3 py-2 text-right text-xs font-semibold uppercase text-slate-600">PTP Stock</th>
                  <th className="px-3 py-2 text-right text-xs font-semibold uppercase text-slate-600">BPTPs</th>
                  <th className="px-3 py-2 text-right text-xs font-semibold uppercase text-slate-600">Collected</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {rhAllocation.map((rh) => (
                  <tr key={rh.id} className="hover:bg-slate-50">
                    <td className="px-3 py-2 font-medium text-slate-900">{rh.fullName}</td>
                    <td className="px-3 py-2 text-xs text-slate-600">{rh.regions}</td>
                    <td className="px-3 py-2 text-right tabular-nums">{formatNumber(rh.customers)}</td>
                    <td className="px-3 py-2 text-right tabular-nums text-blue-700">{rh.ptpStock}</td>
                    <td className="px-3 py-2 text-right tabular-nums text-rose-600">{rh.bptps}</td>
                    <td className="px-3 py-2 text-right font-medium tabular-nums">{formatCurrency(rh.collected)}</td>
                  </tr>
                ))}
                {rhAllocation.length === 0 && (
                  <tr>
                    <td colSpan={6} className="px-3 py-6 text-center text-slate-500">No Regional Heads assigned in scope.</td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      {/* Caller-wise Performance & Latest Import Status */}
      <div className="grid grid-cols-1 gap-6 xl:grid-cols-3">
        <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm xl:col-span-2">
          <div className="mb-4 flex items-center justify-between">
            <div>
              <h3 className="text-base font-semibold text-slate-900">Caller-wise Performance</h3>
              <p className="text-xs text-slate-500">Customer allocations, payments collected, PTPs, and activity volume by caller</p>
            </div>
            <Link to="/payments" className="text-xs font-medium text-blue-600 hover:underline">View Payments Ledger →</Link>
          </div>
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-sm">
              <thead className="bg-slate-50">
                <tr>
                  <th className="px-3 py-2 text-left text-xs font-semibold uppercase text-slate-600">Caller</th>
                  <th className="px-3 py-2 text-right text-xs font-semibold uppercase text-slate-600">Allocated</th>
                  <th className="px-3 py-2 text-right text-xs font-semibold uppercase text-slate-600">Payments #</th>
                  <th className="px-3 py-2 text-right text-xs font-semibold uppercase text-slate-600">Collected</th>
                  <th className="px-3 py-2 text-right text-xs font-semibold uppercase text-slate-600">PTPs</th>
                  <th className="px-3 py-2 text-right text-xs font-semibold uppercase text-slate-600">Activities</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {callerPerf.map((c, idx) => (
                  <tr key={idx} className="hover:bg-slate-50">
                    <td className="px-3 py-2 font-medium text-slate-900">{c.name}</td>
                    <td className="px-3 py-2 text-right tabular-nums">{formatNumber(c.allocated ?? 0)}</td>
                    <td className="px-3 py-2 text-right tabular-nums">{formatNumber(c.paymentsCount ?? 0)}</td>
                    <td className="px-3 py-2 text-right font-semibold tabular-nums text-emerald-700">
                      {formatCurrency(c.collectedValue ?? 0)}
                    </td>
                    <td className="px-3 py-2 text-right tabular-nums text-blue-700">{formatNumber(c.ptpCount ?? 0)}</td>
                    <td className="px-3 py-2 text-right tabular-nums">{formatNumber(c.activities ?? 0)}</td>
                  </tr>
                ))}
                {callerPerf.length === 0 && (
                  <tr>
                    <td colSpan={6} className="px-3 py-6 text-center text-slate-500">
                      No caller activity or payments recorded yet.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="mb-4 flex items-center justify-between">
            <h3 className="text-base font-semibold text-slate-900">Latest Import Status</h3>
            <Link to="/import-history" className="text-xs font-medium text-blue-600 hover:underline">Import History</Link>
          </div>
          <div className="space-y-3 text-xs">
            <div className="rounded-lg border border-slate-200 bg-slate-50 p-3">
              <div className="flex items-center justify-between gap-2">
                <span className="font-semibold text-slate-800">Daily Regional Excel</span>
                {latestImport.hasDailyImport && <StatusBadge status={latestImport.dailyStatus} />}
              </div>
              {latestImport.hasDailyImport ? (
                <div className="mt-1.5 space-y-1 text-slate-600">
                  <p className="truncate font-medium text-slate-900">{latestImport.dailyFileName}</p>
                  <p>
                    Pay: <b>{latestImport.paymentUpdates || 0}</b> · PTP: <b>{latestImport.newPtps || 0}</b> · BPTP:{' '}
                    <b>{latestImport.newBptps || 0}</b> · Feedback: <b>{latestImport.newActivities || 0}</b>
                  </p>
                  {latestImport.hasDiscrepancies && (
                    <p className="font-medium text-amber-700">Reconciliation discrepancies flagged</p>
                  )}
                </div>
              ) : (
                <p className="mt-1 text-slate-500">No Daily Regional Excel uploaded yet.</p>
              )}
            </div>

            <div className="rounded-lg border border-slate-200 bg-slate-50 p-3">
              <div className="flex items-center justify-between gap-2">
                <span className="font-semibold text-slate-800">Main Bank NPA Import</span>
                {latestImport.hasMasterImport && <StatusBadge status={latestImport.masterStatus} />}
              </div>
              {latestImport.hasMasterImport ? (
                <div className="mt-1.5 space-y-1 text-slate-600">
                  <p className="truncate font-medium text-slate-900">{latestImport.masterFileName}</p>
                  <p>N1/N2/N3 Imported: <b>{formatNumber(latestImport.masterSelectedRecords || 0)}</b></p>
                </div>
              ) : (
                <p className="mt-1 text-slate-500">No Main Bank NPA workbook uploaded yet.</p>
              )}
            </div>
          </div>
        </div>
      </div>

      {/* OCBC NPA Daily Performance & Upcoming Follow-ups */}
      <div className="grid grid-cols-1 gap-6 xl:grid-cols-3">
        <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm xl:col-span-2">
          <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
            <div>
              <h3 className="text-base font-semibold text-slate-900">
                OCBC NPA Daily Performance
                {ocbcSummary.available ? ` (${formatDateValue(ocbcSummary.reportDate)})` : ''}
              </h3>
              <p className="text-xs text-slate-500">
                {ocbcSummary.available
                  ? `${ocbcSummary.bankReportName || 'OCBC NPA'} • Figures preserved verbatim from uploaded sheet`
                  : 'Upload an OCBC NPA report to view caller and regional daily performance'}
              </p>
            </div>
            <Link to="/ocbc-report" className="text-xs font-medium text-blue-600 hover:underline">
              Open Full OCBC Report →
            </Link>
          </div>
          {ocbcRows.length > 0 ? (
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-slate-200 text-xs">
                <thead className="bg-slate-50 text-slate-600">
                  <tr>
                    <th className="px-2.5 py-2 text-left font-semibold uppercase">Caller</th>
                    <th className="px-2.5 py-2 text-left font-semibold uppercase">State</th>
                    <th className="px-2.5 py-2 text-right font-semibold uppercase">Alloc</th>
                    <th className="px-2.5 py-2 text-right font-semibold uppercase">Target</th>
                    <th className="px-2.5 py-2 text-right font-semibold uppercase">MTD Val</th>
                    <th className="px-2.5 py-2 text-right font-semibold uppercase">Today Val</th>
                    <th className="px-2.5 py-2 text-right font-semibold uppercase">PTP Stock</th>
                    <th className="px-2.5 py-2 text-right font-semibold uppercase">ROR %</th>
                    <th className="px-2.5 py-2 text-right font-semibold uppercase">Fresh PTP</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {ocbcRows.map((r, idx) => (
                    <tr key={idx} className={r.rowType === 'TOTAL' ? 'bg-slate-100 font-bold text-slate-900' : 'hover:bg-slate-50'}>
                      <td className="px-2.5 py-2">{r.callerName || '—'}</td>
                      <td className="px-2.5 py-2">{r.state || '—'}</td>
                      <td className="px-2.5 py-2 text-right tabular-nums">{r.allocationCount ?? '—'}</td>
                      <td className="px-2.5 py-2 text-right tabular-nums">{r.monthTarget != null ? formatCurrency(r.monthTarget) : '—'}</td>
                      <td className="px-2.5 py-2 text-right tabular-nums text-emerald-700">{r.mtdCollectionValue != null ? formatCurrency(r.mtdCollectionValue) : '—'}</td>
                      <td className="px-2.5 py-2 text-right tabular-nums">{r.todayCollectionValue != null ? formatCurrency(r.todayCollectionValue) : '—'}</td>
                      <td className="px-2.5 py-2 text-right tabular-nums">{r.ptpStockValue != null ? formatCurrency(r.ptpStockValue) : '—'}</td>
                      <td className="px-2.5 py-2 text-right tabular-nums">{r.rorPercent != null ? `${r.rorPercent}%` : '—'}</td>
                      <td className="px-2.5 py-2 text-right tabular-nums">{r.freshPtpValue != null ? formatCurrency(r.freshPtpValue) : '—'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : (
            <p className="py-6 text-center text-sm text-slate-500">No OCBC NPA report uploaded yet for this filter.</p>
          )}
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="mb-4 flex items-center justify-between">
            <h3 className="text-base font-semibold text-slate-900">Upcoming Follow-ups</h3>
            <Link to="/followups" className="text-xs font-medium text-blue-600 hover:underline">View All</Link>
          </div>
          <div className="space-y-2.5">
            {upcomingFollowUps.map((f) => (
              <Link
                key={f.customerDbId}
                to={`/customers/${f.customerDbId}`}
                className="block rounded-lg border border-slate-100 bg-slate-50 p-3 text-xs transition-colors hover:border-blue-200 hover:bg-blue-50/40"
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="font-semibold text-slate-900">{f.customerName}</span>
                  <span className="font-medium text-blue-700">{formatDateValue(f.nextFollowUpDate)}</span>
                </div>
                <p className="mt-1 text-slate-500">{f.regionName || '—'} • {f.latestRecoveryStatus}</p>
              </Link>
            ))}
            {upcomingFollowUps.length === 0 && (
              <p className="py-6 text-center text-sm text-slate-500">No upcoming follow-ups scheduled.</p>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
