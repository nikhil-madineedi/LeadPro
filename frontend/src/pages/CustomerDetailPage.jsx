import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, BookOpen, Handshake, Loader2, ShieldAlert, UserPlus } from 'lucide-react';
import PageHeader from '../components/PageHeader';
import StatusBadge from '../components/StatusBadge';
import Modal from '../components/Modal';
import { useAppData } from '../context/AppDataContext';
import {
  assignCustomers,
  createActivityLog,
  createPtp,
  extractApiError,
  fetchBptps,
  fetchCustomerActivities,
  fetchCustomerAssignments,
  fetchCustomerById,
  fetchPtps,
  fetchRegionalHeads,
} from '../services/api';
import { displayText, formatCurrency, formatDateTime, formatDateValue } from '../utils/formatters';

function InfoGrid({ title, fields }) {
  return (
    <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <h3 className="mb-4 border-b border-slate-100 pb-2.5 text-sm font-semibold text-slate-900">{title}</h3>
      <dl className="grid grid-cols-1 gap-x-6 gap-y-3 sm:grid-cols-2 lg:grid-cols-3">
        {fields.map(([label, value]) => (
          <div key={label} className="min-w-0">
            <dt className="text-[11px] font-medium uppercase tracking-wider text-slate-400">{label}</dt>
            <dd className="mt-0.5 break-words text-sm font-medium text-slate-800">{value}</dd>
          </div>
        ))}
      </dl>
    </div>
  );
}

export default function CustomerDetailPage() {
  const { id } = useParams();
  const { currentUser, refreshVersion, notify } = useAppData();

  const [customer, setCustomer] = useState(null);
  const [activities, setActivities] = useState([]);
  const [assignments, setAssignments] = useState([]);
  const [ptps, setPtps] = useState([]);
  const [bptps, setBptps] = useState([]);
  const [employees, setEmployees] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [activityModal, setActivityModal] = useState(false);
  const [ptpModal, setPtpModal] = useState(false);
  const [assignModal, setAssignModal] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const [activityForm, setActivityForm] = useState({
    contactMethod: 'Phone Call',
    contactOutcome: 'Contacted',
    recoveryStatus: 'Follow-up Required',
    remarks: '',
    customerNotes: '',
    nextFollowUpDate: '',
    additionalNotes: '',
    createPtp: false,
    promisedAmount: '',
    promiseDate: '',
  });
  const [ptpForm, setPtpForm] = useState({ promisedAmount: '', promiseDate: '', remarks: '' });
  const [targetEmpId, setTargetEmpId] = useState('');

  const canAssign = currentUser.role === 'HEAD' || currentUser.role === 'REGIONAL_HEAD';

  const loadAll = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [cust, acts, assigns, ptpList, bptpList, emps] = await Promise.all([
        fetchCustomerById(id),
        fetchCustomerActivities(id),
        fetchCustomerAssignments(id),
        fetchPtps({ customerDbId: id }),
        fetchBptps({ customerDbId: id }),
        fetchRegionalHeads().catch(() => []),
      ]);
      setCustomer(cust);
      setActivities(acts || []);
      setAssignments(assigns || []);
      setPtps(ptpList || []);
      setBptps(bptpList || []);
      setEmployees((emps || []).filter((u) => u.active !== false));
    } catch (err) {
      setError(extractApiError(err, 'Unable to load customer profile.'));
    } finally {
      setLoading(false);
    }
  }, [id, canAssign]);

  useEffect(() => {
    loadAll();
  }, [loadAll, currentUser.id, refreshVersion]);

  if (loading) {
    return (
      <div className="flex items-center justify-center py-20 text-slate-500">
        <Loader2 className="mr-2 h-5 w-5 animate-spin text-blue-600" />
        <span>Loading customer profile...</span>
      </div>
    );
  }

  if (error || !customer) {
    return (
      <div className="rounded-xl border border-rose-200 bg-rose-50 p-8 text-center">
        <ShieldAlert className="mx-auto h-8 w-8 text-rose-600" />
        <p className="mt-2 text-base font-semibold text-rose-900">{error || 'Customer record not found.'}</p>
        <Link to="/customers" className="mt-4 inline-flex items-center gap-1 text-sm font-medium text-rose-800 underline">
          <ArrowLeft className="h-4 w-4" /> Back to Customers
        </Link>
      </div>
    );
  }

  const handleLogSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      await createActivityLog(customer.id, {
        contactMethod: activityForm.contactMethod,
        contactOutcome: activityForm.contactOutcome,
        recoveryStatus: activityForm.recoveryStatus,
        remarks: activityForm.remarks,
        customerNotes: activityForm.customerNotes,
        nextFollowUpDate: activityForm.nextFollowUpDate || null,
        additionalNotes: activityForm.additionalNotes,
      });
      if (activityForm.createPtp && activityForm.promisedAmount && activityForm.promiseDate) {
        await createPtp({
          customerDbId: customer.id,
          promisedAmount: Number(activityForm.promisedAmount),
          promiseDate: activityForm.promiseDate,
          promiseRemarks: activityForm.remarks,
        });
      }
      notify('Daily activity saved to MySQL.');
      setActivityModal(false);
      setActivityForm({
        contactMethod: 'Phone Call',
        contactOutcome: 'Contacted',
        recoveryStatus: 'Follow-up Required',
        remarks: '',
        customerNotes: '',
        nextFollowUpDate: '',
        additionalNotes: '',
        createPtp: false,
        promisedAmount: '',
        promiseDate: '',
      });
      loadAll();
    } catch (err) {
      notify(extractApiError(err, 'Failed to save activity.'), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const handlePtpSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      await createPtp({
        customerDbId: customer.id,
        promisedAmount: Number(ptpForm.promisedAmount),
        promiseDate: ptpForm.promiseDate,
        promiseRemarks: ptpForm.remarks,
      });
      notify('PTP created in MySQL.');
      setPtpModal(false);
      setPtpForm({ promisedAmount: '', promiseDate: '', remarks: '' });
      loadAll();
    } catch (err) {
      notify(extractApiError(err, 'Failed to create PTP.'), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const extraEntries = customer.extraFields ? Object.entries(customer.extraFields) : [];

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <Link to="/customers" className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 hover:text-slate-900">
          <ArrowLeft className="h-4 w-4" /> Back to Customers
        </Link>
      </div>

      <PageHeader
        title={`${displayText(customer.firstName)} ${customer.lastName || ''}`.trim()}
        subtitle={`Customer ID: ${displayText(customer.customerId)} • Real ID: ${displayText(customer.realid)} • Bank: ${displayText(customer.bank)} • Source: ${displayText(customer.importFileName)}`}
        actions={
          <>
            {canAssign && (
              <button
                type="button"
                onClick={() => setAssignModal(true)}
                className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
              >
                <UserPlus className="h-4 w-4" /> {(customer.assignedRegionalHeadName || customer.assignedEmployeeName) ? 'Reassign RH' : 'Assign RH'}
              </button>
            )}
            <button
              type="button"
              onClick={() => setPtpModal(true)}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              <Handshake className="h-4 w-4" /> New PTP
            </button>
            <button
              type="button"
              onClick={() => setActivityModal(true)}
              className="inline-flex items-center gap-1.5 rounded-lg bg-blue-600 px-3.5 py-2 text-sm font-medium text-white hover:bg-blue-700"
            >
              <BookOpen className="h-4 w-4" /> Add Activity Log
            </button>
          </>
        }
      />

      <div className="rounded-xl border border-blue-200 bg-blue-50/60 p-4">
        <div className="mb-3 flex flex-wrap items-center gap-4 border-b border-blue-200/70 pb-2.5 text-xs">
          <div>
            <span className="font-semibold uppercase text-blue-700">Customer ID:</span>{' '}
            <span className="font-mono font-bold text-slate-900">{displayText(customer.customerId)}</span>
          </div>
          <div>
            <span className="font-semibold uppercase text-blue-700">Real ID:</span>{' '}
            <span className="font-mono font-bold text-slate-900">{displayText(customer.realid)}</span>
          </div>
        </div>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-5">
          <div>
            <p className="text-[11px] font-semibold uppercase text-blue-700">Region</p>
            <p className="mt-0.5 text-sm font-semibold text-slate-900">{customer.regionName || customer.state || 'Unassigned'}</p>
          </div>
          <div>
            <p className="text-[11px] font-semibold uppercase text-blue-700">Assigned Regional Head</p>
            <p className="mt-0.5 text-sm font-semibold text-slate-900">
              {customer.assignedRegionalHeadName || customer.assignedEmployeeName || 'Unassigned'}
            </p>
          </div>
          <div>
            <p className="text-[11px] font-semibold uppercase text-blue-700">Payment &amp; Dispo Status</p>
            <div className="mt-1 flex flex-wrap items-center gap-1.5">
              <StatusBadge status={customer.paymentStatus || 'Unpaid'} />
              <StatusBadge status={customer.dispoStatus || customer.latestRecoveryStatus || 'Pending Contact'} />
            </div>
            {customer.latestCollectionAmount ? (
              <p className="mt-1 text-xs font-semibold text-emerald-700">
                Collected: {formatCurrency(customer.latestCollectionAmount)}
                {customer.latestCollectionDate ? ` (${formatDateValue(customer.latestCollectionDate)})` : ''}
              </p>
            ) : null}
          </div>
          <div>
            <p className="text-[11px] font-semibold uppercase text-blue-700">Caller &amp; Tracing</p>
            <p className="mt-0.5 text-sm font-medium text-slate-800">{customer.lastCallerName || customer.tcName || '—'}</p>
            {(customer.tracingRequired || customer.tracedStatus) && (
              <p className="text-xs text-slate-500">
                Trace Req: {customer.tracingRequired || '—'} · Traced: {customer.tracedStatus || '—'}
              </p>
            )}
          </div>
          <div>
            <p className="text-[11px] font-semibold uppercase text-blue-700">Next Follow-up</p>
            <p className="mt-0.5 text-sm font-semibold text-slate-900">{formatDateValue(customer.nextFollowUpDate)}</p>
            <p className="text-xs text-slate-500">Last Contacted: {formatDateTime(customer.lastContactedAt)}</p>
          </div>
        </div>
      </div>

      {customer.assignmentFlag && customer.assignmentFlag.startsWith('FLAGGED') && (
        <div className="flex items-start gap-2.5 rounded-xl border border-amber-300 bg-amber-50 p-4 text-sm text-amber-900">
          <ShieldAlert className="mt-0.5 h-5 w-5 shrink-0 text-amber-600" />
          <div>
            <p className="font-semibold">Automatic TC Assignment Flagged for Correction ({customer.assignmentFlag})</p>
            <p className="mt-0.5 text-xs text-amber-800">
              {customer.assignmentFlagReason || 'TC Name or region mapping could not be resolved automatically during import.'}
            </p>
          </div>
        </div>
      )}

      <InfoGrid
        title="A. Basic Information (Original Bank Data)"
        fields={[
          ['Real ID', displayText(customer.realid)],
          ['Customer ID', displayText(customer.customerId)],
          ['Bank', displayText(customer.bank)],
          ['Reporting Month', formatDateValue(customer.reportingMonth)],
          ['First Name', displayText(customer.firstName)],
          ['Last Name', displayText(customer.lastName)],
          ['Occupation', displayText(customer.occupation)],
        ]}
      />

      <InfoGrid
        title="B. Contact Information"
        fields={[
          ['Primary Phone', displayText(customer.primaryPhoneNo)],
          ['Email', displayText(customer.email)],
          ['Alternate Phone 1', displayText(customer.alternatePhoneNo1)],
          ['Alternate Phone 2', displayText(customer.alternatePhoneNo2)],
          ['Alternate Phone 3', displayText(customer.alternatePhoneNo3)],
          ['Alternate Phone 4', displayText(customer.alternatePhoneNo4)],
          ['Alternate Phone 5', displayText(customer.alternatePhoneNo5)],
        ]}
      />

      <InfoGrid
        title="C. Address Information"
        fields={[
          ['State', displayText(customer.state)],
          ['City', displayText(customer.city)],
          ['Pincode', displayText(customer.pincode)],
          ['App Latest City', displayText(customer.appLatestCity)],
          ['Address', displayText(customer.address)],
          ['Blue Dart Address', displayText(customer.blueDartAddress)],
        ]}
      />

      <InfoGrid
        title="D. Financial & Loan Information"
        fields={[
          ['Outstanding Principal', formatCurrency(customer.osPrincipalMonthend)],
          ['Month TAD', formatCurrency(customer.monthTad)],
          ['Month MAD', formatCurrency(customer.monthMad)],
          ['Month Start ENR', formatCurrency(customer.monthStartEnr)],
          ['Credit Limit', formatCurrency(customer.credtLimit)],
          ['Current EMI Lien Bal', formatCurrency(customer.currentEmiLienBal)],
          ['Final Stab Amt', formatCurrency(customer.finalStabAmt)],
          ['Final RB1 Amt', formatCurrency(customer.finalRb1Amt)],
          ['Final RB2 Amt', formatCurrency(customer.finalRb2Amt)],
          ['Final RB3 Amt', formatCurrency(customer.finalRb3Amt)],
          ['Final RB4 Amt', formatCurrency(customer.finalRb4Amt)],
          ['Final RB5 Amt', formatCurrency(customer.finalRb5Amt)],
        ]}
      />

      <InfoGrid
        title="E. Payment Information"
        fields={[
          ['Last Paid Amount', formatCurrency(customer.lastPaidAmt)],
          ['Last Payment Date', formatDateValue(customer.lastPaymentDate)],
          ['Current Bill Date', formatDateValue(customer.currentBillDate)],
          ['Bill Date', formatDateValue(customer.billDate)],
          ['DPD Month End', displayText(customer.dpdMonthend)],
        ]}
      />

      <InfoGrid
        title="F. Eligibility Information"
        fields={[
          ['React Eligible', displayText(customer.reacteligible)],
          ['React Key', displayText(customer.reactkey)],
          ['React Expiry Date', formatDateValue(customer.reactexpirydate)],
          ['EMI Eligible', displayText(customer.emieligible)],
          ['EMI Basis', displayText(customer.emibasis)],
          ['EMI Offer Expiry Date', formatDateValue(customer.emiofferexpirydate)],
        ]}
      />

      <InfoGrid
        title="G & H. Account & Bank-Provided Agency Fields"
        fields={[
          ['First CD Bucket (Filter Key)', displayText(customer.cdBucket1)],
          ['Second CD Bucket (Preserved)', displayText(customer.cdBucket2)],
          ['Block Code Man', displayText(customer.blockCodeMan)],
          ['Block Code Sys', displayText(customer.blockCodeSys)],
          ['Block Code Card', displayText(customer.blockCodeCard)],
          ['Agency December', displayText(customer.agencyDecember)],
          ['Retain', displayText(customer.retain)],
          ['Last Month Allocation', displayText(customer.lastMonthAllocation)],
          ['Last Month Caller Name', displayText(customer.lastMonthCallerName)],
          ['Caller Name (Daily / Source Excel)', displayText(customer.lastCallerName || customer.tcName)],
          ['This Month', displayText(customer.thisMonth)],
          ['App Login Latest', formatDateValue(customer.appLoginLatest)],
        ]}
      />

      {extraEntries.length > 0 && (
        <InfoGrid
          title="Additional Bank-Provided Columns"
          fields={extraEntries.map(([k, v]) => [k, displayText(v)])}
        />
      )}

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <h3 className="mb-3 text-sm font-semibold text-slate-900">I. Daily Interaction Timeline ({activities.length})</h3>
          <div className="space-y-3">
            {activities.map((act) => (
              <div key={act.id} className="rounded-lg border border-slate-100 bg-slate-50 p-3 text-xs">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="font-semibold text-slate-900">{act.employeeName} • {act.contactMethod}</span>
                  <span className="text-slate-500">{formatDateTime(act.contactDateTime)}</span>
                </div>
                <div className="mt-1.5 flex flex-wrap items-center gap-2">
                  <StatusBadge status={act.contactOutcome} />
                  <StatusBadge status={act.recoveryStatus} />
                </div>
                <p className="mt-2 text-slate-700">{act.remarks}</p>
                {act.nextFollowUpDate && (
                  <p className="mt-1 text-slate-500">Next follow-up: {formatDateValue(act.nextFollowUpDate)}</p>
                )}
              </div>
            ))}
            {activities.length === 0 && <p className="text-sm text-slate-500">No interactions logged yet.</p>}
          </div>
        </div>

        <div className="space-y-6">
          <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <h3 className="mb-3 text-sm font-semibold text-slate-900">PTP &amp; BPTP History ({ptps.length} PTP / {bptps.length} BPTP)</h3>
            <div className="space-y-2.5">
              {ptps.map((p) => (
                <div key={p.id} className="flex items-center justify-between rounded-lg border border-slate-100 bg-slate-50 p-3 text-xs">
                  <div>
                    <p className="font-semibold text-slate-900">
                      PTP #{p.id} • {formatCurrency(p.promisedAmount)}
                      {p.originalPtpId ? ` (Revised from #${p.originalPtpId})` : ''}
                    </p>
                    <p className="text-slate-500">Due: {formatDateValue(p.promiseDate)} • Paid: {formatCurrency(p.paidAmount)}</p>
                  </div>
                  <StatusBadge status={p.status} />
                </div>
              ))}
              {ptps.length === 0 && <p className="text-sm text-slate-500">No promises recorded yet.</p>}
            </div>
          </div>

          <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <h3 className="mb-3 text-sm font-semibold text-slate-900">Assignment History ({assignments.length})</h3>
            <div className="space-y-2">
              {assignments.map((a) => (
                <div key={a.id} className="flex items-center justify-between rounded-lg border border-slate-100 bg-slate-50 p-3 text-xs">
                  <div>
                    <p className="font-semibold text-slate-900">
                      {a.employeeName} {a.previousEmployeeName ? `(from ${a.previousEmployeeName})` : ''}
                    </p>
                    <p className="text-slate-500">{formatDateTime(a.assignedAt)} • {a.remarks || a.assignedByName}</p>
                  </div>
                  <StatusBadge status={a.assignmentStatus} />
                </div>
              ))}
              {assignments.length === 0 && <p className="text-sm text-slate-500">Not assigned yet.</p>}
            </div>
          </div>
        </div>
      </div>

      <Modal isOpen={activityModal} onClose={() => setActivityModal(false)} title="Add Daily Interaction Record">
        <form onSubmit={handleLogSubmit} className="space-y-3.5">
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Contact Method</label>
              <select
                value={activityForm.contactMethod}
                onChange={(e) => setActivityForm({ ...activityForm, contactMethod: e.target.value })}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              >
                <option>Phone Call</option>
                <option>Field Visit</option>
                <option>Other</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Contact Outcome</label>
              <select
                value={activityForm.contactOutcome}
                onChange={(e) => setActivityForm({ ...activityForm, contactOutcome: e.target.value })}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              >
                <option>Contacted</option>
                <option>No Response</option>
                <option>Number Switched Off</option>
                <option>Wrong Number</option>
                <option>Customer Unavailable</option>
                <option>Requested Callback</option>
                <option>Other</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Recovery Status</label>
              <select
                value={activityForm.recoveryStatus}
                onChange={(e) => setActivityForm({ ...activityForm, recoveryStatus: e.target.value })}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              >
                <option>Interested</option>
                <option>Not Interested</option>
                <option>Payment Committed</option>
                <option>Payment Made</option>
                <option>Follow-up Required</option>
                <option>Unable to Contact</option>
                <option>Other</option>
              </select>
            </div>
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Remarks *</label>
            <textarea
              required
              rows={2}
              value={activityForm.remarks}
              onChange={(e) => setActivityForm({ ...activityForm, remarks: e.target.value })}
              className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
            />
          </div>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Next Follow-up Date</label>
              <input
                type="date"
                value={activityForm.nextFollowUpDate}
                onChange={(e) => setActivityForm({ ...activityForm, nextFollowUpDate: e.target.value })}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Customer Notes</label>
              <input
                type="text"
                value={activityForm.customerNotes}
                onChange={(e) => setActivityForm({ ...activityForm, customerNotes: e.target.value })}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
          </div>

          <label className="flex items-center gap-2 text-xs font-medium text-slate-700">
            <input
              type="checkbox"
              checked={activityForm.createPtp}
              onChange={(e) => setActivityForm({ ...activityForm, createPtp: e.target.checked })}
            />
            Also create a Promise to Pay (PTP) record
          </label>

          {activityForm.createPtp && (
            <div className="grid grid-cols-1 gap-3 rounded-lg bg-slate-50 p-3 sm:grid-cols-2">
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Promised Amount (INR) *</label>
                <input
                  type="number"
                  required
                  min="1"
                  value={activityForm.promisedAmount}
                  onChange={(e) => setActivityForm({ ...activityForm, promisedAmount: e.target.value })}
                  className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Promise Date *</label>
                <input
                  type="date"
                  required
                  value={activityForm.promiseDate}
                  onChange={(e) => setActivityForm({ ...activityForm, promiseDate: e.target.value })}
                  className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
                />
              </div>
            </div>
          )}

          <div className="flex justify-end gap-2 border-t border-slate-100 pt-3">
            <button type="button" onClick={() => setActivityModal(false)} className="rounded-lg border border-slate-200 px-4 py-2 text-sm">
              Cancel
            </button>
            <button type="submit" disabled={submitting} className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700 disabled:opacity-50">
              {submitting ? 'Saving...' : 'Save Activity'}
            </button>
          </div>
        </form>
      </Modal>

      <Modal isOpen={ptpModal} onClose={() => setPtpModal(false)} title="Create Promise to Pay (PTP)">
        <form onSubmit={handlePtpSubmit} className="space-y-4">
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Promised Amount (INR) *</label>
              <input
                type="number"
                required
                min="1"
                value={ptpForm.promisedAmount}
                onChange={(e) => setPtpForm({ ...ptpForm, promisedAmount: e.target.value })}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Promise Date *</label>
              <input
                type="date"
                required
                value={ptpForm.promiseDate}
                onChange={(e) => setPtpForm({ ...ptpForm, promiseDate: e.target.value })}
                className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Remarks</label>
            <textarea
              rows={2}
              value={ptpForm.remarks}
              onChange={(e) => setPtpForm({ ...ptpForm, remarks: e.target.value })}
              className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end gap-2 border-t border-slate-100 pt-3">
            <button type="button" onClick={() => setPtpModal(false)} className="rounded-lg border border-slate-200 px-4 py-2 text-sm">
              Cancel
            </button>
            <button type="submit" disabled={submitting} className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white disabled:opacity-50">
              {submitting ? 'Saving...' : 'Create PTP'}
            </button>
          </div>
        </form>
      </Modal>

      <Modal isOpen={assignModal} onClose={() => setAssignModal(false)} title="Assign / Reassign Regional Head">
        <form
          onSubmit={async (e) => {
            e.preventDefault();
            if (!targetEmpId) return;
            setSubmitting(true);
            try {
              await assignCustomers({
                customerIds: [customer.id],
                employeeId: Number(targetEmpId),
                remarks: 'Regional Head reassigned from Customer Profile',
              });
              notify('Regional Head assignment updated.');
              setAssignModal(false);
              loadAll();
            } catch (err) {
              notify(extractApiError(err, 'Assignment failed.'), 'error');
            } finally {
              setSubmitting(false);
            }
          }}
          className="space-y-4"
        >
          <select
            required
            value={targetEmpId}
            onChange={(e) => setTargetEmpId(e.target.value)}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
          >
            <option value="">Select Regional Head...</option>
            {employees.map((rh) => (
              <option key={rh.id} value={rh.id}>
                {rh.fullName} ({(rh.assignedRegions || []).map((r) => r.name).join(', ') || 'No Regions'})
              </option>
            ))}
          </select>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setAssignModal(false)} className="rounded-lg border border-slate-200 px-4 py-2 text-sm">
              Cancel
            </button>
            <button type="submit" disabled={submitting} className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white disabled:opacity-50">
              {submitting ? 'Saving...' : 'Save Assignment'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
