import { useCallback, useEffect, useRef, useState } from 'react';
import { MailCheck, RefreshCw, CheckCircle2, XCircle, FileSpreadsheet, Settings2, Upload } from 'lucide-react';
import PageHeader from '../components/PageHeader';
import DataTable from '../components/DataTable';
import StatusBadge from '../components/StatusBadge';
import Modal from '../components/Modal';
import { useAppData } from '../context/AppDataContext';
import {
  approveEmailAttachment,
  extractApiError,
  fetchEmailAttachments,
  fetchEmailConfig,
  rejectEmailAttachment,
  stageEmailAttachment,
  syncOutlookInbox,
  updateEmailConfig,
} from '../services/api';
import { formatDateTime, formatFileSize } from '../utils/formatters';

export default function EmailAutomationPage() {
  const { currentUser, refreshVersion, triggerRefresh, notify } = useAppData();
  const stageFileRef = useRef(null);

  const [config, setConfig] = useState({
    provider: 'Microsoft Graph (Outlook)',
    mailbox: 'recovery-imports@finrecover.local',
    pollIntervalMinutes: 15,
    graphCredentialsConfigured: false,
    requireManualApproval: true,
  });
  const [attachments, setAttachments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [syncing, setSyncing] = useState(false);

  const [configOpen, setConfigOpen] = useState(false);
  const [configDraft, setConfigDraft] = useState(config);
  const [stageOpen, setStageOpen] = useState(false);
  const [stageForm, setStageForm] = useState({ senderEmail: 'npa-desk@bankpartner.example', subject: 'Monthly Bank Excel Feed', file: null });
  const [processingId, setProcessingId] = useState(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [cfg, list] = await Promise.all([fetchEmailConfig(), fetchEmailAttachments()]);
      if (cfg) setConfig(cfg);
      setAttachments(list || []);
    } catch (err) {
      notify(extractApiError(err, 'Failed to load email automation queue.'), 'error');
    } finally {
      setLoading(false);
    }
  }, [notify]);

  useEffect(() => {
    loadData();
  }, [loadData, currentUser.id, refreshVersion]);

  const handleSync = async () => {
    setSyncing(true);
    try {
      const res = await syncOutlookInbox();
      notify(res.message || 'Inbox sync finished.');
      loadData();
    } catch (err) {
      notify(extractApiError(err, 'Failed to sync Outlook inbox.'), 'error');
    } finally {
      setSyncing(false);
    }
  };

  const handleApprove = async (id, force = false) => {
    setProcessingId(id);
    try {
      const res = await approveEmailAttachment(id, force);
      const count = res?.importResult?.successfulRecords ?? 0;
      notify(`Approved & imported ${count} N1/N2/N3 records into MySQL.`);
      triggerRefresh();
      loadData();
    } catch (err) {
      if (err?.response?.status === 409) {
        if (window.confirm(`${err.response.data.message}\nImport this attachment again anyway?`)) {
          return handleApprove(id, true);
        }
      } else {
        notify(extractApiError(err, 'Approval import failed.'), 'error');
      }
    } finally {
      setProcessingId(null);
    }
  };

  const handleReject = async (id) => {
    setProcessingId(id);
    try {
      await rejectEmailAttachment(id);
      notify('Attachment rejected.');
      loadData();
    } catch (err) {
      notify(extractApiError(err, 'Failed to reject attachment.'), 'error');
    } finally {
      setProcessingId(null);
    }
  };

  const pendingCount = attachments.filter((e) => e.status === 'PENDING_APPROVAL').length;

  const columns = [
    { key: 'receivedAt', label: 'Received', render: (r) => formatDateTime(r.receivedAt) },
    {
      key: 'senderEmail',
      label: 'Sender & Subject',
      render: (r) => (
        <div>
          <p className="font-semibold text-slate-900">{r.subject}</p>
          <p className="text-xs text-slate-500">{r.senderEmail}</p>
        </div>
      ),
    },
    {
      key: 'attachmentName',
      label: 'Attachment',
      render: (r) => (
        <div className="flex items-center gap-1.5">
          <FileSpreadsheet className="h-4 w-4 text-emerald-600" />
          <div>
            <p className="font-medium text-slate-800">{r.attachmentName}</p>
            <p className="text-[11px] text-slate-500">{formatFileSize(r.attachmentSizeBytes)}</p>
          </div>
        </div>
      ),
    },
    {
      key: 'validationSummary',
      label: 'First cd_bucket Preview',
      render: (r) => (
        <div className="text-xs">
          <p className="font-semibold text-slate-900">
            Selected: {r.validationSummary?.selected ?? 0} / {r.validationSummary?.totalRows ?? 0}
          </p>
          <p className="text-slate-500">
            N1: {r.validationSummary?.n1 ?? 0} • N2: {r.validationSummary?.n2 ?? 0} • N3: {r.validationSummary?.n3 ?? 0}
          </p>
        </div>
      ),
    },
    { key: 'status', label: 'Approval Status', render: (r) => <StatusBadge status={r.status} /> },
    {
      key: 'reviewedBy',
      label: 'Reviewed By',
      render: (r) => (r.reviewedBy ? `${r.reviewedBy} (${formatDateTime(r.reviewedAt)})` : 'Awaiting Manual Review'),
    },
    {
      key: 'actions',
      label: 'Manual Approval',
      render: (r) =>
        r.status === 'PENDING_APPROVAL' ? (
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              disabled={processingId === r.id}
              onClick={() => handleApprove(r.id, false)}
              className="inline-flex items-center gap-1 rounded-md bg-emerald-600 px-2.5 py-1 text-xs font-medium text-white hover:bg-emerald-700 disabled:opacity-50"
            >
              <CheckCircle2 className="h-3.5 w-3.5" /> Approve &amp; Import
            </button>
            <button
              type="button"
              disabled={processingId === r.id}
              onClick={() => handleReject(r.id)}
              className="inline-flex items-center gap-1 rounded-md border border-rose-200 bg-rose-50 px-2.5 py-1 text-xs font-medium text-rose-700 hover:bg-rose-100 disabled:opacity-50"
            >
              <XCircle className="h-3.5 w-3.5" /> Reject
            </button>
          </div>
        ) : (
          <span className="text-xs text-slate-400">Processed</span>
        ),
    },
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        title="Email Automation (Outlook / Microsoft Graph)"
        subtitle="Validate incoming bank Excel attachments using first cd_bucket rules with manual approval before MySQL import"
        actions={
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => setStageOpen(true)}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              <Upload className="h-4 w-4" /> Stage Test Attachment
            </button>
            <button
              type="button"
              onClick={() => {
                setConfigDraft(config);
                setConfigOpen(true);
              }}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              <Settings2 className="h-4 w-4" /> Graph Config
            </button>
            <button
              type="button"
              disabled={syncing}
              onClick={handleSync}
              className="inline-flex items-center gap-1.5 rounded-lg bg-blue-600 px-3.5 py-2 text-sm font-medium text-white hover:bg-blue-700 disabled:opacity-50"
            >
              <RefreshCw className={`h-4 w-4 ${syncing ? 'animate-spin' : ''}`} /> Sync Outlook Inbox
            </button>
          </div>
        }
      />

      <div className="grid grid-cols-1 gap-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm sm:grid-cols-2 lg:grid-cols-4">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-blue-50 text-blue-600">
            <MailCheck className="h-5 w-5" />
          </div>
          <div>
            <p className="text-xs text-slate-500">Monitored Mailbox</p>
            <p className="text-sm font-semibold text-slate-900">{config.mailbox}</p>
          </div>
        </div>
        <div>
          <p className="text-xs text-slate-500">Graph API Credentials</p>
          <p className="text-sm font-semibold text-slate-900">
            {config.graphCredentialsConfigured ? 'Connected via Env Vars' : 'Not Configured (Staging Available)'}
          </p>
        </div>
        <div>
          <p className="text-xs text-slate-500">Approval Policy</p>
          <p className="text-sm font-semibold text-slate-900">
            {config.requireManualApproval ? 'Manual Approval Required' : 'Auto-Import Enabled'}
          </p>
        </div>
        <div>
          <p className="text-xs text-slate-500">Pending Approval Queue</p>
          <p className="text-sm font-semibold text-amber-700">{pendingCount} Attachment(s)</p>
        </div>
      </div>

      <DataTable
        columns={columns}
        rows={attachments}
        loading={loading}
        emptyMessage="No incoming bank email attachments staged yet. Sync Outlook or stage a test attachment."
      />

      <Modal isOpen={configOpen} onClose={() => setConfigOpen(false)} title="Microsoft Graph Outlook Settings">
        <form
          onSubmit={async (e) => {
            e.preventDefault();
            try {
              const updated = await updateEmailConfig(configDraft);
              setConfig(updated);
              setConfigOpen(false);
              notify('Outlook automation settings updated.');
            } catch (err) {
              notify(extractApiError(err, 'Failed to save config.'), 'error');
            }
          }}
          className="space-y-4"
        >
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Monitored Outlook Mailbox</label>
            <input
              type="email"
              required
              value={configDraft.mailbox}
              onChange={(e) => setConfigDraft({ ...configDraft, mailbox: e.target.value })}
              className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Poll Interval (Minutes)</label>
            <input
              type="number"
              min="5"
              max="120"
              value={configDraft.pollIntervalMinutes || 15}
              onChange={(e) => setConfigDraft({ ...configDraft, pollIntervalMinutes: Number(e.target.value) })}
              className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
            />
          </div>
          <label className="flex items-center gap-2 text-sm text-slate-700">
            <input
              type="checkbox"
              checked={Boolean(configDraft.requireManualApproval)}
              onChange={(e) => setConfigDraft({ ...configDraft, requireManualApproval: e.target.checked })}
            />
            Require manual approval before importing records into MySQL
          </label>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setConfigOpen(false)} className="rounded-lg border border-slate-200 px-4 py-2 text-sm">Cancel</button>
            <button type="submit" className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white">Save Config</button>
          </div>
        </form>
      </Modal>

      <Modal
        isOpen={stageOpen}
        onClose={() => setStageOpen(false)}
        title="Stage Email Attachment for Approval"
        subtitle="Validates an .xlsx/.csv attachment via Apache POI without importing until you click Approve."
      >
        <form
          onSubmit={async (e) => {
            e.preventDefault();
            if (!stageForm.file) return;
            try {
              await stageEmailAttachment(stageForm.file, stageForm.senderEmail, stageForm.subject);
              notify('Attachment staged and validated — awaiting manual approval.');
              setStageOpen(false);
              setStageForm({ senderEmail: 'npa-desk@bankpartner.example', subject: 'Monthly Bank Excel Feed', file: null });
              loadData();
            } catch (err) {
              notify(extractApiError(err, 'Failed to stage attachment.'), 'error');
            }
          }}
          className="space-y-4"
        >
          <input
            type="email"
            required
            placeholder="Sender Email"
            value={stageForm.senderEmail}
            onChange={(e) => setStageForm({ ...stageForm, senderEmail: e.target.value })}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
          />
          <input
            type="text"
            required
            placeholder="Email Subject"
            value={stageForm.subject}
            onChange={(e) => setStageForm({ ...stageForm, subject: e.target.value })}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
          />
          <input
            ref={stageFileRef}
            type="file"
            accept=".xlsx,.csv"
            required
            onChange={(e) => setStageForm({ ...stageForm, file: e.target.files?.[0] || null })}
            className="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm"
          />
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setStageOpen(false)} className="rounded-lg border border-slate-200 px-4 py-2 text-sm">Cancel</button>
            <button type="submit" className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white">Validate &amp; Stage</button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
