import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Building2, Users, IndianRupee, ArrowRight, FileSpreadsheet } from 'lucide-react';
import { fetchDashboardStats } from '../services/api';
import { formatCurrency, formatNumber } from '../utils/formatters';

export default function BankInfoPage() {
  const [banks, setBanks] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    fetchDashboardStats()
      .then((stats) => setBanks(stats.bankSummaries || []))
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="space-y-6">
      <div className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
        <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
          <div>
            <h2 className="text-base font-semibold text-slate-900">Partner Bank Portfolios</h2>
            <p className="mt-1 text-sm text-slate-500">
              Aggregated live totals by bank calculated directly from uploaded Excel records in MySQL.
            </p>
          </div>
          <Link
            to="/upload"
            className="inline-flex items-center gap-2 rounded-lg bg-blue-600 px-3.5 py-2 text-xs font-medium text-white hover:bg-blue-700"
          >
            <FileSpreadsheet className="h-4 w-4" />
            Import Bank Sheet
          </Link>
        </div>
      </div>

      {loading ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {[...Array(3)].map((_, i) => (
            <div key={i} className="h-44 animate-pulse rounded-xl border border-slate-200 bg-white" />
          ))}
        </div>
      ) : banks.length === 0 ? (
        <div className="rounded-xl border border-slate-200 bg-white p-10 text-center text-sm text-slate-500">
          No bank portfolio data available yet. Upload an Excel file to view bank-wise summaries.
        </div>
      ) : (
        <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
          {banks.map((b) => (
            <div
              key={b.bankName}
              className="flex flex-col justify-between rounded-xl border border-slate-200 bg-white p-5 shadow-sm"
            >
              <div>
                <div className="flex items-start justify-between gap-3">
                  <div className="flex items-center gap-3">
                    <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-blue-50 text-blue-600">
                      <Building2 className="h-5 w-5" />
                    </div>
                    <div>
                      <h3 className="text-sm font-semibold text-slate-900">{b.bankName}</h3>
                      <p className="text-xs text-slate-500">
                        Latest Month: {b.latestReportingMonth || 'Not Available'}
                      </p>
                    </div>
                  </div>
                </div>

                <div className="mt-5 space-y-2.5 border-t border-slate-100 pt-4 text-xs">
                  <div className="flex items-center justify-between">
                    <span className="flex items-center gap-1.5 text-slate-500">
                      <Users className="h-3.5 w-3.5" />
                      Customer Accounts
                    </span>
                    <span className="font-semibold text-slate-900 tabular-nums">
                      {formatNumber(b.customerCount)}
                    </span>
                  </div>
                  <div className="flex items-center justify-between">
                    <span className="flex items-center gap-1.5 text-slate-500">
                      <IndianRupee className="h-3.5 w-3.5" />
                      O/S Principal
                    </span>
                    <span className="font-semibold text-slate-900 tabular-nums">
                      {formatCurrency(b.totalOutstandingPrincipal)}
                    </span>
                  </div>
                  <div className="flex items-center justify-between">
                    <span className="text-slate-500">Month TAD</span>
                    <span className="font-medium text-slate-700 tabular-nums">
                      {formatCurrency(b.totalMonthTad)}
                    </span>
                  </div>
                  <div className="flex items-center justify-between">
                    <span className="text-slate-500">Month MAD</span>
                    <span className="font-medium text-slate-700 tabular-nums">
                      {formatCurrency(b.totalMonthMad)}
                    </span>
                  </div>
                </div>
              </div>

              <div className="mt-5 border-t border-slate-100 pt-3">
                <Link
                  to={`/customers?search=${encodeURIComponent(b.bankName === 'Unspecified Bank' ? '' : b.bankName)}`}
                  className="inline-flex items-center gap-1 text-xs font-medium text-blue-600 hover:text-blue-700"
                >
                  Inspect Customers
                  <ArrowRight className="h-3.5 w-3.5" />
                </Link>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
