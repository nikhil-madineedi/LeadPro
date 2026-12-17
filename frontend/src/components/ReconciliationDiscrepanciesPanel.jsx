import { AlertTriangle } from 'lucide-react';
import { formatCurrency, formatDateValue } from '../utils/formatters';

export default function ReconciliationDiscrepanciesPanel({
  discrepancies = [],
  title = 'Reconciliation Discrepancies Flagged — Source Excel values preserved verbatim',
}) {
  if (!discrepancies || discrepancies.length === 0) return null;

  return (
    <div className="rounded-lg border border-amber-200 bg-amber-50 p-3 text-xs text-amber-950 space-y-2">
      <p className="flex items-center gap-1.5 font-semibold text-amber-900">
        <AlertTriangle className="h-4 w-4 text-amber-600" />
        {title} ({discrepancies.length})
      </p>

      <div className="overflow-x-auto rounded-md border border-amber-200 bg-white">
        <table className="min-w-full border-collapse text-[11px]">
          <thead>
            <tr className="bg-amber-100/70 text-left font-semibold text-amber-950">
              <th className="border-b border-amber-200 px-2.5 py-1.5 whitespace-nowrap">Report Date</th>
              <th className="border-b border-amber-200 px-2.5 py-1.5 whitespace-nowrap">Source Worksheet</th>
              <th className="border-b border-amber-200 px-2.5 py-1.5 whitespace-nowrap">Caller</th>
              <th className="border-b border-amber-200 px-2.5 py-1.5 whitespace-nowrap">Metric</th>
              <th className="border-b border-amber-200 px-2.5 py-1.5 text-right whitespace-nowrap">Source Value</th>
              <th className="border-b border-amber-200 px-2.5 py-1.5 text-right whitespace-nowrap">Calculated Value</th>
              <th className="border-b border-amber-200 px-2.5 py-1.5 text-right whitespace-nowrap">Difference</th>
              <th className="border-b border-amber-200 px-2.5 py-1.5">Records Included &amp; Diagnostic Note</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-amber-100">
            {discrepancies.map((d, idx) => (
              <tr key={idx} className="align-top hover:bg-amber-50/40">
                <td className="px-2.5 py-2 whitespace-nowrap font-medium">
                  {d.reportDate ? formatDateValue(d.reportDate) : '—'}
                </td>
                <td className="px-2.5 py-2 whitespace-nowrap">
                  <span className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-[10px] text-slate-800">
                    {d.sourceWorksheet || '—'}
                  </span>
                </td>
                <td className="px-2.5 py-2 whitespace-nowrap font-semibold text-slate-900">
                  {d.callerName || d.section || '—'}
                </td>
                <td className="px-2.5 py-2 whitespace-nowrap">{d.metric || '—'}</td>
                <td className="px-2.5 py-2 text-right font-semibold tabular-nums whitespace-nowrap">
                  {formatCurrency(d.sourceValue, '—')}
                </td>
                <td className="px-2.5 py-2 text-right font-semibold text-blue-800 tabular-nums whitespace-nowrap">
                  {formatCurrency(d.calculatedValue, '—')}
                </td>
                <td className="px-2.5 py-2 text-right font-bold text-rose-700 tabular-nums whitespace-nowrap">
                  {formatCurrency(d.difference, '—')}
                </td>
                <td className="px-2.5 py-2 text-slate-700 min-w-[260px]">
                  {d.includedRecordsSummary && (
                    <p className="font-medium text-slate-800">
                      Records ({d.includedRecordsCount ?? '—'}): {d.includedRecordsSummary}
                    </p>
                  )}
                  {d.note && <p className="mt-0.5 text-amber-900">{d.note}</p>}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
