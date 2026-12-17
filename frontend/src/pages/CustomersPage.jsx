import { useCallback, useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Search, RotateCcw, UserPlus, Download } from 'lucide-react';
import PageHeader from '../components/PageHeader';
import DataTable from '../components/DataTable';
import StatusBadge from '../components/StatusBadge';
import Modal from '../components/Modal';
import { useAppData } from '../context/AppDataContext';
import {
  assignCustomers,
  downloadCustomersExcel,
  extractApiError,
  fetchCustomerFilters,
  fetchCustomers,
  fetchRegionalHeads,
  fetchRegions,
} from '../services/api';
import { displayText, formatCurrency, formatDateTime, formatDateValue } from '../utils/formatters';

export default function CustomersPage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { currentUser, refreshVersion, notify } = useAppData();

  const [searchInput, setSearchInput] = useState(searchParams.get('search') || '');
  const [debouncedSearch, setDebouncedSearch] = useState(searchParams.get('search') || '');
  const [cdBucket, setCdBucket] = useState('');
  const [regionId, setRegionId] = useState(searchParams.get('regionId') || '');
  const [employeeId, setEmployeeId] = useState(searchParams.get('employeeId') || '');
  const [assignmentFlag, setAssignmentFlag] = useState('');
  const [paymentStatus, setPaymentStatus] = useState('');
  const [callerName, setCallerName] = useState('');
  const [recoveryStatus, setRecoveryStatus] = useState('');
  const [followUpDate, setFollowUpDate] = useState('');

  const [sortBy, setSortBy] = useState('id');
  const [sortDir, setSortDir] = useState('asc');
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(Number(localStorage.getItem('crm_page_size')) || 25);

  const [pageData, setPageData] = useState({ content: [], totalElements: 0 });
  const [regions, setRegions] = useState([]);
  const [employees, setEmployees] = useState([]);
  const [recoveryStatuses, setRecoveryStatuses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [exporting, setExporting] = useState(false);

  const [selectedIds, setSelectedIds] = useState([]);
  const [assignModalOpen, setAssignModalOpen] = useState(false);
  const [targetEmpId, setTargetEmpId] = useState('');
  const [assignRemarks, setAssignRemarks] = useState('');
  const [assigning, setAssigning] = useState(false);

  const canAssign = currentUser.role === 'HEAD' || currentUser.role === 'REGIONAL_HEAD';

  useEffect(() => {
    const q = searchParams.get('search') || '';
    const empParam = searchParams.get('employeeId') || '';
    const regParam = searchParams.get('regionId') || '';
    if (q) {
      setSearchInput(q);
      setDebouncedSearch(q);
      setPage(0);
    }
    if (empParam) {
      setEmployeeId(empParam);
      setPage(0);
    }
    if (regParam) {
      setRegionId(regParam);
      setPage(0);
    }
  }, [searchParams]);

  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedSearch(searchInput);
      setPage(0);
    }, 300);
    return () => clearTimeout(timer);
  }, [searchInput]);

  useEffect(() => {
    let active = true;
    Promise.all([
      fetchCustomerFilters().catch(() => ({ recoveryStatuses: [] })),
      fetchRegions().catch(() => []),
      fetchRegionalHeads().catch(() => []),
    ]).then(([f, regs, rhs]) => {
      if (!active) return;
      setRecoveryStatuses(f?.recoveryStatuses || []);
      setRegions(regs || []);
      setEmployees((rhs || []).filter((u) => u.active !== false));
    });
    return () => {
      active = false;
    };
  }, [currentUser.id, currentUser.role, refreshVersion]);

  const loadCustomers = useCallback(async () => {
    setLoading(true);
    try {
      const res = await fetchCustomers({
        search: debouncedSearch,
        cdBucket,
        regionId: regionId ? Number(regionId) : undefined,
        employeeId: employeeId === 'UNASSIGNED' ? -1 : employeeId ? Number(employeeId) : undefined,
        assignmentFlag: assignmentFlag || undefined,
        paymentStatus: paymentStatus || undefined,
        callerName: callerName || undefined,
        recoveryStatus,
        followUpDate,
        page,
        size: pageSize,
        sortBy,
        sortDir,
      });
      setPageData(res || { content: [], totalElements: 0 });
    } catch (err) {
      notify(extractApiError(err, 'Failed to load customers.'), 'error');
    } finally {
      setLoading(false);
    }
  }, [debouncedSearch, cdBucket, regionId, employeeId, assignmentFlag, paymentStatus, callerName, recoveryStatus, followUpDate, page, pageSize, sortBy, sortDir, notify]);

  useEffect(() => {
    loadCustomers();
  }, [loadCustomers, currentUser.id, refreshVersion]);

  const handleSort = (key) => {
    if (sortBy === key) {
      setSortDir((prev) => (prev === 'asc' ? 'desc' : 'asc'));
    } else {
      setSortBy(key);
      setSortDir('asc');
    }
  };

  const toggleSelect = (id, e) => {
    e.stopPropagation();
    setSelectedIds((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  };

  const rows = pageData.content || [];

  const toggleSelectAllPage = (e) => {
    if (e.target.checked) {
      setSelectedIds(rows.map((r) => r.id));
    } else {
      setSelectedIds([]);
    }
  };

  const handleAssignSubmit = async (e) => {
    e.preventDefault();
    if (!targetEmpId) {
      notify('Please select an employee.', 'error');
      return;
    }
    setAssigning(true);
    try {
      const res = await assignCustomers({
        customerIds: selectedIds,
        employeeId: Number(targetEmpId),
        remarks: assignRemarks,
      });
      notify(`Assigned ${res.assignedCount} customer(s) in MySQL.`);
      setSelectedIds([]);
      setAssignRemarks('');
      setTargetEmpId('');
      setAssignModalOpen(false);
      loadCustomers();
    } catch (err) {
      notify(extractApiError(err, 'Assignment failed.'), 'error');
    } finally {
      setAssigning(false);
    }
  };

  const handleExportExcel = async () => {
    setExporting(true);
    try {
      await downloadCustomersExcel({
        search: debouncedSearch,
        cdBucket,
        regionId: regionId ? Number(regionId) : undefined,
        employeeId: employeeId === 'UNASSIGNED' ? -1 : employeeId ? Number(employeeId) : undefined,
        assignmentFlag: assignmentFlag || undefined,
        recoveryStatus,
        followUpDate,
        ids: selectedIds.length > 0 ? selectedIds : undefined,
        sortBy,
        sortDir,
      });
      notify('Exported customer Excel (.xlsx) successfully.');
    } catch (err) {
      notify(extractApiError(err, 'Excel export failed.'), 'error');
    } finally {
      setExporting(false);
    }
  };

  const columns = [
    ...(canAssign
      ? [
          {
            key: '_select',
            label: (
              <input
                type="checkbox"
                checked={rows.length > 0 && rows.every((r) => selectedIds.includes(r.id))}
                onChange={toggleSelectAllPage}
                onClick={(e) => e.stopPropagation()}
                aria-label="Select all on page"
              />
            ),
            render: (r) => (
              <input
                type="checkbox"
                checked={selectedIds.includes(r.id)}
                onChange={(e) => toggleSelect(r.id, e)}
                onClick={(e) => e.stopPropagation()}
                aria-label={`Select ${r.customerId}`}
              />
            ),
          },
        ]
      : []),
    {
      key: 'customerId',
      label: 'Customer ID',
      sortable: true,
      render: (r) => <span className="font-mono text-xs font-semibold text-blue-700">{displayText(r.customerId)}</span>,
    },
    {
      key: 'realid',
      label: 'Real ID',
      sortable: true,
      render: (r) => <span className="font-mono text-xs font-medium text-slate-700">{displayText(r.realid)}</span>,
    },
    {
      key: 'firstName',
      label: 'Customer Name',
      sortable: true,
      render: (r) => <span className="font-medium text-slate-900">{displayText(r.fullName)}</span>,
    },
    { key: 'bank', label: 'Bank', sortable: true },
    { key: 'state', label: 'State', sortable: true },
    { key: 'city', label: 'City', sortable: true },
    { key: 'primaryPhoneNo', label: 'Phone', sortable: true },
    {
      key: 'osPrincipalMonthend',
      label: 'Outstanding Principal',
      sortable: true,
      align: 'right',
      render: (r) => formatCurrency(r.osPrincipalMonthend),
    },
    { key: 'monthTad', label: 'Month TAD', sortable: true, align: 'right', render: (r) => formatCurrency(r.monthTad) },
    { key: 'monthMad', label: 'Month MAD', sortable: true, align: 'right', render: (r) => formatCurrency(r.monthMad) },
    { key: 'dpdMonthend', label: 'DPD', sortable: true, align: 'right' },
    { key: 'cdBucket1', label: 'CD Bucket', sortable: true, render: (r) => <StatusBadge status={r.cdBucket1} /> },
    { key: 'occupation', label: 'Occupation', sortable: true },
    { key: 'regionName', label: 'Region', render: (r) => r.regionName || r.state || 'Unassigned' },
    {
      key: 'tcName',
      label: 'Caller Name (Excel)',
      render: (r) => {
        const caller = r.lastCallerName || r.tcName;
        return caller ? <span className="text-slate-700">{caller}</span> : <span className="text-xs text-slate-400">—</span>;
      },
    },
    {
      key: 'assignedRegionalHeadName',
      label: 'Assigned Regional Head',
      render: (r) => {
        const assignee = r.assignedRegionalHeadName || r.assignedEmployeeName;
        if (assignee) {
          return (
            <div className="flex items-center gap-1.5">
              <span className="font-medium text-slate-900">{assignee}</span>
              {(r.assignmentFlag === 'AUTO_ASSIGNED_RH' || r.assignmentFlag === 'AUTO_ASSIGNED') && (
                <span className="rounded bg-blue-50 px-1.5 py-0.5 text-[10px] font-medium text-blue-700">Auto Region</span>
              )}
            </div>
          );
        }
        if (r.assignmentFlag && r.assignmentFlag.startsWith('FLAGGED')) {
          return (
            <span
              title={r.assignmentFlagReason || 'Flagged for manual review'}
              className="inline-flex items-center rounded bg-amber-100 px-2 py-0.5 text-[11px] font-semibold text-amber-800"
            >
              Flagged Review
            </span>
          );
        }
        return <span className="text-xs italic text-amber-600">Unassigned</span>;
      },
    },
    { key: 'lastContactedAt', label: 'Last Contacted', render: (r) => formatDateTime(r.lastContactedAt) },
    { key: 'nextFollowUpDate', label: 'Next Follow-up', render: (r) => formatDateValue(r.nextFollowUpDate) },
    {
      key: 'paymentStatus',
      label: 'Payment',
      render: (r) => (
        <div>
          <StatusBadge status={r.paymentStatus || 'Unpaid'} />
          {r.latestCollectionAmount ? (
            <p className="mt-0.5 text-[11px] font-medium text-emerald-700">{formatCurrency(r.latestCollectionAmount)}</p>
          ) : null}
        </div>
      ),
    },
    {
      key: 'latestRecoveryStatus',
      label: 'Dispo / Status',
      render: (r) => <StatusBadge status={r.dispoStatus || r.latestRecoveryStatus || 'Pending Contact'} />,
    },
  ];

  const clearFilters = () => {
    setSearchInput('');
    setDebouncedSearch('');
    setCdBucket('');
    setRegionId('');
    setEmployeeId('');
    setAssignmentFlag('');
    setPaymentStatus('');
    setCallerName('');
    setRecoveryStatus('');
    setFollowUpDate('');
    setPage(0);
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Customer Management"
        subtitle="Active N1, N2, and N3 recovery accounts from MySQL (paginated)"
        actions={
          <>
            {canAssign && selectedIds.length > 0 && (
              <button
                type="button"
                onClick={() => setAssignModalOpen(true)}
                className="inline-flex items-center gap-2 rounded-lg bg-blue-600 px-3.5 py-2 text-sm font-medium text-white shadow-sm hover:bg-blue-700"
              >
                <UserPlus className="h-4 w-4" />
                Assign Selected ({selectedIds.length})
              </button>
            )}
            <button
              type="button"
              disabled={exporting}
              onClick={handleExportExcel}
              className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
            >
              <Download className="h-4 w-4" />
              {exporting ? 'Exporting...' : `Export Excel (${selectedIds.length > 0 ? selectedIds.length : pageData.totalElements || 0})`}
            </button>
          </>
        }
      />

      <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-6">
          <div className="relative lg:col-span-2">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type="text"
              value={searchInput}
              onChange={(e) => setSearchInput(e.target.value)}
              placeholder="Search name, Customer ID, Real ID, phone..."
              className="w-full rounded-lg border border-slate-200 bg-slate-50 py-2 pl-9 pr-3 text-sm focus:border-blue-500 focus:bg-white focus:outline-none"
            />
          </div>

          <select
            value={cdBucket}
            onChange={(e) => {
              setCdBucket(e.target.value);
              setPage(0);
            }}
            className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm"
          >
            <option value="">All Buckets (N1/N2/N3)</option>
            <option value="N1">N1</option>
            <option value="N2">N2</option>
            <option value="N3">N3</option>
          </select>

          <select
            value={regionId}
            onChange={(e) => {
              setRegionId(e.target.value);
              setPage(0);
            }}
            className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm"
          >
            <option value="">All Regions</option>
            {regions.map((r) => (
              <option key={r.id} value={r.id}>
                {r.name}
              </option>
            ))}
          </select>

          <select
            value={employeeId}
            onChange={(e) => {
              setEmployeeId(e.target.value);
              setPage(0);
            }}
            className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm"
          >
            <option value="">All Regional Heads</option>
            <option value="UNASSIGNED">Unassigned Only</option>
            {employees.map((u) => (
              <option key={u.id} value={u.id}>
                {u.fullName}
              </option>
            ))}
          </select>

          <select
            value={recoveryStatus}
            onChange={(e) => {
              setRecoveryStatus(e.target.value);
              setPage(0);
            }}
            className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm"
          >
            <option value="">All Recovery Statuses</option>
            {recoveryStatuses.map((st) => (
              <option key={st} value={st}>
                {st}
              </option>
            ))}
          </select>
        </div>

        <div className="mt-3 flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-3">
          <div className="flex flex-wrap items-center gap-3 text-xs text-slate-600">
            <div className="flex items-center gap-2">
              <label htmlFor="followup-filter">Follow-up Date:</label>
              <input
                id="followup-filter"
                type="date"
                value={followUpDate}
                onChange={(e) => {
                  setFollowUpDate(e.target.value);
                  setPage(0);
                }}
                className="rounded-md border border-slate-200 px-2.5 py-1 text-xs"
              />
            </div>
            <div className="flex items-center gap-2">
              <label htmlFor="assign-flag-filter">RH Assignment:</label>
              <select
                id="assign-flag-filter"
                value={assignmentFlag}
                onChange={(e) => {
                  setAssignmentFlag(e.target.value);
                  setPage(0);
                }}
                className="rounded-md border border-slate-200 bg-white px-2.5 py-1 text-xs"
              >
                <option value="">All Assignment States</option>
                <option value="FLAGGED">Flagged for Manual Review</option>
                <option value="AUTO_ASSIGNED_RH">Auto-Assigned (Region)</option>
                <option value="MANUAL_ASSIGNED_RH">Manually Assigned (RH)</option>
                <option value="UNASSIGNED">Unassigned</option>
              </select>
            </div>
            <div className="flex items-center gap-2">
              <label htmlFor="payment-filter">Payment:</label>
              <select
                id="payment-filter"
                value={paymentStatus}
                onChange={(e) => {
                  setPaymentStatus(e.target.value);
                  setPage(0);
                }}
                className="rounded-md border border-slate-200 bg-white px-2.5 py-1 text-xs"
              >
                <option value="">All (Paid + Unpaid)</option>
                <option value="PAID">Paid Only</option>
                <option value="UNPAID">Unpaid Only</option>
              </select>
            </div>
            <div className="flex items-center gap-2">
              <label htmlFor="caller-filter">Caller:</label>
              <input
                id="caller-filter"
                type="text"
                placeholder="Filter caller..."
                value={callerName}
                onChange={(e) => {
                  setCallerName(e.target.value);
                  setPage(0);
                }}
                className="rounded-md border border-slate-200 px-2.5 py-1 text-xs"
              />
            </div>
          </div>
          <button
            type="button"
            onClick={clearFilters}
            className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-600 hover:text-slate-900"
          >
            <RotateCcw className="h-3.5 w-3.5" /> Reset Filters
          </button>
        </div>
      </div>

      <DataTable
        columns={columns}
        rows={rows}
        loading={loading}
        page={page}
        pageSize={pageSize}
        totalElements={pageData.totalElements || 0}
        onPageChange={setPage}
        onPageSizeChange={(newSize) => {
          setPageSize(newSize);
          setPage(0);
        }}
        sortBy={sortBy}
        sortDir={sortDir}
        onSort={handleSort}
        onRowClick={(row) => navigate(`/customers/${row.id}`)}
        emptyMessage="No customers found in MySQL matching the current filters. Upload an Excel sheet to import N1/N2/N3 accounts."
      />

      <Modal
        isOpen={assignModalOpen}
        onClose={() => setAssignModalOpen(false)}
        title="Assign / Reassign Regional Head"
        subtitle={`Allocating ${selectedIds.length} selected customer(s). Assignment history is preserved.`}
      >
        <form onSubmit={handleAssignSubmit} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Target Regional Head *</label>
            <select
              required
              value={targetEmpId}
              onChange={(e) => setTargetEmpId(e.target.value)}
              className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
            >
              <option value="">Choose Regional Head...</option>
              {employees.map((rh) => (
                <option key={rh.id} value={rh.id}>
                  {rh.fullName} ({(rh.assignedRegions || []).map((r) => r.name).join(', ') || 'No Regions'})
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Assignment Remarks</label>
            <textarea
              rows={2}
              value={assignRemarks}
              onChange={(e) => setAssignRemarks(e.target.value)}
              placeholder="Optional instructions or reason for reassignment..."
              className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end gap-2 border-t border-slate-100 pt-4">
            <button
              type="button"
              onClick={() => setAssignModalOpen(false)}
              className="rounded-lg border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={assigning}
              className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700 disabled:opacity-50"
            >
              {assigning ? 'Assigning...' : 'Confirm Assignment'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
