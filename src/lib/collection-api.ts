const API_BASE = process.env.NEXT_PUBLIC_API_BASE_URL || "/api/v1";

async function req<T>(path: string, token?: string | null, init?: RequestInit): Promise<T> {
  const headers: Record<string, string> = {
    ...(init?.headers as Record<string, string> | undefined),
  };
  if (init?.body && !headers["Content-Type"]) {
    headers["Content-Type"] = "application/json";
  }
  if (token) {
    headers["Authorization"] = `Bearer ${token}`;
  }
  const res = await fetch(`${API_BASE}${path}`, { ...init, headers });
  if (!res.ok) {
    let msg = `Request failed (${res.status})`;
    try {
      const data = await res.json();
      msg = data.message || data.error || msg;
    } catch {}
    throw new Error(msg);
  }
  return res.json() as Promise<T>;
}

export interface PublicCollectionProject {
  id: number;
  projectCode: string;
  name: string;
  description?: string;
  objective?: string;
  fundingTarget?: number;
  programmeCode: string;
}

export interface PublicQrResolution {
  valid: boolean;
  staffCode?: string;
  staffName?: string;
  designation?: string;
  projects?: PublicCollectionProject[];
  error?: string;
}

export async function resolveStaffQrToken(token: string): Promise<PublicQrResolution> {
  const res = await fetch(`${API_BASE}/public/collection/qr/${encodeURIComponent(token)}`);
  return res.json() as Promise<PublicQrResolution>;
}

export async function fetchPublicCollectionProjects(): Promise<PublicCollectionProject[]> {
  return req<PublicCollectionProject[]>("/public/collection/projects");
}

export async function staffLogin(username: string, password: string) {
  return req<{ accessToken: string; username: string; role: string; fullName: string }>(
    "/auth/login",
    null,
    {
      method: "POST",
      body: JSON.stringify({ username, password }),
    }
  );
}

export interface StaffDashboardData {
  profile: {
    id: number;
    staffCode: string;
    fullName: string;
    username: string;
    email: string;
    designation: string;
    branchName?: string;
    status: string;
  };
  qr: {
    active: boolean;
    publicToken?: string;
    donationUrl?: string;
    issuedAt?: string;
  };
  totals: {
    cashTodayTotal: number;
    cashMonthTotal: number;
    cashVerifiedTotal: number;
    cashPendingVerificationTotal: number;
    onlineVerifiedTotal: number;
    totalVerifiedCollected: number;
  };
  assignedProjects: Array<{
    id: number;
    projectCode: string;
    name: string;
    objective?: string;
    status: string;
    fundingTarget?: number;
    staffVerifiedTotal?: number;
    projectVerifiedTotal?: number;
  }>;
  cashCollections: Array<{
    id: number;
    collectionReference: string;
    projectCode: string;
    projectName: string;
    donorName: string;
    amount: number;
    collectionDate: string;
    status: string;
    receiptNumber?: string;
  }>;
  onlineAttributedDonations: Array<{
    donationReference: string;
    donorName: string;
    amount: number;
    status: string;
    paymentMethod?: string;
    projectCode?: string;
    projectName: string;
    createdAt: string;
  }>;
  directTransferClaims?: Array<{
    donationReference: string;
    donorName: string;
    amount: number;
    status: string;
    projectName: string;
    createdAt: string;
  }>;
  handovers: Array<{
    id: number;
    handoverReference: string;
    expectedAmount: number;
    receivedAmount?: number;
    discrepancyAmount?: number;
    status: string;
    submittedAt?: string;
  }>;
  expenseCategories?: Array<{ id: number; name: string; description?: string }>;
  expenses?: Array<Record<string, unknown>>;
  expenseSummary?: {
    totalSubmittedCount: number;
    pendingCount: number;
    approvedCount: number;
    rejectedCount: number;
    paidCount: number;
    totalSubmittedAmount: number;
    totalApprovedAmount: number;
    totalPaidAmount: number;
  };
  tasks?: Array<Record<string, unknown>>;
  notifications?: Array<Record<string, unknown>>;
  unreadNotificationCount?: number;
}

export const fetchStaffDashboard = (token: string) =>
  req<StaffDashboardData>("/staff/dashboard", token);

export async function fetchStaffQrBlob(token: string): Promise<Blob> {
  const res = await fetch(`${API_BASE}/staff/qr/image`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!res.ok) throw new Error("Unable to fetch QR image");
  return res.blob();
}

export const recordStaffCashCollection = (
  token: string,
  payload: {
    projectId: number;
    donorName: string;
    donorPhone?: string;
    donorEmail?: string;
    donorAddress?: string;
    amount: number;
    collectionDate?: string;
    notes?: string;
    submitImmediately?: boolean;
  }
) =>
  req<{ id: number; collectionReference: string; status: string; amount: number }>(
    "/staff/cash-collections",
    token,
    { method: "POST", body: JSON.stringify(payload) }
  );

export const submitStaffHandover = (token: string, cashCollectionIds: number[]) =>
  req<{ id: number; handoverReference: string; expectedAmount: number; status: string }>(
    "/staff/handovers",
    token,
    { method: "POST", body: JSON.stringify({ cashCollectionIds }) }
  );

export const adminCollectionSummary = (token: string) =>
  req<Record<string, number>>("/admin/collection/summary", token);

export const adminListStaff = (token: string) =>
  req<Array<Record<string, unknown>>>("/admin/collection/staff", token);

export const adminRegisterStaff = (token: string, payload: Record<string, unknown>) =>
  req<Record<string, unknown>>("/admin/collection/staff", token, {
    method: "POST",
    body: JSON.stringify(payload),
  });

export const adminUpdateStaffStatus = (token: string, id: number, status: string) =>
  req<Record<string, unknown>>(`/admin/collection/staff/${id}/status`, token, {
    method: "PATCH",
    body: JSON.stringify({ status }),
  });

export const adminRegenerateQr = (token: string, id: number, reason?: string) =>
  req<{ publicToken: string; donationUrl: string }>(
    `/admin/collection/staff/${id}/qr/regenerate`,
    token,
    { method: "POST", body: JSON.stringify({ reason: reason || "Admin regenerated" }) }
  );

export const adminRevokeQr = (token: string, id: number, reason?: string) =>
  req<{ status: string }>(
    `/admin/collection/staff/${id}/qr/revoke`,
    token,
    { method: "POST", body: JSON.stringify({ reason: reason || "Admin revoked" }) }
  );

export const adminListProjects = (token: string) =>
  req<Array<Record<string, unknown>>>("/admin/collection/projects", token);

export const adminCreateProject = (token: string, payload: Record<string, unknown>) =>
  req<Record<string, unknown>>("/admin/collection/projects", token, {
    method: "POST",
    body: JSON.stringify(payload),
  });

export const adminAssignStaff = (token: string, projectId: number, staffId: number) =>
  req<Record<string, unknown>>(`/admin/collection/projects/${projectId}/assign`, token, {
    method: "POST",
    body: JSON.stringify({ staffId }),
  });

export const adminUnassignStaff = (token: string, projectId: number, staffId: number) =>
  req<Record<string, unknown>>(`/admin/collection/projects/${projectId}/unassign`, token, {
    method: "POST",
    body: JSON.stringify({ staffId }),
  });

export const adminListAssignments = (token: string) =>
  req<Array<Record<string, unknown>>>("/admin/collection/assignments", token);

export const adminGetProjectDetails = (token: string, id: number) =>
  req<Record<string, unknown>>(`/admin/collection/projects/${id}`, token);

export const adminUpdateProject = (token: string, id: number, payload: Record<string, unknown>) =>
  req<Record<string, unknown>>(`/admin/collection/projects/${id}`, token, {
    method: "PUT",
    body: JSON.stringify(payload),
  });

export const adminUpdateProjectStatus = (token: string, id: number, status: string) =>
  req<Record<string, unknown>>(`/admin/collection/projects/${id}/status`, token, {
    method: "PATCH",
    body: JSON.stringify({ status }),
  });

export async function adminFetchStaffQrBlob(token: string, staffId: number): Promise<Blob> {
  const res = await fetch(`${API_BASE}/admin/collection/staff/${staffId}/qr/image`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!res.ok) throw new Error("Failed to load staff QR image");
  return res.blob();
}

export const adminStaffReports = (token: string) =>
  req<Array<Record<string, unknown>>>("/admin/collection/reports/staff", token);

export const adminListCashCollections = (token: string) =>
  req<Array<Record<string, unknown>>>("/admin/collection/cash-collections", token);

export const adminVerifyCash = (token: string, id: number, approved: boolean, reason?: string) =>
  req<Record<string, unknown>>(`/admin/collection/cash-collections/${id}/verify`, token, {
    method: "POST",
    body: JSON.stringify({ approved, reason }),
  });

export const adminListHandovers = (token: string) =>
  req<Array<Record<string, unknown>>>("/admin/collection/handovers", token);

export const adminReceiveHandover = (
  token: string,
  id: number,
  receivedAmount: number,
  notes?: string
) =>
  req<Record<string, unknown>>(`/admin/collection/handovers/${id}/receive`, token, {
    method: "POST",
    body: JSON.stringify({ receivedAmount, notes }),
  });

export const adminListExpenses = (token: string) =>
  req<Array<Record<string, unknown>>>("/admin/collection/expenses", token);

export const adminSubmitExpense = (token: string, payload: Record<string, unknown>) =>
  req<Record<string, unknown>>("/admin/collection/expenses", token, {
    method: "POST",
    body: JSON.stringify(payload),
  });

export const adminDecideExpense = (
  token: string,
  id: number,
  approved: boolean,
  paymentReference?: string,
  rejectionReason?: string
) =>
  req<Record<string, unknown>>(`/admin/collection/expenses/${id}/decision`, token, {
    method: "POST",
    body: JSON.stringify({ approved, paymentReference, rejectionReason }),
  });

export const adminListDeposits = (token: string) =>
  req<Array<Record<string, unknown>>>("/admin/collection/deposits", token);

export const adminRecordDeposit = (token: string, payload: Record<string, unknown>) =>
  req<Record<string, unknown>>("/admin/collection/deposits", token, {
    method: "POST",
    body: JSON.stringify(payload),
  });

export const adminReconcileDeposit = (token: string, id: number) =>
  req<Record<string, unknown>>(`/admin/collection/deposits/${id}/reconcile`, token, {
    method: "POST",
  });

export interface LedgerFilterParams {
  projectCode?: string;
  staffCode?: string;
  eventType?: string;
  donationReference?: string;
  dateFrom?: string;
  dateTo?: string;
}

function buildLedgerQuery(params?: LedgerFilterParams): string {
  if (!params) return "";
  const sp = new URLSearchParams();
  if (params.projectCode) sp.set("projectCode", params.projectCode);
  if (params.staffCode) sp.set("staffCode", params.staffCode);
  if (params.eventType) sp.set("eventType", params.eventType);
  if (params.donationReference) sp.set("donationReference", params.donationReference);
  if (params.dateFrom) sp.set("dateFrom", params.dateFrom);
  if (params.dateTo) sp.set("dateTo", params.dateTo);
  const q = sp.toString();
  return q ? `?${q}` : "";
}

export const adminListLedger = (token: string, params?: LedgerFilterParams) =>
  req<Array<Record<string, unknown>>>(`/admin/collection/ledger${buildLedgerQuery(params)}`, token);

export async function downloadLedgerCsv(token: string, params?: LedgerFilterParams): Promise<string> {
  const res = await fetch(`${API_BASE}/admin/collection/reports/ledger.csv${buildLedgerQuery(params)}`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!res.ok) throw new Error("Unable to export CSV ledger");
  return res.text();
}

export interface PaymentIntelligenceFilterParams {
  donationReference?: string;
  payerUpiId?: string;
  staffCode?: string;
  projectCode?: string;
  status?: string;
  dateFrom?: string;
  dateTo?: string;
}

function buildPaymentIntelligenceQuery(params?: PaymentIntelligenceFilterParams): string {
  if (!params) return "";
  const sp = new URLSearchParams();
  if (params.donationReference) sp.set("donationReference", params.donationReference);
  if (params.payerUpiId) sp.set("payerUpiId", params.payerUpiId);
  if (params.staffCode) sp.set("staffCode", params.staffCode);
  if (params.projectCode) sp.set("projectCode", params.projectCode);
  if (params.status) sp.set("status", params.status);
  if (params.dateFrom) sp.set("dateFrom", params.dateFrom);
  if (params.dateTo) sp.set("dateTo", params.dateTo);
  const q = sp.toString();
  return q ? `?${q}` : "";
}

export const adminListPaymentIntelligence = (token: string, params?: PaymentIntelligenceFilterParams) =>
  req<Array<Record<string, unknown>>>(`/admin/collection/payment-intelligence${buildPaymentIntelligenceQuery(params)}`, token);

export const adminGetPaymentDetail = (token: string, donationReference: string) =>
  req<Record<string, unknown>>(`/admin/collection/payment-intelligence/${encodeURIComponent(donationReference)}`, token);

export async function downloadPaymentIntelligenceCsv(token: string, params?: PaymentIntelligenceFilterParams): Promise<string> {
  const res = await fetch(`${API_BASE}/admin/collection/reports/payment-intelligence.csv${buildPaymentIntelligenceQuery(params)}`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!res.ok) throw new Error("Unable to export Payment Intelligence CSV");
  return res.text();
}

export const adminReconciliationDryRun = (token: string) =>
  req<Record<string, unknown>>("/admin/collection/reconciliation/dry-run", token);

export const adminReconciliationExecute = (
  token: string,
  payload: { createMissingLedgerEntries: boolean; items: Array<Record<string, unknown>> }
) =>
  req<Record<string, unknown>>("/admin/collection/reconciliation/execute", token, {
    method: "POST",
    body: JSON.stringify(payload),
  });

export interface StaffExpensePayload {
  projectId: number;
  title?: string;
  category: string;
  description: string;
  amount: number;
  expenseDate?: string;
  vendorName?: string;
  paymentMode?: string;
  transactionReference?: string;
  notes?: string;
  submitImmediately?: boolean;
}

export const staffSubmitExpense = (token: string, payload: StaffExpensePayload) =>
  req<{ id: number; expenseReference: string; status: string; amount: number }>("/staff/expenses", token, {
    method: "POST",
    body: JSON.stringify(payload),
  });

export const staffUpdateExpense = (token: string, id: number, payload: StaffExpensePayload) =>
  req<{ id: number; expenseReference: string; status: string }>(`/staff/expenses/${id}`, token, {
    method: "PUT",
    body: JSON.stringify(payload),
  });

export async function staffUploadExpenseAttachment(token: string, expenseId: number, file: File) {
  const fd = new FormData();
  fd.append("file", file);
  const res = await fetch(`${API_BASE}/staff/expenses/${expenseId}/attachments`, {
    method: "POST",
    headers: { Authorization: `Bearer ${token}` },
    body: fd,
  });
  if (!res.ok) {
    let msg = `Upload failed (${res.status})`;
    try { const d = await res.json(); msg = d.message || d.error || msg; } catch {}
    throw new Error(msg);
  }
  return res.json() as Promise<{ id: number; originalFilename: string; contentType: string; fileSize: number }>;
}

export async function downloadAttachmentBlob(token: string, path: string): Promise<Blob> {
  const res = await fetch(`${API_BASE}${path}`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!res.ok) throw new Error("Unable to download attachment");
  return res.blob();
}

export const staffUpdateTask = (token: string, taskId: number, payload: { status: string; completionNotes?: string; evidenceDocRef?: string }) =>
  req<{ id: number; taskReference: string; status: string }>(`/staff/tasks/${taskId}`, token, {
    method: "PATCH",
    body: JSON.stringify(payload),
  });

export const staffMarkNotificationRead = (token: string, id: number) =>
  req<{ id: number; read: boolean }>(`/staff/notifications/${id}/read`, token, { method: "POST" });

export const staffMarkAllNotificationsRead = (token: string) =>
  req<{ status: string }>("/staff/notifications/read-all", token, { method: "POST" });

export const adminGetStaffDetails = (token: string, staffId: number) =>
  req<Record<string, unknown>>(`/admin/collection/staff/${staffId}`, token);

export const adminUpdateStaffProfile = (
  token: string,
  staffId: number,
  payload: {
    fullName?: string;
    email?: string;
    phone?: string;
    designationId?: number | null;
    designation?: string;
    branchName?: string;
    joiningDate?: string | null;
    reason?: string;
  }
) =>
  req<Record<string, unknown>>(`/admin/collection/staff/${staffId}`, token, {
    method: "PUT",
    body: JSON.stringify(payload),
  });

export const adminListDesignations = (token: string) =>
  req<Array<Record<string, unknown>>>("/admin/collection/designations", token);

export const adminCreateDesignation = (token: string, payload: { name: string; description?: string }) =>
  req<Record<string, unknown>>("/admin/collection/designations", token, {
    method: "POST",
    body: JSON.stringify(payload),
  });

export const adminUpdateDesignation = (token: string, id: number, payload: { name: string; description?: string; active?: boolean }) =>
  req<Record<string, unknown>>(`/admin/collection/designations/${id}`, token, {
    method: "PUT",
    body: JSON.stringify(payload),
  });

export const adminClarifyExpense = (token: string, id: number, clarificationNotes: string) =>
  req<{ id: number; status: string }>(`/admin/collection/expenses/${id}/clarify`, token, {
    method: "POST",
    body: JSON.stringify({ clarificationNotes }),
  });

export const adminPayExpense = (token: string, id: number, paymentReference: string) =>
  req<{ id: number; status: string; paymentReference: string }>(`/admin/collection/expenses/${id}/pay`, token, {
    method: "POST",
    body: JSON.stringify({ paymentReference }),
  });

export const adminListExpenseCategories = (token: string) =>
  req<Array<{ id: number; name: string; description?: string; active: boolean }>>("/admin/collection/expense-categories", token);

export const adminCreateExpenseCategory = (token: string, payload: { name: string; description?: string }) =>
  req<Record<string, unknown>>("/admin/collection/expense-categories", token, {
    method: "POST",
    body: JSON.stringify(payload),
  });

export const adminListTasks = (token: string) =>
  req<Array<Record<string, unknown>>>("/admin/collection/tasks", token);

export const adminCreateTask = (
  token: string,
  payload: { projectId: number; staffId: number; title: string; description?: string; priority?: string; startDate?: string; dueDate?: string }
) =>
  req<{ id: number; taskReference: string; status: string }>("/admin/collection/tasks", token, {
    method: "POST",
    body: JSON.stringify(payload),
  });

export const adminUpdateTask = (
  token: string,
  id: number,
  payload: { status?: string; priority?: string; dueDate?: string; notes?: string }
) =>
  req<{ id: number; taskReference: string; status: string; priority: string }>(`/admin/collection/tasks/${id}`, token, {
    method: "PATCH",
    body: JSON.stringify(payload),
  });

export const adminGetNotifications = (token: string) =>
  req<{ unreadCount: number; items: Array<Record<string, unknown>> }>("/admin/collection/notifications", token);

export const adminMarkNotificationRead = (token: string, id: number) =>
  req<{ id: number; read: boolean }>(`/admin/collection/notifications/${id}/read`, token, { method: "POST" });

export const adminMarkAllNotificationsRead = (token: string) =>
  req<{ status: string }>("/admin/collection/notifications/read-all", token, { method: "POST" });
