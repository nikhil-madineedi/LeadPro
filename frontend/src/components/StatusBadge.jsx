const STATUS_MAP = {
  // Import & Email statuses
  COMPLETED: { style: 'bg-emerald-50 text-emerald-700 border-emerald-200', label: 'Completed' },
  COMPLETED_WITH_ERRORS: { style: 'bg-amber-50 text-amber-700 border-amber-200', label: 'Completed with Errors' },
  FAILED: { style: 'bg-rose-50 text-rose-700 border-rose-200', label: 'Failed' },
  PROCESSING: { style: 'bg-blue-50 text-blue-700 border-blue-200', label: 'Processing' },
  PENDING_APPROVAL: { style: 'bg-amber-50 text-amber-700 border-amber-200', label: 'Pending Approval' },
  APPROVED: { style: 'bg-emerald-50 text-emerald-700 border-emerald-200', label: 'Approved & Imported' },
  REJECTED: { style: 'bg-rose-50 text-rose-700 border-rose-200', label: 'Rejected' },

  // Account & Region statuses
  ACTIVE: { style: 'bg-emerald-50 text-emerald-700 border-emerald-200', label: 'Active' },
  INACTIVE: { style: 'bg-slate-100 text-slate-600 border-slate-200', label: 'Inactive' },
  REASSIGNED: { style: 'bg-indigo-50 text-indigo-700 border-indigo-200', label: 'Reassigned' },

  // Roles
  HEAD: { style: 'bg-purple-50 text-purple-700 border-purple-200', label: 'Head' },
  REGIONAL_HEAD: { style: 'bg-blue-50 text-blue-700 border-blue-200', label: 'Regional Head' },
  EMPLOYEE: { style: 'bg-slate-100 text-slate-700 border-slate-200', label: 'Employee' },

  // PTP statuses
  FULFILLED: { style: 'bg-emerald-50 text-emerald-700 border-emerald-200', label: 'Fulfilled' },
  PARTIAL_PAYMENT: { style: 'bg-sky-50 text-sky-700 border-sky-200', label: 'Partial Payment' },
  BROKEN: { style: 'bg-rose-50 text-rose-700 border-rose-200', label: 'Broken' },
  REVISED: { style: 'bg-amber-50 text-amber-700 border-amber-200', label: 'Revised' },

  // Buckets
  N1: { style: 'bg-sky-50 text-sky-700 border-sky-200', label: 'N1' },
  N2: { style: 'bg-amber-50 text-amber-700 border-amber-200', label: 'N2' },
  N3: { style: 'bg-rose-50 text-rose-700 border-rose-200', label: 'N3' },

  // Follow-ups
  OVERDUE: { style: 'bg-rose-50 text-rose-700 border-rose-200', label: 'Overdue' },
  DUE_TODAY: { style: 'bg-amber-50 text-amber-700 border-amber-200', label: 'Due Today' },
  TOMORROW: { style: 'bg-sky-50 text-sky-700 border-sky-200', label: 'Tomorrow' },
  UPCOMING: { style: 'bg-indigo-50 text-indigo-700 border-indigo-200', label: 'Upcoming' },
};

export default function StatusBadge({ status }) {
  const raw = status ? String(status).trim() : '';
  const key = raw.toUpperCase().replace(/\s+/g, '_');
  const match = STATUS_MAP[key];

  const style = match ? match.style : 'bg-slate-100 text-slate-700 border-slate-200';
  const label = match ? match.label : raw || 'Unknown';

  return (
    <span className={`inline-flex items-center whitespace-nowrap rounded-full border px-2.5 py-0.5 text-xs font-medium ${style}`}>
      {label}
    </span>
  );
}
