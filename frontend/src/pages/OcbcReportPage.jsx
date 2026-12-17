import { useCallback, useEffect, useState } from 'react';
import {
  Calendar,
  ChevronLeft,
  ChevronRight,
  Download,
  FileSpreadsheet,
  GitCompare,
  History,
  Layers,
  TrendingUp,
} from 'lucide-react';
import PageHeader from '../components/PageHeader';
import DataTable from '../components/DataTable';
import StatusBadge from '../components/StatusBadge';
import ReconciliationDiscrepanciesPanel from '../components/ReconciliationDiscrepanciesPanel';
import { useAppData } from '../context/AppDataContext';
import {
  compareOcbcDates,
  downloadDailyTrackerExcel,
  downloadOcbcReportExcel,
  extractApiError,
  fetchDailyTracker,
  fetchOcbcReportById,
  fetchOcbcSummary,
} from '../services/api';
import { formatCurrency, formatDateTime, formatDateValue, formatNumber } from '../utils/formatters';

function formatLongReportDate(isoDate) {
  if (!isoDate) return '—';
  const match = String(isoDate).match(/^(\d{4})-(\d{2})-(\d{2})/);
  if (!match) return formatDateValue(isoDate);
  const dt = new Date(Number(match[1]), Number(match[2]) - 1, Number(match[3]));
  if (Number.isNaN(dt.getTime())) return String(isoDate);
  return new Intl.DateTimeFormat('en-IN', {
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  }).format(dt);
}

function formatMonthLabel(monthKey) {
  if (!monthKey) return '—';
  const match = String(monthKey).match(/^(\d{4})-(\d{2})$/);
  if (!match) return monthKey;
  const dt = new Date(Number(match[1]), Number(match[2]) - 1, 1);
  if (Number.isNaN(dt.getTime())) return monthKey;
  return new Intl.DateTimeFormat('en-IN', { month: 'long', year: 'numeric' }).format(dt);
}

function fmtIntCell(v) {
  return v !== null && v !== undefined && v !== '' ? formatNumber(v) : '—';
}

function fmtAmtCell(v) {
  return v !== null && v !== undefined && v !== '' ? formatCurrency(v, '—') : '—';
}

function fmtPctCell(v) {
  if (v === null || v === undefined || v === '') return '—';
  const num = Number(v);
  if (Number.isNaN(num)) return String(v);
  return `${num.toFixed(2)}%`;
}

function OcbcExcelDailyTable({ report, isLatest, notify }) {
  const [overrideVersion, setOverrideVersion] = useState(null);
  const [loadingVersion, setLoadingVersion] = useState(false);
  const [showCrossCheck, setShowCrossCheck] = useState(false);

  // Reset version override whenever the base current report refreshes
  useEffect(() => {
    setOverrideVersion(null);
  }, [report?.id, report?.versionNumber]);

  const active = overrideVersion || report;
  const rows = active?.rows || [];
  const versions = report?.versions || [];
  const discrepancies = active?.reconciliationDiscrepancies || [];

  const callerRows = rows.filter((r) => r.rowType !== 'TOTAL' && r.rowType !== 'SUBTOTAL');
  const totalRows = rows.filter((r) => r.rowType === 'TOTAL' || r.rowType === 'SUBTOTAL');

  // Compute consecutive rowSpans for Column A ("State" / Team Lead label) so it matches merged Excel cells
  const resolveColALabel = (r) =>
    r.teamLeadName || r.stateOrRegion || active?.state || '—';

  const colASpans = new Array(callerRows.length).fill(1);
  for (let i = 0; i < callerRows.length; i++) {
    const label = resolveColALabel(callerRows[i]);
    if (i > 0 && label === resolveColALabel(callerRows[i - 1])) {
      colASpans[i] = 0; // covered by previous vertical merge
    } else {
      let span = 1;
      for (let j = i + 1; j < callerRows.length; j++) {
        if (resolveColALabel(callerRows[j]) === label) span++;
        else break;
      }
      colASpans[i] = span;
    }
  }

  const hasAnyCalculated = callerRows.some(
    (r) => r.calculatedMtdValue != null || r.calculatedPtpStockValue != null || r.calculatedRorPercent != null
  );

  const handleSelectVersion = async (v) => {
    if (v.isCurrent) {
      setOverrideVersion(null);
      return;
    }
    setLoadingVersion(true);
    try {
      const detail = await fetchOcbcReportById(v.id);
      setOverrideVersion(detail);
    } catch (err) {
      notify(extractApiError(err, 'Failed to load prior version for this date.'), 'error');
    } finally {
      setLoadingVersion(false);
    }
  };

  return (
    <div
      id={`ocbc-date-${report.reportDate}`}
      className="overflow-hidden rounded-xl border border-slate-300 bg-white shadow-sm"
    >
      {/* Top Action & Version Strip (keeps the Excel grid itself pure and exact) */}
      <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-200 bg-slate-50 px-4 py-2.5">
        <div className="flex flex-wrap items-center gap-2">
          <span className="inline-flex items-center gap-1.5 text-sm font-bold text-slate-900">
            <Calendar className="h-4 w-4 text-blue-600" />
            {formatLongReportDate(active.reportDate)}
          </span>
          {isLatest && (
            <span className="rounded-full bg-blue-100 px-2 py-0.5 text-[11px] font-semibold text-blue-800">
              Latest
            </span>
          )}
          <StatusBadge status={active.sourceOrigin || 'SOURCE_REPORT'} />
          {active.originalFileName && (
            <span className="text-xs text-slate-500">File: {active.originalFileName}</span>
          )}
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {versions.length > 1 && (
            <div className="flex flex-wrap items-center gap-1 text-xs">
              <History className="h-3.5 w-3.5 text-blue-600" />
              {versions.map((v) => {
                const isSelected = overrideVersion ? overrideVersion.id === v.id : v.isCurrent;
                return (
                  <button
                    key={v.id}
                    type="button"
                    disabled={loadingVersion}
                    onClick={() => handleSelectVersion(v)}
                    className={`rounded px-2 py-0.5 text-[11px] font-semibold transition-colors ${
                      isSelected
                        ? 'bg-slate-900 text-white'
                        : 'bg-white text-slate-700 ring-1 ring-slate-300 hover:bg-slate-100'
                    }`}
                  >
                    v{v.versionNumber} {v.isCurrent ? '(Current)' : '(Prior)'}
                  </button>
                );
              })}
            </div>
          )}

          {(hasAnyCalculated || discrepancies.length > 0) && (
            <button
              type="button"
              onClick={() => setShowCrossCheck((prev) => !prev)}
              className={`rounded-lg px-2.5 py-1 text-xs font-medium ring-1 transition-colors ${
                discrepancies.length > 0
                  ? 'bg-amber-50 text-amber-800 ring-amber-300 hover:bg-amber-100'
                  : 'bg-white text-slate-700 ring-slate-300 hover:bg-slate-100'
              }`}
            >
              {showCrossCheck ? 'Hide Cross-Check' : `Cross-Check${discrepancies.length > 0 ? ` (${discrepancies.length})` : ''}`}
            </button>
          )}

          <button
            type="button"
            onClick={() => downloadOcbcReportExcel(active.id)}
            className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700"
          >
            <Download className="h-3.5 w-3.5" /> Download Day Excel (.xlsx)
          </button>
        </div>
      </div>

      {overrideVersion && !overrideVersion.isCurrent && (
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-blue-200 bg-blue-50 px-4 py-2 text-xs text-blue-900">
          <span>
            Viewing preserved historical version <b>v{overrideVersion.versionNumber}</b> (uploaded{' '}
            {formatDateTime(overrideVersion.uploadedAt)}
            {overrideVersion.supersededAt ? `, superseded ${formatDateTime(overrideVersion.supersededAt)}` : ''}).
          </span>
          <button
            type="button"
            onClick={() => setOverrideVersion(null)}
            className="font-semibold text-blue-700 hover:underline"
          >
            Return to Current Version
          </button>
        </div>
      )}

      {/* Exact Excel-Style 14-Column Grouped Table */}
      <div className="overflow-x-auto p-3">
        <table className="w-full min-w-[1120px] border-collapse border border-slate-400 text-xs text-slate-900">
          <thead>
            {/* Row 1: OCBC NPA Heading (A1:N1 merged) */}
            <tr>
              <th
                colSpan={14}
                className="border border-slate-400 bg-[#1e3a5f] px-3 py-2 text-center text-sm font-bold tracking-wider text-white"
              >
                {active.bankReportName || 'OCBC NPA'}
              </th>
            </tr>

            {/* Row 2: Report Date & State Metadata Row (A2:B2 | C2 | D2:E2 | F2:N2) */}
            <tr>
              <th
                colSpan={2}
                className="border border-slate-400 bg-slate-200 px-2.5 py-1.5 text-center font-bold text-slate-900"
              >
                Report Date
              </th>
              <td className="whitespace-nowrap border border-slate-400 bg-white px-2.5 py-1.5 text-center font-bold text-slate-900">
                {formatLongReportDate(active.reportDate)}
              </td>
              <th
                colSpan={2}
                className="border border-slate-400 bg-slate-200 px-2.5 py-1.5 text-center font-bold text-slate-900"
              >
                State
              </th>
              <td
                colSpan={9}
                className="border border-slate-400 bg-white px-2.5 py-1.5 text-center font-bold text-slate-800"
              >
                {active.state || 'All States'}
              </td>
            </tr>

            {/* Row 3: Grouped Top Headers */}
            <tr className="bg-[#2c5282] text-white">
              <th rowSpan={2} className="border border-slate-400 px-2.5 py-2 text-center font-bold">
                State
              </th>
              <th rowSpan={2} className="border border-slate-400 px-2.5 py-2 text-center font-bold">
                Caller Name
              </th>
              <th colSpan={3} className="border border-slate-400 px-2 py-1.5 text-center font-bold">
                Allocation
              </th>
              <th colSpan={2} className="border border-slate-400 px-2 py-1.5 text-center font-bold">
                MTD Collections
              </th>
              <th colSpan={2} className="border border-slate-400 px-2 py-1.5 text-center font-bold">
                Today Collection
              </th>
              <th colSpan={2} className="border border-slate-400 px-2 py-1.5 text-center font-bold">
                Tomorrow Plan
              </th>
              <th colSpan={2} className="border border-slate-400 px-2 py-1.5 text-center font-bold">
                Validated PTP Stock
              </th>
              <th rowSpan={2} className="border border-slate-400 px-2.5 py-2 text-center font-bold whitespace-nowrap">
                ROR %
              </th>
            </tr>

            {/* Row 4: Sub-Headers */}
            <tr className="bg-slate-200 text-slate-900">
              <th className="border border-slate-400 px-2 py-1.5 text-center font-semibold">Count</th>
              <th className="border border-slate-400 px-2 py-1.5 text-center font-semibold">Value</th>
              <th className="border border-slate-400 px-2 py-1.5 text-center font-semibold whitespace-nowrap">Month Target</th>
              <th className="border border-slate-400 px-2 py-1.5 text-center font-semibold">Count</th>
              <th className="border border-slate-400 px-2 py-1.5 text-center font-semibold">Value</th>
              <th className="border border-slate-400 px-2 py-1.5 text-center font-semibold">Count</th>
              <th className="border border-slate-400 px-2 py-1.5 text-center font-semibold">Value</th>
              <th className="border border-slate-400 px-2 py-1.5 text-center font-semibold">Collection</th>
              <th className="border border-slate-400 px-2 py-1.5 text-center font-semibold whitespace-nowrap">Fresh PTP Generation</th>
              <th className="border border-slate-400 px-2 py-1.5 text-center font-semibold">Count</th>
              <th className="border border-slate-400 px-2 py-1.5 text-center font-semibold">Value</th>
            </tr>
          </thead>

          <tbody>
            {callerRows.length === 0 && totalRows.length === 0 ? (
              <tr>
                <td colSpan={14} className="border border-slate-400 px-4 py-6 text-center text-slate-500">
                  No rows stored for this date.
                </td>
              </tr>
            ) : (
              <>
                {callerRows.map((r, idx) => {
                  const span = colASpans[idx];
                  const colALabel = resolveColALabel(r);
                  const tomCollection =
                    r.tomorrowPlanValue != null
                      ? fmtAmtCell(r.tomorrowPlanValue)
                      : r.tomorrowPlanCount != null
                      ? fmtIntCell(r.tomorrowPlanCount)
                      : '—';
                  const freshPtp =
                    r.freshPtpValue != null
                      ? fmtAmtCell(r.freshPtpValue)
                      : r.freshPtpCount != null
                      ? fmtIntCell(r.freshPtpCount)
                      : '—';

                  return (
                    <tr key={r.id || `${idx}-${r.callerName}`} className="bg-white hover:bg-blue-50/40">
                      {span > 0 && (
                        <td
                          rowSpan={span}
                          className="border border-slate-400 bg-slate-50 px-2.5 py-2 text-center align-middle font-bold text-slate-800 whitespace-nowrap"
                        >
                          {colALabel}
                        </td>
                      )}
                      <td className="border border-slate-400 px-2.5 py-1.5 font-semibold text-slate-900 whitespace-nowrap">
                        {r.callerName || '—'}
                      </td>
                      <td className="border border-slate-400 px-2.5 py-1.5 text-right tabular-nums">
                        {fmtIntCell(r.allocationCount)}
                      </td>
                      <td className="border border-slate-400 px-2.5 py-1.5 text-right tabular-nums whitespace-nowrap">
                        {fmtAmtCell(r.allocationValue)}
                      </td>
                      <td className="border border-slate-400 px-2.5 py-1.5 text-right tabular-nums whitespace-nowrap">
                        {fmtAmtCell(r.monthTarget)}
                      </td>
                      <td className="border border-slate-400 px-2.5 py-1.5 text-right tabular-nums font-medium text-emerald-800">
                        {fmtIntCell(r.mtdCollectionCount)}
                      </td>
                      <td className="border border-slate-400 px-2.5 py-1.5 text-right tabular-nums font-medium text-emerald-800 whitespace-nowrap">
                        {fmtAmtCell(r.mtdCollectionValue)}
                      </td>
                      <td className="border border-slate-400 px-2.5 py-1.5 text-right tabular-nums">
                        {fmtIntCell(r.todayCollectionCount)}
                      </td>
                      <td className="border border-slate-400 px-2.5 py-1.5 text-right tabular-nums whitespace-nowrap">
                        {fmtAmtCell(r.todayCollectionValue)}
                      </td>
                      <td className="border border-slate-400 px-2.5 py-1.5 text-right tabular-nums whitespace-nowrap">
                        {tomCollection}
                      </td>
                      <td className="border border-slate-400 px-2.5 py-1.5 text-right tabular-nums whitespace-nowrap">
                        {freshPtp}
                      </td>
                      <td className="border border-slate-400 px-2.5 py-1.5 text-right tabular-nums">
                        {fmtIntCell(r.ptpStockCount)}
                      </td>
                      <td className="border border-slate-400 px-2.5 py-1.5 text-right tabular-nums whitespace-nowrap">
                        {fmtAmtCell(r.ptpStockValue)}
                      </td>
                      <td className="border border-slate-400 px-2.5 py-1.5 text-right tabular-nums font-semibold">
                        {fmtPctCell(r.rorPercent)}
                      </td>
                    </tr>
                  );
                })}

                {totalRows.map((tr, idx) => {
                  const tomCollectionTot =
                    tr.tomorrowPlanValue != null
                      ? fmtAmtCell(tr.tomorrowPlanValue)
                      : tr.tomorrowPlanCount != null
                      ? fmtIntCell(tr.tomorrowPlanCount)
                      : '—';
                  const freshPtpTot =
                    tr.freshPtpValue != null
                      ? fmtAmtCell(tr.freshPtpValue)
                      : tr.freshPtpCount != null
                      ? fmtIntCell(tr.freshPtpCount)
                      : '—';

                  return (
                    <tr
                      key={tr.id || `tot-${idx}`}
                      className="bg-amber-100/85 font-bold text-slate-900"
                    >
                      <td
                        colSpan={2}
                        className="border border-slate-400 border-t-2 border-t-slate-500 px-2.5 py-2 text-center font-bold uppercase tracking-wide"
                      >
                        {tr.callerName || 'Total'}
                      </td>
                      <td className="border border-slate-400 border-t-2 border-t-slate-500 px-2.5 py-2 text-right tabular-nums">
                        {fmtIntCell(tr.allocationCount)}
                      </td>
                      <td className="border border-slate-400 border-t-2 border-t-slate-500 px-2.5 py-2 text-right tabular-nums whitespace-nowrap">
                        {fmtAmtCell(tr.allocationValue)}
                      </td>
                      <td className="border border-slate-400 border-t-2 border-t-slate-500 px-2.5 py-2 text-right tabular-nums whitespace-nowrap">
                        {fmtAmtCell(tr.monthTarget)}
                      </td>
                      <td className="border border-slate-400 border-t-2 border-t-slate-500 px-2.5 py-2 text-right tabular-nums text-emerald-900">
                        {fmtIntCell(tr.mtdCollectionCount)}
                      </td>
                      <td className="border border-slate-400 border-t-2 border-t-slate-500 px-2.5 py-2 text-right tabular-nums text-emerald-900 whitespace-nowrap">
                        {fmtAmtCell(tr.mtdCollectionValue)}
                      </td>
                      <td className="border border-slate-400 border-t-2 border-t-slate-500 px-2.5 py-2 text-right tabular-nums">
                        {fmtIntCell(tr.todayCollectionCount)}
                      </td>
                      <td className="border border-slate-400 border-t-2 border-t-slate-500 px-2.5 py-2 text-right tabular-nums whitespace-nowrap">
                        {fmtAmtCell(tr.todayCollectionValue)}
                      </td>
                      <td className="border border-slate-400 border-t-2 border-t-slate-500 px-2.5 py-2 text-right tabular-nums whitespace-nowrap">
                        {tomCollectionTot}
                      </td>
                      <td className="border border-slate-400 border-t-2 border-t-slate-500 px-2.5 py-2 text-right tabular-nums whitespace-nowrap">
                        {freshPtpTot}
                      </td>
                      <td className="border border-slate-400 border-t-2 border-t-slate-500 px-2.5 py-2 text-right tabular-nums">
                        {fmtIntCell(tr.ptpStockCount)}
                      </td>
                      <td className="border border-slate-400 border-t-2 border-t-slate-500 px-2.5 py-2 text-right tabular-nums whitespace-nowrap">
                        {fmtAmtCell(tr.ptpStockValue)}
                      </td>
                      <td className="border border-slate-400 border-t-2 border-t-slate-500 px-2.5 py-2 text-right tabular-nums">
                        {fmtPctCell(tr.rorPercent)}
                      </td>
                    </tr>
                  );
                })}
              </>
            )}
          </tbody>
        </table>
      </div>

      {/* Expandable Calculated Cross-Check & Discrepancy Panel */}
      {showCrossCheck && (
        <div className="border-t border-slate-200 bg-slate-50 px-4 py-3 text-xs space-y-2">
          <ReconciliationDiscrepanciesPanel discrepancies={discrepancies} />

          {hasAnyCalculated && (
            <div className="overflow-x-auto">
              <p className="mb-1 font-semibold text-slate-700">
                Backend Calculated Cross-Check (from Master / Payment / PTP detailed sheets):
              </p>
              <table className="w-full border-collapse border border-slate-300 bg-white text-[11px]">
                <thead>
                  <tr className="bg-slate-100 text-slate-700">
                    <th className="border border-slate-300 px-2 py-1 text-left">Caller</th>
                    <th className="border border-slate-300 px-2 py-1 text-right">Calc MTD #</th>
                    <th className="border border-slate-300 px-2 py-1 text-right">Calc MTD Value</th>
                    <th className="border border-slate-300 px-2 py-1 text-right">Calc PTP Stock #</th>
                    <th className="border border-slate-300 px-2 py-1 text-right">Calc PTP Stock Value</th>
                    <th className="border border-slate-300 px-2 py-1 text-right">Calc ROR %</th>
                  </tr>
                </thead>
                <tbody>
                  {callerRows.map((r, i) => (
                    <tr key={r.id || i}>
                      <td className="border border-slate-300 px-2 py-1 font-medium">{r.callerName}</td>
                      <td className="border border-slate-300 px-2 py-1 text-right">{fmtIntCell(r.calculatedMtdCount)}</td>
                      <td className="border border-slate-300 px-2 py-1 text-right">{fmtAmtCell(r.calculatedMtdValue)}</td>
                      <td className="border border-slate-300 px-2 py-1 text-right">{fmtIntCell(r.calculatedPtpStockCount)}</td>
                      <td className="border border-slate-300 px-2 py-1 text-right">{fmtAmtCell(r.calculatedPtpStockValue)}</td>
                      <td className="border border-slate-300 px-2 py-1 text-right">{fmtPctCell(r.calculatedRorPercent)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}
    </div>
  );
}

export default function OcbcReportPage() {
  const { refreshVersion, notify } = useAppData();

  // Two completely separate reports:
  // A: OCBC NPA Daily Performance (separate independent Excel-formatted table per date)
  // B: Daily Collection Tracker (independent month-wise chronological tracker)
  const [primaryReport, setPrimaryReport] = useState('reportA');

  // Report A state
  const [viewModeA, setViewModeA] = useState('allDates'); // allDates | singleDate | regional | compare
  const [selectedMonthA, setSelectedMonthA] = useState('');
  const [selectedDateA, setSelectedDateA] = useState('');
  const [selectedStateA, setSelectedStateA] = useState('');
  const [summary, setSummary] = useState({
    availableMonths: [],
    availableDates: [],
    latestDate: null,
    selectedDate: null,
    availableStates: [],
    dailyTables: [],
    reports: [],
    versions: [],
    callerRows: [],
    totalRows: [],
    regionalSummary: [],
  });
  const [loadingA, setLoadingA] = useState(true);

  const [compareFrom, setCompareFrom] = useState('');
  const [compareTo, setCompareTo] = useState('');
  const [compareRows, setCompareRows] = useState([]);
  const [comparing, setComparing] = useState(false);

  // Report B state (Independent Daily Collection Tracker keyed by Month + Date)
  const [selectedMonthB, setSelectedMonthB] = useState('');
  const [trackerCaller, setTrackerCaller] = useState('');
  const [trackerView, setTrackerView] = useState('daily'); // daily | callerMonthly
  const [tracker, setTracker] = useState({
    selectedMonth: null,
    availableMonths: [],
    callers: [],
    entries: [],
    callerSummary: [],
    monthlySummary: {},
    versionHistory: [],
  });
  const [loadingB, setLoadingB] = useState(false);

  const loadSummaryA = useCallback(async () => {
    setLoadingA(true);
    try {
      const data = await fetchOcbcSummary({
        reportDate: selectedDateA || undefined,
        month: selectedMonthA || undefined,
        state: selectedStateA || undefined,
      });
      setSummary(
        data || {
          availableMonths: [],
          availableDates: [],
          latestDate: null,
          selectedDate: null,
          availableStates: [],
          dailyTables: [],
          reports: [],
          versions: [],
          callerRows: [],
          totalRows: [],
          regionalSummary: [],
        }
      );
      if (data?.availableDates?.length >= 2 && !compareFrom && !compareTo) {
        const len = data.availableDates.length;
        setCompareFrom(data.availableDates[len - 2]);
        setCompareTo(data.availableDates[len - 1]);
      }
    } catch (err) {
      notify(extractApiError(err, 'Failed to load OCBC NPA Daily Performance.'), 'error');
    } finally {
      setLoadingA(false);
    }
  }, [selectedDateA, selectedMonthA, selectedStateA, compareFrom, compareTo, notify]);

  const loadTrackerB = useCallback(async () => {
    setLoadingB(true);
    try {
      const data = await fetchDailyTracker({
        month: selectedMonthB || undefined,
        callerName: trackerCaller || undefined,
      });
      setTracker(
        data || {
          selectedMonth: null,
          availableMonths: [],
          callers: [],
          entries: [],
          callerSummary: [],
          monthlySummary: {},
          versionHistory: [],
        }
      );
    } catch (err) {
      notify(extractApiError(err, 'Failed to load Daily Collection Tracker.'), 'error');
    } finally {
      setLoadingB(false);
    }
  }, [selectedMonthB, trackerCaller, notify]);

  useEffect(() => {
    loadSummaryA();
    loadTrackerB();
  }, [loadSummaryA, loadTrackerB, refreshVersion]);

  const handleCompare = async () => {
    if (!compareFrom || !compareTo) {
      notify('Select both Date From and Date To.', 'error');
      return;
    }
    setComparing(true);
    try {
      const res = await compareOcbcDates({
        dateFrom: compareFrom,
        dateTo: compareTo,
        state: selectedStateA || undefined,
      });
      setCompareRows(res?.rows || res?.comparisons || []);
    } catch (err) {
      notify(extractApiError(err, 'Failed to compare dates.'), 'error');
    } finally {
      setComparing(false);
    }
  };

  const availableDates = summary.availableDates || [];
  const activeDateA = selectedDateA || summary.selectedDate || summary.latestDate || '';
  const activeDateIdx = availableDates.indexOf(activeDateA);
  const canGoPrev = activeDateIdx > 0;
  const canGoNext = activeDateIdx >= 0 && activeDateIdx < availableDates.length - 1;

  const navigateDate = (offset) => {
    if (availableDates.length === 0) return;
    const baseIdx = activeDateIdx >= 0 ? activeDateIdx : availableDates.length - 1;
    const nextIdx = Math.min(Math.max(baseIdx + offset, 0), availableDates.length - 1);
    setSelectedDateA(availableDates[nextIdx]);
    if (viewModeA === 'allDates') {
      setViewModeA('singleDate');
    }
  };

  const allDailyTables = summary.dailyTables || [];
  const singleDateTables = activeDateA
    ? allDailyTables.filter((t) => t.reportDate === activeDateA)
    : allDailyTables.slice(-1);

  const regionalColsA = [
    { key: 'state', label: 'State / Region', render: (r) => <span className="font-semibold text-slate-900">{r.state}</span> },
    { key: 'callerCount', label: 'Callers', align: 'right' },
    { key: 'allocationCount', label: 'Allocation', align: 'right', render: (r) => formatNumber(r.allocationCount) },
    { key: 'monthTarget', label: 'Month Target', align: 'right', render: (r) => formatCurrency(r.monthTarget) },
    { key: 'mtdCollectionCount', label: 'MTD Count', align: 'right', render: (r) => formatNumber(r.mtdCollectionCount) },
    { key: 'mtdCollectionValue', label: 'MTD Value', align: 'right', render: (r) => <span className="font-semibold text-emerald-700">{formatCurrency(r.mtdCollectionValue)}</span> },
    { key: 'todayCollectionCount', label: 'Today Count', align: 'right', render: (r) => formatNumber(r.todayCollectionCount) },
    { key: 'todayCollectionValue', label: 'Today Value', align: 'right', render: (r) => formatCurrency(r.todayCollectionValue) },
    { key: 'ptpStockValue', label: 'PTP Stock Value', align: 'right', render: (r) => formatCurrency(r.ptpStockValue) },
  ];

  const compareColsA = [
    { key: 'callerName', label: 'Caller', render: (r) => <span className="font-semibold">{r.callerName}</span> },
    { key: 'mtdValueFrom', label: `MTD (${compareFrom})`, align: 'right', render: (r) => (r.mtdValueFrom != null ? formatCurrency(r.mtdValueFrom) : '—') },
    { key: 'mtdValueTo', label: `MTD (${compareTo})`, align: 'right', render: (r) => (r.mtdValueTo != null ? formatCurrency(r.mtdValueTo) : '—') },
    {
      key: 'mtdValueDelta',
      label: 'MTD Variance',
      align: 'right',
      render: (r) => (
        <span className={Number(r.mtdValueDelta || 0) >= 0 ? 'font-semibold text-emerald-700' : 'font-semibold text-rose-600'}>
          {r.mtdValueDelta != null ? formatCurrency(r.mtdValueDelta) : '—'}
        </span>
      ),
    },
    { key: 'todayValueTo', label: `Today (${compareTo})`, align: 'right', render: (r) => (r.todayValueTo != null ? formatCurrency(r.todayValueTo) : '—') },
    { key: 'ptpStockValueTo', label: 'PTP Stock', align: 'right', render: (r) => (r.ptpStockValueTo != null ? formatCurrency(r.ptpStockValueTo) : '—') },
  ];

  const trackerCols = [
    {
      key: 'trackerDate',
      label: 'Date',
      render: (r) => (
        <div>
          <span className={r.rowType === 'TOTAL' ? 'font-bold text-slate-900' : 'font-medium text-slate-800'}>
            {r.trackerDate ? formatDateValue(r.trackerDate) : 'MONTHLY TOTAL'}
          </span>
          {r.versionNumber > 1 && (
            <span className="ml-1.5 rounded bg-blue-100 px-1.5 py-0.5 text-[10px] font-semibold text-blue-800">
              v{r.versionNumber}
            </span>
          )}
        </div>
      ),
    },
    { key: 'targetCount', label: 'Target #', align: 'right', render: (r) => (r.targetCount != null ? formatNumber(r.targetCount) : '—') },
    { key: 'targetValue', label: 'Target Val', align: 'right', render: (r) => (r.targetValue != null ? formatCurrency(r.targetValue) : '—') },
    {
      key: 'cumTargetCount',
      label: 'Cum Target # (Calc)',
      align: 'right',
      render: (r) => (
        <div>
          <span>{r.cumulativeTargetCount != null ? formatNumber(r.cumulativeTargetCount) : '—'}</span>
          {r.calculatedCumulativeTargetCount != null && (
            <p className="text-[11px] text-blue-700">Calc: {formatNumber(r.calculatedCumulativeTargetCount)}</p>
          )}
        </div>
      ),
    },
    {
      key: 'cumTargetVal',
      label: 'Cum Target Val (Calc)',
      align: 'right',
      render: (r) => (
        <div>
          <span>{r.cumulativeTargetValue != null ? formatCurrency(r.cumulativeTargetValue) : '—'}</span>
          {r.calculatedCumulativeTargetValue != null && (
            <p className="text-[11px] text-blue-700">Calc: {formatCurrency(r.calculatedCumulativeTargetValue)}</p>
          )}
        </div>
      ),
    },
    ...(tracker.callers || []).map((caller) => ({
      key: `caller_${caller}`,
      label: `${caller} (# / Val)`,
      align: 'right',
      render: (r) => {
        const cnt = r.sourceCallerCounts?.[caller];
        const val = r.sourceCallerValues?.[caller];
        if (cnt == null && val == null) return '—';
        return `${cnt != null ? cnt : '—'} / ${val != null ? formatCurrency(val) : '—'}`;
      },
    })),
    {
      key: 'sourceTotal',
      label: 'Total (# / Val)',
      align: 'right',
      render: (r) => (
        <span className="font-semibold text-emerald-700">
          {r.totalCollectionCount != null ? formatNumber(r.totalCollectionCount) : '—'} /{' '}
          {r.totalCollectionValue != null ? formatCurrency(r.totalCollectionValue) : '—'}
        </span>
      ),
    },
  ];

  const callerTrackerCols = [
    { key: 'callerName', label: 'Caller Name', render: (r) => <span className="font-semibold text-slate-900">{r.callerName}</span> },
    { key: 'sourceCount', label: 'Monthly Source Count', align: 'right', render: (r) => formatNumber(r.sourceCount) },
    { key: 'sourceValue', label: 'Monthly Source Value', align: 'right', render: (r) => <span className="font-semibold text-emerald-700">{formatCurrency(r.sourceValue)}</span> },
    { key: 'calculatedCount', label: 'Calculated Payment Count', align: 'right', render: (r) => formatNumber(r.calculatedCount) },
    { key: 'calculatedValue', label: 'Calculated Payment Value', align: 'right', render: (r) => <span className="font-semibold text-blue-700">{formatCurrency(r.calculatedValue)}</span> },
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        title="OCBC NPA Reports"
        subtitle="Two completely separate reports auto-generated on Daily Excel approval — independent daily Excel-style tables and chronological monthly Daily Collection Tracker"
        actions={
          <div className="flex flex-wrap gap-2">
            {primaryReport === 'reportA' && singleDateTables[0] && (
              <button
                type="button"
                onClick={() => downloadOcbcReportExcel(singleDateTables[0].id)}
                className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3.5 py-2 text-xs font-medium text-white hover:bg-emerald-700"
              >
                <Download className="h-4 w-4" /> Export Selected Day ({formatDateValue(singleDateTables[0].reportDate)})
              </button>
            )}
            {primaryReport === 'reportB' && (
              <button
                type="button"
                onClick={() =>
                  downloadDailyTrackerExcel({
                    month: selectedMonthB || tracker.selectedMonth || undefined,
                    callerName: trackerCaller || undefined,
                  })
                }
                className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3.5 py-2 text-xs font-medium text-white hover:bg-emerald-700"
              >
                <Download className="h-4 w-4" /> Export Daily Collection Tracker (.xlsx)
              </button>
            )}
          </div>
        }
      />

      {/* Two Completely Independent Report Tabs */}
      <div className="flex flex-wrap items-center gap-2 border-b border-slate-200 pb-3">
        <button
          type="button"
          onClick={() => setPrimaryReport('reportA')}
          className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-semibold transition-colors ${
            primaryReport === 'reportA'
              ? 'bg-blue-600 text-white shadow-sm'
              : 'bg-white text-slate-700 ring-1 ring-slate-200 hover:bg-slate-50'
          }`}
        >
          <TrendingUp className="h-4 w-4" />
          A. OCBC NPA Daily Performance
        </button>
        <button
          type="button"
          onClick={() => setPrimaryReport('reportB')}
          className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-semibold transition-colors ${
            primaryReport === 'reportB'
              ? 'bg-blue-600 text-white shadow-sm'
              : 'bg-white text-slate-700 ring-1 ring-slate-200 hover:bg-slate-50'
          }`}
        >
          <FileSpreadsheet className="h-4 w-4" />
          B. Daily Collection Tracker
        </button>
      </div>

      {/* REPORT A: SEPARATE CHRONOLOGICAL EXCEL-STYLE DAILY TABLES */}
      {primaryReport === 'reportA' && (
        <div className="space-y-5">
          {/* Controls: Month Selector, State Filter, Specific Date Picker, Prev/Next Navigation & View Mode */}
          <div className="space-y-3 rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
            <div className="flex flex-wrap items-end justify-between gap-3">
              <div className="flex flex-wrap items-end gap-3">
                <div>
                  <label className="block text-[11px] font-medium text-slate-500">Month</label>
                  <select
                    value={selectedMonthA}
                    onChange={(e) => {
                      setSelectedMonthA(e.target.value);
                      setSelectedDateA('');
                    }}
                    className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm font-medium text-slate-800"
                  >
                    <option value="">All Months ({availableDates.length} dates)</option>
                    {(summary.availableMonths || []).map((m) => (
                      <option key={m} value={m}>
                        {formatMonthLabel(m)} ({m})
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block text-[11px] font-medium text-slate-500">Select Specific Date</label>
                  <select
                    value={selectedDateA}
                    onChange={(e) => {
                      const val = e.target.value;
                      setSelectedDateA(val);
                      if (val) setViewModeA('singleDate');
                    }}
                    className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm font-medium text-slate-800"
                  >
                    <option value="">All Chronological Dates</option>
                    {availableDates.map((d) => (
                      <option key={d} value={d}>
                        {formatLongReportDate(d)}{d === summary.latestDate ? ' (Latest)' : ''}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block text-[11px] font-medium text-slate-500">State / Region</label>
                  <select
                    value={selectedStateA}
                    onChange={(e) => setSelectedStateA(e.target.value)}
                    className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
                  >
                    <option value="">All States</option>
                    {(summary.availableStates || []).map((s) => (
                      <option key={s} value={s}>{s}</option>
                    ))}
                  </select>
                </div>

                {availableDates.length > 0 && (
                  <div className="flex items-center gap-1.5">
                    <button
                      type="button"
                      disabled={!canGoPrev}
                      onClick={() => navigateDate(-1)}
                      className="inline-flex items-center gap-1 rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-40"
                    >
                      <ChevronLeft className="h-3.5 w-3.5" /> Prev Date
                    </button>
                    <button
                      type="button"
                      disabled={!canGoNext}
                      onClick={() => navigateDate(1)}
                      className="inline-flex items-center gap-1 rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-40"
                    >
                      Next Date <ChevronRight className="h-3.5 w-3.5" />
                    </button>
                  </div>
                )}
              </div>

              <div className="flex flex-wrap gap-1.5">
                {[
                  ['allDates', 'All Daily Tables', Layers],
                  ['singleDate', 'Selected Date', Calendar],
                  ['regional', 'Region Summary', null],
                  ['compare', 'Compare Dates', GitCompare],
                ].map(([key, label, IconComp]) => (
                  <button
                    key={key}
                    type="button"
                    onClick={() => {
                      setViewModeA(key);
                      if (key === 'allDates') setSelectedDateA('');
                    }}
                    className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-medium ${
                      viewModeA === key ? 'bg-slate-900 text-white' : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                    }`}
                  >
                    {IconComp && <IconComp className="h-3.5 w-3.5" />}
                    {label}
                  </button>
                ))}
              </div>
            </div>

            {/* Chronological Date Strip */}
            {availableDates.length > 0 && (
              <div className="flex flex-wrap items-center gap-1.5 border-t border-slate-100 pt-2.5">
                <span className="mr-1 text-xs font-semibold text-slate-600">Chronological Dates:</span>
                <button
                  type="button"
                  onClick={() => {
                    setSelectedDateA('');
                    setViewModeA('allDates');
                  }}
                  className={`rounded-lg px-2.5 py-1 text-xs font-medium ${
                    viewModeA === 'allDates' && !selectedDateA
                      ? 'bg-blue-600 text-white'
                      : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                  }`}
                >
                  All ({allDailyTables.length})
                </button>
                {availableDates.map((d) => {
                  const active = viewModeA === 'singleDate' && activeDateA === d;
                  const isLatest = d === summary.latestDate;
                  return (
                    <button
                      key={d}
                      type="button"
                      onClick={() => {
                        setSelectedDateA(d);
                        setViewModeA('singleDate');
                      }}
                      className={`rounded-lg px-2.5 py-1 text-xs font-medium ${
                        active ? 'bg-blue-600 text-white' : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                      }`}
                    >
                      {formatLongReportDate(d)}{isLatest ? ' (Latest)' : ''}
                    </button>
                  );
                })}
              </div>
            )}
          </div>

          {/* All Daily Tables (One Separate Excel Table per Report Date in Chronological Order) */}
          {viewModeA === 'allDates' && (
            <div className="space-y-6">
              {loadingA ? (
                <div className="rounded-xl border border-slate-200 bg-white p-10 text-center text-sm text-slate-500">
                  Loading chronological OCBC NPA daily tables...
                </div>
              ) : allDailyTables.length === 0 ? (
                <div className="rounded-xl border border-slate-200 bg-white p-10 text-center text-sm text-slate-500">
                  Upload and approve a Daily Regional Excel workbook to generate separate daily OCBC NPA Performance tables.
                </div>
              ) : (
                allDailyTables.map((tbl) => (
                  <OcbcExcelDailyTable
                    key={tbl.id}
                    report={tbl}
                    isLatest={tbl.reportDate === summary.latestDate}
                    notify={notify}
                  />
                ))
              )}
            </div>
          )}

          {/* Single Selected Date View */}
          {viewModeA === 'singleDate' && (
            <div className="space-y-6">
              {loadingA ? (
                <div className="rounded-xl border border-slate-200 bg-white p-10 text-center text-sm text-slate-500">
                  Loading OCBC NPA daily report...
                </div>
              ) : singleDateTables.length === 0 ? (
                <div className="rounded-xl border border-slate-200 bg-white p-10 text-center text-sm text-slate-500">
                  No OCBC NPA Daily Performance table available for this date.
                </div>
              ) : (
                singleDateTables.map((tbl) => (
                  <OcbcExcelDailyTable
                    key={tbl.id}
                    report={tbl}
                    isLatest={tbl.reportDate === summary.latestDate}
                    notify={notify}
                  />
                ))
              )}
            </div>
          )}

          {viewModeA === 'regional' && (
            <DataTable
              columns={regionalColsA}
              rows={summary.regionalSummary || []}
              loading={loadingA}
              emptyMessage="No regional breakdown available for this reporting date."
            />
          )}

          {viewModeA === 'compare' && (
            <div className="space-y-4">
              <div className="flex flex-wrap items-end gap-3 rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
                <div>
                  <label className="block text-xs font-medium text-slate-600">Date From</label>
                  <input
                    type="date"
                    value={compareFrom}
                    onChange={(e) => setCompareFrom(e.target.value)}
                    className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-600">Date To</label>
                  <input
                    type="date"
                    value={compareTo}
                    onChange={(e) => setCompareTo(e.target.value)}
                    className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
                  />
                </div>
                <button
                  type="button"
                  disabled={comparing}
                  onClick={handleCompare}
                  className="inline-flex items-center gap-1.5 rounded-lg bg-blue-600 px-4 py-2 text-xs font-medium text-white hover:bg-blue-700"
                >
                  <GitCompare className="h-4 w-4" />
                  {comparing ? 'Comparing...' : 'Compare Reporting Dates'}
                </button>
              </div>
              <DataTable columns={compareColsA} rows={compareRows} emptyMessage="Select two reporting dates and click Compare." />
            </div>
          )}
        </div>
      )}

      {/* REPORT B: COMPLETELY INDEPENDENT DAILY COLLECTION TRACKER */}
      {primaryReport === 'reportB' && (
        <div className="space-y-5">
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">
            <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
              <p className="text-xs text-slate-500">Monthly Target ({tracker.selectedMonth || '—'})</p>
              <p className="mt-1 text-lg font-bold text-slate-900">
                {formatCurrency(tracker.monthlySummary?.targetValue || 0)}
              </p>
              <p className="text-[11px] text-slate-500">Target Count: {formatNumber(tracker.monthlySummary?.targetCount || 0)}</p>
            </div>
            <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
              <p className="text-xs text-slate-500">Recalculated Cumulative Target</p>
              <p className="mt-1 text-lg font-bold text-blue-700">
                {tracker.monthlySummary?.calculatedCumulativeTargetValue != null
                  ? formatCurrency(tracker.monthlySummary.calculatedCumulativeTargetValue)
                  : '—'}
              </p>
              <p className="text-[11px] text-slate-500">
                Count:{' '}
                {tracker.monthlySummary?.calculatedCumulativeTargetCount != null
                  ? formatNumber(tracker.monthlySummary.calculatedCumulativeTargetCount)
                  : '—'}
              </p>
            </div>
            <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
              <p className="text-xs text-slate-500">Monthly Collection Total</p>
              <p className="mt-1 text-lg font-bold text-emerald-700">
                {formatCurrency(tracker.monthlySummary?.sourceTotalValue || 0)}
              </p>
              <p className="text-[11px] text-slate-500">Count: {formatNumber(tracker.monthlySummary?.sourceTotalCount || 0)}</p>
            </div>
            <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
              <p className="text-xs text-slate-500">Chronological Dates in Month</p>
              <p className="mt-1 text-lg font-bold text-slate-900">
                {formatNumber(tracker.monthlySummary?.daysLogged || 0)}
              </p>
              <p className="text-[11px] text-slate-500">Callers: {(tracker.callers || []).length}</p>
            </div>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
            <div className="flex flex-wrap items-center gap-3">
              <div>
                <label className="block text-[11px] font-medium text-slate-500">Select Month</label>
                <select
                  value={selectedMonthB}
                  onChange={(e) => setSelectedMonthB(e.target.value)}
                  className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm font-medium text-slate-800"
                >
                  <option value="">
                    Latest Month ({tracker.selectedMonth || 'None'})
                  </option>
                  {(tracker.availableMonths || []).map((m) => (
                    <option key={m} value={m}>
                      {formatMonthLabel(m)} ({m})
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-[11px] font-medium text-slate-500">Filter Caller</label>
                <input
                  type="text"
                  placeholder="Caller name..."
                  value={trackerCaller}
                  onChange={(e) => setTrackerCaller(e.target.value)}
                  className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
                />
              </div>
            </div>

            <div className="flex gap-1.5">
              <button
                type="button"
                onClick={() => setTrackerView('daily')}
                className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-medium ${
                  trackerView === 'daily' ? 'bg-slate-900 text-white' : 'bg-slate-100 text-slate-700'
                }`}
              >
                <Calendar className="h-3.5 w-3.5" /> Chronological Month Table
              </button>
              <button
                type="button"
                onClick={() => setTrackerView('callerMonthly')}
                className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-medium ${
                  trackerView === 'callerMonthly' ? 'bg-slate-900 text-white' : 'bg-slate-100 text-slate-700'
                }`}
              >
                Caller Totals
              </button>
            </div>
          </div>

          {tracker.versionHistory?.length > 0 && (
            <div className="rounded-xl border border-blue-200 bg-blue-50 p-3 text-xs text-blue-900">
              <p className="mb-1 flex items-center gap-1.5 font-semibold">
                <History className="h-4 w-4 text-blue-600" />
                Preserved Correction History ({tracker.versionHistory.length} version record(s)) — Cumulative figures recalculated across month
              </p>
              <div className="flex flex-wrap gap-2">
                {tracker.versionHistory.slice(0, 10).map((vh) => (
                  <span key={vh.id} className="rounded bg-white px-2.5 py-1 ring-1 ring-blue-200">
                    {formatDateValue(vh.trackerDate)} • v{vh.versionNumber} ({vh.isCurrent ? 'Current' : 'Superseded'}): Total {vh.totalCollectionCount} / {formatCurrency(vh.totalCollectionValue)}
                  </span>
                ))}
              </div>
            </div>
          )}

          {trackerView === 'daily' ? (
            <DataTable
              columns={trackerCols}
              rows={tracker.entries || []}
              loading={loadingB}
              emptyMessage="No Daily Collection Tracker dates available yet. Approve a Daily Excel workbook containing an MIS sheet."
            />
          ) : (
            <DataTable
              columns={callerTrackerCols}
              rows={tracker.callerSummary || []}
              loading={loadingB}
              emptyMessage="No caller-wise monthly totals available yet."
            />
          )}
        </div>
      )}
    </div>
  );
}
