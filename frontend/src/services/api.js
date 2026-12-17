import axios from 'axios';

function normalizeApiBaseUrl(raw) {
  const trimmed = (raw || '').trim().replace(/\/+$/, '');
  if (!trimmed) return '/api';
  return trimmed.endsWith('/api') ? trimmed : `${trimmed}/api`;
}

const API_BASE_URL = normalizeApiBaseUrl(import.meta.env.VITE_API_BASE_URL);

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 120000,
});

export function extractApiError(err, fallback = 'Operation failed.') {
  if (err?.response?.data?.message) return err.response.data.message;
  if (typeof err?.response?.data === 'string' && err.response.data.trim()) return err.response.data;
  if (err?.message) return err.message;
  return fallback;
}

function triggerBlobDownload(blobData, headers, fallbackName) {
  const disposition = headers?.['content-disposition'];
  let fileName = fallbackName;
  if (disposition) {
    const match = disposition.match(/filename="?([^"]+)"?/);
    if (match && match[1]) {
      fileName = match[1];
    }
  }
  const url = window.URL.createObjectURL(new Blob([blobData]));
  const link = document.createElement('a');
  link.href = url;
  link.setAttribute('download', fileName);
  document.body.appendChild(link);
  link.click();
  link.remove();
  window.URL.revokeObjectURL(url);
}

// Health
export const fetchHealth = async () => (await apiClient.get('/health')).data;

// Regional Heads (non-login management records) & Regions
export const fetchRegionalHeads = async () => (await apiClient.get('/regional-heads')).data;
export const createRegionalHead = async (payload) => (await apiClient.post('/regional-heads', payload)).data;
export const updateRegionalHead = async (id, payload) => (await apiClient.put(`/regional-heads/${id}`, payload)).data;
export const updateRegionalHeadRegions = async (id, regionIds) =>
  (await apiClient.put(`/regional-heads/${id}/regions`, { regionIds })).data;
export const syncRegionalHeadAssignments = async (includeReassign = false) =>
  (await apiClient.post('/regional-heads/sync-assignments', null, { params: { includeReassign } })).data;

export const fetchRegions = async () => (await apiClient.get('/regions')).data;
export const createRegion = async (payload) => (await apiClient.post('/regions', payload)).data;
export const updateRegion = async (id, payload) => (await apiClient.put(`/regions/${id}`, payload)).data;
export const bulkAssignRegionHead = async (payload) => (await apiClient.put('/regions/assign-head', payload)).data;

// Head Dashboard (with optional date and regionId filters)
export const fetchDashboardStats = async (params = {}) => {
  const cleanParams = Object.fromEntries(
    Object.entries(params).filter(([, v]) => v !== '' && v !== null && v !== undefined)
  );
  return (await apiClient.get('/dashboard/stats', { params: cleanParams })).data;
};

// Customers & Regional Head Assignments
export const fetchCustomers = async (params = {}) => {
  const cleanParams = Object.fromEntries(
    Object.entries(params).filter(([, v]) => v !== '' && v !== null && v !== undefined)
  );
  return (await apiClient.get('/customers', { params: cleanParams })).data;
};

export const fetchCustomerFilters = async () => (await apiClient.get('/customers/filters')).data;
export const fetchCustomerById = async (id) => (await apiClient.get(`/customers/${id}`)).data;
export const fetchCustomerAssignments = async (id) => (await apiClient.get(`/customers/${id}/assignments`)).data;
export const fetchCustomerPayments = async (id) => (await apiClient.get(`/customers/${id}/payments`)).data;
export const assignCustomers = async (payload) => (await apiClient.post('/customers/assign', payload)).data;

export const downloadCustomersExcel = async (params = {}) => {
  const cleanParams = {};
  Object.entries(params).forEach(([key, value]) => {
    if (Array.isArray(value)) {
      if (value.length > 0) cleanParams[key] = value.join(',');
    } else if (value !== '' && value !== null && value !== undefined) {
      cleanParams[key] = value;
    }
  });
  const res = await apiClient.get('/customers/export', { params: cleanParams, responseType: 'blob' });
  triggerBlobDownload(res.data, res.headers, 'bank_customers_export.xlsx');
};

// Master Bank Excel Upload & History
export const uploadExcelFile = async (file, force = false, onUploadProgress) => {
  const formData = new FormData();
  formData.append('file', file);
  const res = await apiClient.post('/excel/upload', formData, {
    params: { force },
    headers: { 'Content-Type': 'multipart/form-data' },
    onUploadProgress,
  });
  return res.data;
};

export const fetchImportHistory = async () => (await apiClient.get('/excel/history')).data;

// Daily Recovery Update Excel Upload (Stage -> Review -> Approve)
export const stageDailyExcel = async (file, reportingDate, onUploadProgress) => {
  const formData = new FormData();
  formData.append('file', file);
  const params = {};
  if (reportingDate) params.reportingDate = reportingDate;
  const res = await apiClient.post('/daily-excel/stage', formData, {
    params,
    headers: { 'Content-Type': 'multipart/form-data' },
    onUploadProgress,
  });
  return res.data;
};
export const fetchDailyExcelBatches = async () => (await apiClient.get('/daily-excel/batches')).data;
export const fetchDailyExcelBatchById = async (id) => (await apiClient.get(`/daily-excel/${id}`)).data;
export const approveDailyExcelBatch = async (id) => (await apiClient.post(`/daily-excel/${id}/approve`)).data;
export const rejectDailyExcelBatch = async (id) => (await apiClient.post(`/daily-excel/${id}/reject`)).data;

// Payments Ledger
export const fetchPayments = async (params = {}) => {
  const cleanParams = Object.fromEntries(
    Object.entries(params).filter(([, v]) => v !== '' && v !== null && v !== undefined)
  );
  return (await apiClient.get('/payments', { params: cleanParams })).data;
};

// OCBC NPA Daily Performance Reports
export const uploadOcbcReport = async (file, { reportDate, state, bankReportName } = {}) => {
  const formData = new FormData();
  formData.append('file', file);
  const params = {};
  if (reportDate) params.reportDate = reportDate;
  if (state) params.state = state;
  if (bankReportName) params.bankReportName = bankReportName;
  return (
    await apiClient.post('/ocbc-reports/upload', formData, {
      params,
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  ).data;
};
export const fetchOcbcReports = async (params = {}) =>
  (await apiClient.get('/ocbc-reports', { params })).data;
export const fetchOcbcSummary = async (params = {}) => {
  const cleanParams = Object.fromEntries(
    Object.entries(params).filter(([, v]) => v !== '' && v !== null && v !== undefined)
  );
  return (await apiClient.get('/ocbc-reports/summary', { params: cleanParams })).data;
};
export const fetchOcbcReportById = async (id) => (await apiClient.get(`/ocbc-reports/${id}`)).data;
export const fetchOcbcVersions = async (reportDate) =>
  (await apiClient.get('/ocbc-reports/versions', { params: { reportDate } })).data;
export const compareOcbcDates = async (params = {}) => {
  const cleanParams = Object.fromEntries(
    Object.entries(params).filter(([, v]) => v !== '' && v !== null && v !== undefined)
  );
  return (await apiClient.get('/ocbc-reports/compare', { params: cleanParams })).data;
};
export const downloadOcbcReportExcel = async (id) => {
  const res = await apiClient.get(`/ocbc-reports/${id}/export`, { responseType: 'blob' });
  triggerBlobDownload(res.data, res.headers, `ocbc_npa_report_${id}.xlsx`);
};
export const fetchDailyTracker = async (params = {}) => {
  const cleanParams = Object.fromEntries(
    Object.entries(params).filter(([, v]) => v !== '' && v !== null && v !== undefined)
  );
  return (await apiClient.get('/ocbc-reports/daily-tracker', { params: cleanParams })).data;
};
export const downloadDailyTrackerExcel = async (params = {}) => {
  const cleanParams = Object.fromEntries(
    Object.entries(params).filter(([, v]) => v !== '' && v !== null && v !== undefined)
  );
  const res = await apiClient.get('/ocbc-reports/daily-tracker/export', { params: cleanParams, responseType: 'blob' });
  triggerBlobDownload(res.data, res.headers, 'daily_collection_tracker.xlsx');
};

// Daily Activities
export const fetchActivities = async (employeeId) =>
  (await apiClient.get('/activities', { params: employeeId ? { employeeId } : {} })).data;
export const fetchCustomerActivities = async (customerDbId) =>
  (await apiClient.get(`/customers/${customerDbId}/activities`)).data;
export const createActivityLog = async (customerDbId, payload) =>
  (await apiClient.post(`/customers/${customerDbId}/activities`, payload)).data;

// Follow-ups
export const fetchFollowUps = async () => (await apiClient.get('/followups')).data;

// PTP
export const fetchPtps = async (params = {}) => {
  const cleanParams = Object.fromEntries(
    Object.entries(params).filter(([, v]) => v !== '' && v !== null && v !== undefined)
  );
  return (await apiClient.get('/ptp', { params: cleanParams })).data;
};
export const createPtp = async (payload) => (await apiClient.post('/ptp', payload)).data;
export const updatePtpStatus = async (id, payload) => (await apiClient.put(`/ptp/${id}/status`, payload)).data;

// BPTP
export const fetchBptps = async (params = {}) => {
  const cleanParams = Object.fromEntries(
    Object.entries(params).filter(([, v]) => v !== '' && v !== null && v !== undefined)
  );
  return (await apiClient.get('/bptp', { params: cleanParams })).data;
};
export const createBptp = async (payload) => (await apiClient.post('/bptp', payload)).data;

// Reports
export const fetchReportPreview = async (params = {}) => {
  const cleanParams = Object.fromEntries(
    Object.entries(params).filter(([, v]) => v !== '' && v !== null && v !== undefined)
  );
  return (await apiClient.get('/reports/preview', { params: cleanParams })).data;
};

export const downloadReportExcel = async (params = {}) => {
  const cleanParams = Object.fromEntries(
    Object.entries(params).filter(([, v]) => v !== '' && v !== null && v !== undefined)
  );
  const res = await apiClient.get('/reports/export', { params: cleanParams, responseType: 'blob' });
  triggerBlobDownload(res.data, res.headers, `report_${cleanParams.type || 'export'}.xlsx`);
};

// Email Automation (Outlook / Microsoft Graph)
export const fetchEmailConfig = async () => (await apiClient.get('/email-automation/config')).data;
export const updateEmailConfig = async (payload) => (await apiClient.put('/email-automation/config', payload)).data;
export const fetchEmailAttachments = async () => (await apiClient.get('/email-automation/attachments')).data;
export const syncOutlookInbox = async () => (await apiClient.post('/email-automation/sync')).data;
export const stageEmailAttachment = async (file, senderEmail, subject) => {
  const formData = new FormData();
  formData.append('file', file);
  if (senderEmail) formData.append('senderEmail', senderEmail);
  if (subject) formData.append('subject', subject);
  return (
    await apiClient.post('/email-automation/stage', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  ).data;
};
export const approveEmailAttachment = async (id, force = false) =>
  (await apiClient.post(`/email-automation/${id}/approve`, null, { params: { force } })).data;
export const rejectEmailAttachment = async (id) =>
  (await apiClient.post(`/email-automation/${id}/reject`)).data;
