"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import { useAdminAuth } from "@/context/AdminAuthContext";
import { Container } from "@/components/ui/Container";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { Badge } from "@/components/ui/Badge";
import { Input } from "@/components/ui/Input";
import {
  adminCollectionSummary,
  adminListStaff,
  adminRegisterStaff,
  adminUpdateStaffStatus,
  adminRegenerateQr,
  adminFetchStaffQrBlob,
  adminStaffReports,
  adminListProjects,
  adminCreateProject,
  adminUpdateProject,
  adminUpdateProjectStatus,
  adminGetProjectDetails,
  adminAssignStaff,
  adminUnassignStaff,
  adminListAssignments,
  adminListCashCollections,
  adminVerifyCash,
  adminListHandovers,
  adminReceiveHandover,
  adminListExpenses,
  adminSubmitExpense,
  adminDecideExpense,
  adminListDeposits,
  adminRecordDeposit,
  adminReconcileDeposit,
  adminListLedger,
  downloadLedgerCsv,
  adminGetStaffDetails,
  adminUpdateStaffProfile,
  adminListDesignations,
  adminCreateDesignation,
  adminUpdateDesignation,
  adminClarifyExpense,
  adminPayExpense,
  downloadAttachmentBlob,
  adminListTasks,
  adminCreateTask,
  adminUpdateTask,
  adminGetNotifications,
  adminMarkNotificationRead,
  adminMarkAllNotificationsRead,
  adminListPaymentIntelligence,
  adminGetPaymentDetail,
  downloadPaymentIntelligenceCsv,
  type LedgerFilterParams,
  type PaymentIntelligenceFilterParams,
} from "@/lib/collection-api";
import { ArrowLeft, Download, CheckCircle2, QrCode, Copy, Printer, Edit3, Eye, X, Bell, ClipboardList, Briefcase } from "lucide-react";

type Tab = "overview" | "payments" | "staff" | "projects" | "cash" | "expenses" | "tasks";

const PROJECT_STATUSES = ["DRAFT", "PENDING_APPROVAL", "ACTIVE", "PAUSED", "CLOSED", "ARCHIVED"];

export default function AdminCollectionPage() {
  const { token, isAuthenticated, isLoading } = useAdminAuth();
  const [tab, setTab] = useState<Tab>("overview");
  const [summary, setSummary] = useState<Record<string, number>>({});
  const [staff, setStaff] = useState<Array<Record<string, unknown>>>([]);
  const [staffReports, setStaffReports] = useState<Array<Record<string, unknown>>>([]);
  const [projects, setProjects] = useState<Array<Record<string, unknown>>>([]);
  const [assignments, setAssignments] = useState<Array<Record<string, unknown>>>([]);
  const [cashList, setCashList] = useState<Array<Record<string, unknown>>>([]);
  const [handovers, setHandovers] = useState<Array<Record<string, unknown>>>([]);
  const [expenses, setExpenses] = useState<Array<Record<string, unknown>>>([]);
  const [deposits, setDeposits] = useState<Array<Record<string, unknown>>>([]);
  const [ledger, setLedger] = useState<Array<Record<string, unknown>>>([]);
  const [designations, setDesignations] = useState<Array<Record<string, unknown>>>([]);
  const [tasks, setTasks] = useState<Array<Record<string, unknown>>>([]);
  const [notifications, setNotifications] = useState<{ unreadCount: number; items: Array<Record<string, unknown>> }>({ unreadCount: 0, items: [] });
  const [showNotifications, setShowNotifications] = useState(false);
  const [msg, setMsg] = useState<string | null>(null);
  const [err, setErr] = useState<string | null>(null);
  const [assigning, setAssigning] = useState(false);

  // Forms
  const [newStaff, setNewStaff] = useState({ username: "", email: "", password: "", fullName: "", designation: "Field Coordinator", branchName: "Balangir" });
  const [newProject, setNewProject] = useState({ name: "", description: "", objective: "", fundingTarget: "", programmeCode: "EDUCATION_LEARNING" });
  const [assignProjId, setAssignProjId] = useState("");
  const [assignStaffId, setAssignStaffId] = useState("");
  const [expForm, setExpForm] = useState({ projectId: "", category: "Field operations", description: "", amount: "" });
  const [depForm, setDepForm] = useState({ amount: "", bankAccountLabel: "SBI Balangir Main", bankReference: "" });
  const [desigForm, setDesigForm] = useState({ name: "", description: "" });
  const [taskForm, setTaskForm] = useState({ projectId: "", staffId: "", title: "", description: "", priority: "MEDIUM", dueDate: "" });

  // Filters & Modals
  const [projectSearch, setProjectSearch] = useState("");
  const [projectStatusFilter, setProjectStatusFilter] = useState("ALL");
  const [expenseFilter, setExpenseFilter] = useState("ALL");
  const [expenseSearch, setExpenseSearch] = useState("");
  const [ledgerFilters, setLedgerFilters] = useState<LedgerFilterParams>({});
  const [qrModal, setQrModal] = useState<{ staff: Record<string, unknown>; imgUrl: string } | null>(null);
  const [editProject, setEditProject] = useState<Record<string, unknown> | null>(null);
  const [projectDetails, setProjectDetails] = useState<Record<string, unknown> | null>(null);
  const [staffModal, setStaffModal] = useState<Record<string, unknown> | null>(null);
  const [staffEditForm, setStaffEditForm] = useState({ fullName: "", email: "", phone: "", designationId: "", branchName: "", reason: "" });
  const [expenseDetails, setExpenseDetails] = useState<Record<string, unknown> | null>(null);
  const [paymentRows, setPaymentRows] = useState<Array<Record<string, unknown>>>([]);
  const [paymentFilters, setPaymentFilters] = useState<PaymentIntelligenceFilterParams>({});
  const [paymentDetail, setPaymentDetail] = useState<Record<string, unknown> | null>(null);

  const refreshSummary = async (jwt: string) => setSummary(await adminCollectionSummary(jwt));
  const refreshStaff = async (jwt: string) => setStaff(await adminListStaff(jwt));
  const refreshStaffReports = async (jwt: string) => setStaffReports(await adminStaffReports(jwt));
  const refreshProjects = async (jwt: string) => setProjects(await adminListProjects(jwt));
  const refreshAssignments = async (jwt: string) => setAssignments(await adminListAssignments(jwt));
  const refreshCash = async (jwt: string) => {
    const [cc, hnd] = await Promise.all([adminListCashCollections(jwt), adminListHandovers(jwt)]);
    setCashList(cc);
    setHandovers(hnd);
  };
  const refreshExpenses = async (jwt: string) => setExpenses(await adminListExpenses(jwt));
  const refreshDeposits = async (jwt: string) => setDeposits(await adminListDeposits(jwt));
  const refreshLedger = async (jwt: string, lFilters: LedgerFilterParams = ledgerFilters) => setLedger(await adminListLedger(jwt, lFilters));
  const refreshDesignations = async (jwt: string) => setDesignations(await adminListDesignations(jwt));
  const refreshTasks = async (jwt: string) => setTasks(await adminListTasks(jwt));
  const refreshNotifications = async (jwt: string) => setNotifications(await adminGetNotifications(jwt));
  const refreshPayments = async (jwt: string, pFilters: PaymentIntelligenceFilterParams = paymentFilters) =>
    setPaymentRows(await adminListPaymentIntelligence(jwt, pFilters));

  const refreshAll = async (jwt: string, lFilters: LedgerFilterParams = ledgerFilters) => {
    const results = await Promise.allSettled([
      refreshSummary(jwt),
      refreshStaff(jwt),
      refreshStaffReports(jwt),
      refreshProjects(jwt),
      refreshAssignments(jwt),
      refreshCash(jwt),
      refreshExpenses(jwt),
      refreshDeposits(jwt),
      refreshLedger(jwt, lFilters),
      refreshDesignations(jwt),
      refreshTasks(jwt),
      refreshNotifications(jwt),
    ]);
    const failures = results.filter((r): r is PromiseRejectedResult => r.status === "rejected");
    if (failures.length > 0) {
      setErr(failures[0].reason instanceof Error ? failures[0].reason.message : "Some dashboard sections could not be loaded.");
    }
  };

  useEffect(() => {
    if (!token) return;
    let active = true;
    Promise.allSettled([
      adminCollectionSummary(token).then((v) => { if (active) setSummary(v); }),
      adminListStaff(token).then((v) => { if (active) setStaff(v); }),
      adminStaffReports(token).then((v) => { if (active) setStaffReports(v); }),
      adminListProjects(token).then((v) => { if (active) setProjects(v); }),
      adminListAssignments(token).then((v) => { if (active) setAssignments(v); }),
      adminListCashCollections(token).then((v) => { if (active) setCashList(v); }),
      adminListHandovers(token).then((v) => { if (active) setHandovers(v); }),
      adminListExpenses(token).then((v) => { if (active) setExpenses(v); }),
      adminListDeposits(token).then((v) => { if (active) setDeposits(v); }),
      adminListLedger(token).then((v) => { if (active) setLedger(v); }),
      adminListDesignations(token).then((v) => { if (active) setDesignations(v); }),
      adminListTasks(token).then((v) => { if (active) setTasks(v); }),
      adminGetNotifications(token).then((v) => { if (active) setNotifications(v); }),
      adminListPaymentIntelligence(token).then((v) => { if (active) setPaymentRows(v); }),
    ]).then((results) => {
      if (!active) return;
      const firstErr = results.find((r): r is PromiseRejectedResult => r.status === "rejected");
      if (firstErr) {
        setErr(firstErr.reason instanceof Error ? firstErr.reason.message : "Some sections failed to load.");
      }
    });
    return () => {
      active = false;
    };
  }, [token]);

  if (isLoading) return <div className="p-10 text-center text-sm">Loading...</div>;
  if (!isAuthenticated || !token) {
    return (
      <div className="p-10 text-center space-y-4">
        <p className="text-sm text-ink">Admin authentication required.</p>
        <Link href="/admin/login">
          <Button variant="primary">Go to Admin Login</Button>
        </Link>
      </div>
    );
  }

  const handleExportCsv = async () => {
    const csv = await downloadLedgerCsv(token, ledgerFilters);
    const blob = new Blob([csv], { type: "text/csv" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = "mect-financial-ledger.csv";
    a.click();
  };

  const openQrModal = async (s: Record<string, unknown>) => {
    try {
      setErr(null);
      const blob = await adminFetchStaffQrBlob(token, Number(s.id));
      const imgUrl = URL.createObjectURL(blob);
      setQrModal({ staff: s, imgUrl });
    } catch (ex) {
      setErr(ex instanceof Error ? ex.message : "Unable to load QR preview");
    }
  };

  const filteredProjects = projects.filter((p) => {
    const matchesStatus = projectStatusFilter === "ALL" || String(p.status) === projectStatusFilter;
    const q = projectSearch.trim().toLowerCase();
    const matchesQuery =
      !q ||
      String(p.projectCode || "").toLowerCase().includes(q) ||
      String(p.name || "").toLowerCase().includes(q) ||
      String(p.objective || "").toLowerCase().includes(q);
    return matchesStatus && matchesQuery;
  });

  return (
    <div className="min-h-screen bg-cream py-8">
      <Container size="default" className="space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-border-warm pb-4">
          <div className="space-y-1">
            <Link href="/admin" className="inline-flex items-center gap-1 text-xs text-forest hover:underline">
              <ArrowLeft className="w-3.5 h-3.5" /> Back to Admin Hub
            </Link>
            <h1 className="font-serif text-2xl sm:text-3xl font-bold text-forest">
              Staff Collection, Projects &amp; Financial Accountability
            </h1>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <Button variant="outline" size="sm" onClick={() => setShowNotifications((v) => !v)} className="gap-1.5">
              <Bell className="w-4 h-4" />
              <span>Notifications ({notifications.unreadCount})</span>
            </Button>
            <Button variant="outline" size="sm" onClick={handleExportCsv} className="gap-1.5">
              <Download className="w-4 h-4" /> Export Ledger CSV
            </Button>
          </div>
        </div>

        {showNotifications && (
          <Card className="p-4 bg-white border-forest/30 space-y-2">
            <div className="flex items-center justify-between">
              <h3 className="font-serif text-sm font-bold text-forest">Workforce Notifications</h3>
              <Button size="sm" variant="outline" onClick={async () => { await adminMarkAllNotificationsRead(token); await refreshNotifications(token); }}>
                Mark All Read
              </Button>
            </div>
            {notifications.items.length === 0 ? (
              <p className="text-xs text-ink-muted">No notifications yet.</p>
            ) : (
              <div className="space-y-1.5 max-h-56 overflow-y-auto">
                {notifications.items.slice(0, 12).map((n) => (
                  <div key={String(n.id)} className={`p-2 rounded-xs border text-xs flex justify-between items-start gap-2 ${n.read ? "bg-cream/30 border-border-warm/50" : "bg-emerald-50/60 border-emerald-200"}`}>
                    <div>
                      <p className="font-semibold text-forest">{String(n.title)}</p>
                      <p className="text-ink-muted">{String(n.message)}</p>
                    </div>
                    {!n.read && (
                      <Button size="sm" variant="outline" onClick={async () => { await adminMarkNotificationRead(token, Number(n.id)); await refreshNotifications(token); }}>Read</Button>
                    )}
                  </div>
                ))}
              </div>
            )}
          </Card>
        )}

        {err && <div role="alert" className="p-3 bg-red-50 border border-red-200 text-xs text-red-700 rounded-xs">{err}</div>}
        {msg && (
          <div className="p-3 bg-emerald-50 border border-emerald-200 text-xs text-emerald-800 rounded-xs flex items-center gap-2">
            <CheckCircle2 className="w-4 h-4" /> {msg}
          </div>
        )}

        <div className="flex flex-wrap gap-2 border-b border-border-warm pb-3">
          {(["overview", "payments", "staff", "projects", "cash", "expenses", "tasks"] as Tab[]).map((t) => (
            <Button key={t} variant={tab === t ? "primary" : "outline"} size="sm" onClick={() => setTab(t)}>
              {t === "overview" ? "Overview & Ledger" : t === "payments" ? "Payment Intelligence" : t === "staff" ? "Staff & QR" : t === "projects" ? "Projects & Assignments" : t === "cash" ? "Cash & Handovers" : t === "expenses" ? "Expenses & Deposits" : "Tasks & Work"}
            </Button>
          ))}
        </div>

        {tab === "overview" && (
          <div className="space-y-6">
            <div className="grid grid-cols-2 md:grid-cols-4 lg:grid-cols-5 gap-3">
              <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Total Verified Donations</span><strong className="text-lg font-serif text-forest">₹{Number(summary.totalVerifiedDonations || 0).toLocaleString("en-IN")}</strong></Card>
              <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Online Verified</span><strong className="text-lg font-serif text-forest">₹{Number(summary.onlineVerifiedTotal || 0).toLocaleString("en-IN")}</strong></Card>
              <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Cash Verified</span><strong className="text-lg font-serif text-forest">₹{Number(summary.cashVerifiedTotal || 0).toLocaleString("en-IN")}</strong></Card>
              <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Pending Online Claims</span><strong className="text-lg font-serif text-amber-700">₹{Number(summary.pendingOnlineClaimsTotal || 0).toLocaleString("en-IN")}</strong></Card>
              <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Pending Cash / Handover</span><strong className="text-lg font-serif text-amber-700">₹{Number(summary.cashRecordedPendingTotal || 0).toLocaleString("en-IN")}</strong></Card>
              <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Bank Deposits</span><strong className="text-lg font-serif text-forest">₹{Number(summary.cashBankDepositedTotal || 0).toLocaleString("en-IN")}</strong></Card>
              <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Reconciled Deposits</span><strong className="text-lg font-serif text-forest">₹{Number(summary.cashBankReconciledTotal || 0).toLocaleString("en-IN")}</strong></Card>
              <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Approved Expenses</span><strong className="text-lg font-serif text-ink">₹{Number(summary.approvedExpensesTotal || 0).toLocaleString("en-IN")}</strong></Card>
              <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Refunds</span><strong className="text-lg font-serif text-red-700">₹{Number(summary.refundsTotal || 0).toLocaleString("en-IN")}</strong></Card>
              <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Available Net Balance</span><strong className="text-lg font-serif text-terracotta-dark">₹{Number(summary.availableNetBalance || 0).toLocaleString("en-IN")}</strong></Card>
            </div>

            <Card className="p-5 bg-white space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <h2 className="font-serif text-lg font-bold text-forest">Immutable Financial Ledger</h2>
                <div className="flex flex-wrap gap-2 items-center w-full lg:w-auto">
                  <Input
                    placeholder="Project Code"
                    value={ledgerFilters.projectCode || ""}
                    onChange={(e) => setLedgerFilters({ ...ledgerFilters, projectCode: e.target.value })}
                    className="w-full sm:w-36 h-8 text-xs"
                  />
                  <Input
                    placeholder="Staff Code"
                    value={ledgerFilters.staffCode || ""}
                    onChange={(e) => setLedgerFilters({ ...ledgerFilters, staffCode: e.target.value })}
                    className="w-full sm:w-32 h-8 text-xs"
                  />
                  <Input
                    placeholder="Event Type"
                    value={ledgerFilters.eventType || ""}
                    onChange={(e) => setLedgerFilters({ ...ledgerFilters, eventType: e.target.value })}
                    className="w-full sm:w-40 h-8 text-xs"
                  />
                  <Input
                    placeholder="Donation Ref"
                    value={ledgerFilters.donationReference || ""}
                    onChange={(e) => setLedgerFilters({ ...ledgerFilters, donationReference: e.target.value })}
                    className="w-full sm:w-40 h-8 text-xs"
                  />
                  <Input
                    type="date"
                    value={ledgerFilters.dateFrom || ""}
                    onChange={(e) => setLedgerFilters({ ...ledgerFilters, dateFrom: e.target.value })}
                    className="w-full sm:w-36 h-8 text-xs"
                  />
                  <Input
                    type="date"
                    value={ledgerFilters.dateTo || ""}
                    onChange={(e) => setLedgerFilters({ ...ledgerFilters, dateTo: e.target.value })}
                    className="w-full sm:w-36 h-8 text-xs"
                  />
                  <Button size="sm" variant="primary" onClick={() => refreshAll(token, ledgerFilters)}>Apply</Button>
                </div>
              </div>
              <div className="overflow-x-auto">
                <table className="w-full text-xs text-left">
                  <thead><tr className="border-b"><th className="py-2">Ref</th><th>Event</th><th>Amount</th><th>Project</th><th>Staff</th><th>Actor</th><th>Date</th></tr></thead>
                  <tbody>
                    {ledger.length === 0 ? (
                      <tr><td colSpan={7} className="py-4 text-center text-ink-muted">No ledger entries match the current filters.</td></tr>
                    ) : ledger.map((l, i) => (
                      <tr key={i} className="border-b border-border-warm/40">
                        <td className="py-2 font-mono">
                          <div>{String(l.entryReference)}</div>
                          {l.donationReference ? <div className="text-[10px] text-ink-muted">{String(l.donationReference)}</div> : null}
                          {l.payerUpiId ? <div className="text-[10px] text-forest break-all">UPI: {String(l.payerUpiId)}</div> : null}
                        </td>
                        <td>{String(l.eventType)}</td>
                        <td className="font-semibold">₹{Number(l.amount || 0).toLocaleString("en-IN")}</td>
                        <td>
                          <div className="font-medium">{String(l.projectName || l.projectCode || "—")}</div>
                          {l.projectName && l.projectCode ? <div className="font-mono text-[10px] text-ink-muted">{String(l.projectCode)}</div> : null}
                        </td>
                        <td>
                          <div className="font-medium">{String(l.staffName || "—")}</div>
                          {l.staffCode ? <div className="font-mono text-[10px] text-ink-muted">{String(l.staffCode)}{l.staffId ? ` · ID #${String(l.staffId)}` : ""}</div> : l.staffId ? <div className="font-mono text-[10px] text-ink-muted">ID #{String(l.staffId)}</div> : null}
                        </td>
                        <td>{String(l.actorUsername)}</td>
                        <td>{l.createdAt ? new Date(String(l.createdAt)).toLocaleDateString("en-IN") : "—"}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </Card>
          </div>
        )}

        {tab === "payments" && (
          <div className="space-y-4">
            <Card className="p-4 sm:p-5 bg-white space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div className="min-w-0">
                  <h2 className="font-serif text-lg font-bold text-forest">Donation Payment Intelligence</h2>
                  <p className="text-xs text-ink-muted">Verified provider UPI IDs, UTR references, staff attribution, and full payment audit details.</p>
                </div>
                <Button
                  size="sm"
                  variant="outline"
                  onClick={async () => {
                    const csv = await downloadPaymentIntelligenceCsv(token, paymentFilters);
                    const blob = new Blob([csv], { type: "text/csv" });
                    const url = URL.createObjectURL(blob);
                    const a = document.createElement("a");
                    a.href = url;
                    a.download = "mect-payment-intelligence.csv";
                    a.click();
                  }}
                >
                  <Download className="w-4 h-4" /> Export Payment Intelligence CSV
                </Button>
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-2">
                <Input
                  placeholder="Donation Ref (e.g. MECT-DON-...)"
                  value={paymentFilters.donationReference || ""}
                  onChange={(e) => setPaymentFilters({ ...paymentFilters, donationReference: e.target.value })}
                  className="h-8 text-xs"
                />
                <Input
                  placeholder="Search Payer UPI ID"
                  value={paymentFilters.payerUpiId || ""}
                  onChange={(e) => setPaymentFilters({ ...paymentFilters, payerUpiId: e.target.value })}
                  className="h-8 text-xs"
                />
                <Input
                  placeholder="Staff Code"
                  value={paymentFilters.staffCode || ""}
                  onChange={(e) => setPaymentFilters({ ...paymentFilters, staffCode: e.target.value })}
                  className="h-8 text-xs"
                />
                <Input
                  placeholder="Project Code"
                  value={paymentFilters.projectCode || ""}
                  onChange={(e) => setPaymentFilters({ ...paymentFilters, projectCode: e.target.value })}
                  className="h-8 text-xs"
                />
                <select
                  aria-label="Filter by payment status"
                  value={paymentFilters.status || ""}
                  onChange={(e) => setPaymentFilters({ ...paymentFilters, status: e.target.value })}
                  className="h-8 text-xs border border-border-warm rounded-xs px-2 bg-white"
                >
                  <option value="">All Statuses</option>
                  <option value="SUCCESSFUL">SUCCESSFUL</option>
                  <option value="PENDING">PENDING</option>
                  <option value="PENDING_VERIFICATION">PENDING_VERIFICATION</option>
                  <option value="FAILED">FAILED</option>
                  <option value="EXPIRED">EXPIRED</option>
                  <option value="REFUNDED">REFUNDED</option>
                </select>
                <Input
                  type="date"
                  aria-label="From date"
                  value={paymentFilters.dateFrom || ""}
                  onChange={(e) => setPaymentFilters({ ...paymentFilters, dateFrom: e.target.value })}
                  className="h-8 text-xs"
                />
                <Input
                  type="date"
                  aria-label="To date"
                  value={paymentFilters.dateTo || ""}
                  onChange={(e) => setPaymentFilters({ ...paymentFilters, dateTo: e.target.value })}
                  className="h-8 text-xs"
                />
                <Button size="sm" variant="primary" onClick={() => refreshPayments(token, paymentFilters)}>
                  Search / Apply
                </Button>
              </div>

              <div className="hidden md:block overflow-x-auto">
                <table className="w-full text-xs text-left">
                  <thead>
                    <tr className="border-b">
                      <th className="py-2 pr-2">Donation Ref</th>
                      <th className="pr-2">Donor</th>
                      <th className="pr-2">Payer UPI ID</th>
                      <th className="pr-2">Method / UTR</th>
                      <th className="pr-2">Amount</th>
                      <th className="pr-2">Status</th>
                      <th className="pr-2">Staff / Project</th>
                      <th>Action</th>
                    </tr>
                  </thead>
                  <tbody>
                    {paymentRows.length === 0 ? (
                      <tr><td colSpan={8} className="py-4 text-center text-ink-muted">No donations match the current filters.</td></tr>
                    ) : paymentRows.map((r) => (
                      <tr key={String(r.donationReference)} className="border-b border-border-warm/40">
                        <td className="py-2 pr-2 font-mono break-all">{String(r.donationReference)}</td>
                        <td className="pr-2 min-w-0">
                          <div className="font-medium break-words">{String(r.donorName || "—")}</div>
                          <div className="text-[10px] text-ink-muted break-all">{String(r.donorPhone || "Not provided by payment provider")}</div>
                        </td>
                        <td className="pr-2 font-mono break-all">
                          {r.payerUpiId ? <span className="text-forest font-semibold">{String(r.payerUpiId)}</span> : <span className="text-ink-muted">Not provided by payment provider</span>}
                        </td>
                        <td className="pr-2">
                          <div>{String(r.paymentMethodType || r.paymentMethod || "—")}</div>
                          <div className="text-[10px] font-mono text-ink-muted break-all">{String(r.bankReference || "Not provided by payment provider")}</div>
                        </td>
                        <td className="pr-2 font-semibold whitespace-nowrap">₹{Number(r.amount || 0).toLocaleString("en-IN")}</td>
                        <td className="pr-2">{String(r.status)}</td>
                        <td className="pr-2 min-w-0">
                          <div className="break-words">{String(r.staffName || r.staffCode || "Direct")}</div>
                          <div className="text-[10px] text-ink-muted break-words">{String(r.projectName || r.projectCode || "General")}</div>
                        </td>
                        <td>
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={async () => {
                              try {
                                const detail = await adminGetPaymentDetail(token, String(r.donationReference));
                                setPaymentDetail(detail);
                              } catch (ex) {
                                setErr(ex instanceof Error ? ex.message : "Unable to load payment details");
                              }
                            }}
                          >
                            <Eye className="w-3.5 h-3.5" /> Details
                          </Button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              <div className="md:hidden space-y-3">
                {paymentRows.length === 0 ? (
                  <p className="py-4 text-center text-xs text-ink-muted">No donations match the current filters.</p>
                ) : paymentRows.map((r) => (
                  <div key={String(r.donationReference)} className="p-3 rounded-xs border border-border-warm space-y-1.5 text-xs">
                    <div className="flex items-start justify-between gap-2">
                      <span className="font-mono font-semibold text-forest break-all">{String(r.donationReference)}</span>
                      <span className="font-semibold shrink-0">₹{Number(r.amount || 0).toLocaleString("en-IN")}</span>
                    </div>
                    <div className="text-ink-muted break-words">{String(r.donorName || "—")} · {String(r.status)}</div>
                    <div className="break-all"><span className="text-ink-muted">Payer UPI:</span> {r.payerUpiId ? <strong className="text-forest">{String(r.payerUpiId)}</strong> : "Not provided by payment provider"}</div>
                    <div className="break-words"><span className="text-ink-muted">Staff / Project:</span> {String(r.staffName || r.staffCode || "Direct")} · {String(r.projectName || r.projectCode || "General")}</div>
                    <Button
                      size="sm"
                      variant="outline"
                      onClick={async () => {
                        try {
                          const detail = await adminGetPaymentDetail(token, String(r.donationReference));
                          setPaymentDetail(detail);
                        } catch (ex) {
                          setErr(ex instanceof Error ? ex.message : "Unable to load payment details");
                        }
                      }}
                    >
                      <Eye className="w-3.5 h-3.5" /> View Full Details
                    </Button>
                  </div>
                ))}
              </div>
            </Card>
          </div>
        )}

        {tab === "staff" && (
          <div className="space-y-6">
            <Card className="p-5 bg-white space-y-3">
              <h2 className="font-serif text-lg font-bold text-forest">Register Collection Staff</h2>
              <form
                onSubmit={async (e) => {
                  e.preventDefault();
                  setErr(null);
                  try {
                    const res = await adminRegisterStaff(token, newStaff);
                    setMsg(`Registered staff ${res.staffCode}`);
                    setNewStaff({ username: "", email: "", password: "", fullName: "", designation: "Field Coordinator", branchName: "Balangir" });
                    await refreshAll(token);
                  } catch (ex) { setErr(ex instanceof Error ? ex.message : "Failed"); }
                }}
                className="grid grid-cols-1 sm:grid-cols-3 gap-3"
              >
                <Input placeholder="Username" value={newStaff.username} onChange={(e) => setNewStaff({ ...newStaff, username: e.target.value })} required />
                <Input type="email" placeholder="Email" value={newStaff.email} onChange={(e) => setNewStaff({ ...newStaff, email: e.target.value })} required />
                <Input type="password" placeholder="Password (min 8)" value={newStaff.password} onChange={(e) => setNewStaff({ ...newStaff, password: e.target.value })} required />
                <Input placeholder="Full Name" value={newStaff.fullName} onChange={(e) => setNewStaff({ ...newStaff, fullName: e.target.value })} required />
                <Input placeholder="Designation" value={newStaff.designation} onChange={(e) => setNewStaff({ ...newStaff, designation: e.target.value })} required />
                <Button type="submit" variant="primary">Register Staff &amp; Issue QR</Button>
              </form>
            </Card>

            <Card className="p-5 bg-white overflow-x-auto space-y-3">
              <h2 className="font-serif text-lg font-bold text-forest">Staff Directory &amp; QR Identities</h2>
              <table className="w-full text-xs text-left">
                <thead><tr className="border-b"><th className="py-2">Code</th><th>Name</th><th>Designation</th><th>Status</th><th>QR URL</th><th>Actions</th></tr></thead>
                <tbody>
                  {staff.map((s) => (
                    <tr key={String(s.id)} className="border-b border-border-warm/40">
                      <td className="py-2 font-mono">{String(s.staffCode)}</td>
                      <td>{String(s.fullName)}</td>
                      <td>{String(s.designation)}</td>
                      <td><Badge variant={s.status === "ACTIVE" ? "forest" : "neutral"} size="sm">{String(s.status)}</Badge></td>
                      <td className="font-mono text-[10px] max-w-xs truncate">{String(s.qrDonationUrl || "—")}</td>
                      <td className="flex flex-wrap gap-1 py-1.5">
                        {Boolean(s.qrDonationUrl) && (
                          <>
                            <Button size="sm" variant="outline" onClick={() => openQrModal(s)} className="gap-1">
                              <QrCode className="w-3 h-3" /> View QR
                            </Button>
                            <Button
                              size="sm"
                              variant="outline"
                              onClick={() => {
                                navigator.clipboard.writeText(String(s.qrDonationUrl || ""));
                                setMsg(`Copied QR URL for ${String(s.staffCode)}`);
                              }}
                              className="gap-1"
                            >
                              <Copy className="w-3 h-3" /> Copy
                            </Button>
                          </>
                        )}
                        <Button
                          size="sm"
                          variant="outline"
                          onClick={async () => {
                            if (!window.confirm(`Regenerate QR for ${String(s.staffCode)}? The previous QR will be invalidated.`)) return;
                            await adminRegenerateQr(token, Number(s.id));
                            setMsg(`Regenerated QR for ${String(s.staffCode)}`);
                            await refreshAll(token);
                          }}
                        >
                          Regen QR
                        </Button>
                        <Button
                          size="sm"
                          variant="outline"
                          onClick={async () => {
                            try {
                              const details = await adminGetStaffDetails(token, Number(s.id));
                              setStaffModal(details);
                              setStaffEditForm({
                                fullName: String(details.fullName || ""),
                                email: String(details.email || ""),
                                phone: String(details.phone || ""),
                                designationId: details.designationId ? String(details.designationId) : "",
                                branchName: String(details.branchName || ""),
                                reason: "",
                              });
                            } catch (ex) { setErr(ex instanceof Error ? ex.message : "Failed to load staff profile"); }
                          }}
                          className="gap-1"
                        >
                          <Briefcase className="w-3 h-3" /> Profile
                        </Button>
                        <Button
                          size="sm"
                          variant="outline"
                          onClick={async () => {
                            const nextStatus = s.status === "ACTIVE" ? "SUSPENDED" : "ACTIVE";
                            if (!window.confirm(`Change status of ${String(s.staffCode)} to ${nextStatus}?`)) return;
                            await adminUpdateStaffStatus(token, Number(s.id), nextStatus);
                            setMsg(`Updated ${String(s.staffCode)} to ${nextStatus}`);
                            await refreshStaff(token);
                          }}
                        >
                          {s.status === "ACTIVE" ? "Suspend" : "Activate"}
                        </Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </Card>

            <Card className="p-5 bg-white space-y-4">
              <h2 className="font-serif text-lg font-bold text-forest">Staff Designations</h2>
              <form
                onSubmit={async (e) => {
                  e.preventDefault();
                  setErr(null);
                  try {
                    await adminCreateDesignation(token, desigForm);
                    setDesigForm({ name: "", description: "" });
                    setMsg("Created new staff designation.");
                    await refreshDesignations(token);
                  } catch (ex) { setErr(ex instanceof Error ? ex.message : "Failed to create designation"); }
                }}
                className="grid grid-cols-1 sm:grid-cols-3 gap-3"
              >
                <Input placeholder="Designation Name" value={desigForm.name} onChange={(e) => setDesigForm({ ...desigForm, name: e.target.value })} required />
                <Input placeholder="Description" value={desigForm.description} onChange={(e) => setDesigForm({ ...desigForm, description: e.target.value })} />
                <Button type="submit" variant="primary">Add Designation</Button>
              </form>
              <div className="overflow-x-auto">
                <table className="w-full text-xs text-left">
                  <thead><tr className="border-b"><th className="py-2">Designation</th><th>Description</th><th>Staff Count</th><th>Status</th><th>Action</th></tr></thead>
                  <tbody>
                    {designations.map((d) => (
                      <tr key={String(d.id)} className="border-b border-border-warm/40">
                        <td className="py-2 font-semibold">{String(d.name)}</td>
                        <td>{String(d.description || "—")}</td>
                        <td>{String(d.staffCount ?? 0)}</td>
                        <td><Badge variant={d.active ? "forest" : "neutral"} size="sm">{d.active ? "ACTIVE" : "INACTIVE"}</Badge></td>
                        <td>
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={async () => {
                              await adminUpdateDesignation(token, Number(d.id), { name: String(d.name), description: String(d.description || ""), active: !d.active });
                              await refreshDesignations(token);
                            }}
                          >
                            {d.active ? "Deactivate" : "Activate"}
                          </Button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </Card>

            <Card className="p-5 bg-white overflow-x-auto space-y-3">
              <h2 className="font-serif text-lg font-bold text-forest">Staff-Wise Financial Report</h2>
              <table className="w-full text-xs text-left">
                <thead><tr className="border-b"><th className="py-2">Code</th><th>Name</th><th>Assigned Projects</th><th>Cash Verified</th><th>Online Verified</th><th>Total Verified</th><th>Pending</th><th>Rejected</th></tr></thead>
                <tbody>
                  {staffReports.map((r) => (
                    <tr key={String(r.staffCode)} className="border-b border-border-warm/40">
                      <td className="py-2 font-mono">{String(r.staffCode)}</td>
                      <td>{String(r.fullName)}</td>
                      <td className="max-w-xs truncate">{Array.isArray(r.assignedProjects) && r.assignedProjects.length > 0 ? r.assignedProjects.join(", ") : "—"}</td>
                      <td>₹{Number(r.cashVerifiedTotal || 0).toLocaleString("en-IN")}</td>
                      <td>₹{Number(r.onlineVerifiedTotal || 0).toLocaleString("en-IN")}</td>
                      <td className="font-semibold text-forest">₹{Number(r.verifiedTotal || 0).toLocaleString("en-IN")}</td>
                      <td className="text-amber-700">₹{Number(r.pendingTotal || 0).toLocaleString("en-IN")}</td>
                      <td className="text-red-700">₹{Number(r.rejectedTotal || 0).toLocaleString("en-IN")}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </Card>
          </div>
        )}

        {tab === "projects" && (
          <div className="space-y-6">
            <Card className="p-5 bg-white space-y-3">
              <h2 className="font-serif text-lg font-bold text-forest">Create Collection Project</h2>
              <form
                onSubmit={async (e) => {
                  e.preventDefault();
                  setErr(null);
                  try {
                    const res = await adminCreateProject(token, {
                      name: newProject.name,
                      description: newProject.description || undefined,
                      objective: newProject.objective || undefined,
                      fundingTarget: newProject.fundingTarget ? Number(newProject.fundingTarget) : null,
                      programmeCode: newProject.programmeCode,
                      status: "ACTIVE",
                    });
                    setMsg(`Created project ${res.projectCode}`);
                    setNewProject({ name: "", description: "", objective: "", fundingTarget: "", programmeCode: "EDUCATION_LEARNING" });
                    await refreshAll(token);
                  } catch (ex) { setErr(ex instanceof Error ? ex.message : "Failed to create project"); }
                }}
                className="grid grid-cols-1 sm:grid-cols-3 gap-3"
              >
                <Input placeholder="Project Name (e.g. Hanuman Murti)" value={newProject.name} onChange={(e) => setNewProject({ ...newProject, name: e.target.value })} required />
                <Input placeholder="Purpose / Objective" value={newProject.objective} onChange={(e) => setNewProject({ ...newProject, objective: e.target.value })} />
                <Input type="number" placeholder="Funding Target (INR)" value={newProject.fundingTarget} onChange={(e) => setNewProject({ ...newProject, fundingTarget: e.target.value })} />
                <Input placeholder="Description" value={newProject.description} onChange={(e) => setNewProject({ ...newProject, description: e.target.value })} className="sm:col-span-2" />
                <Input placeholder="Programme Code" value={newProject.programmeCode} onChange={(e) => setNewProject({ ...newProject, programmeCode: e.target.value })} />
                <Button type="submit" variant="primary" className="sm:col-span-3 sm:w-fit">Create Active Project</Button>
              </form>
            </Card>

            <Card className="p-5 bg-white space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <h2 className="font-serif text-lg font-bold text-forest">Projects Management</h2>
                <div className="flex flex-wrap gap-2">
                  <Input
                    placeholder="Search projects..."
                    value={projectSearch}
                    onChange={(e) => setProjectSearch(e.target.value)}
                    className="w-48 h-8 text-xs"
                  />
                  <select
                    value={projectStatusFilter}
                    onChange={(e) => setProjectStatusFilter(e.target.value)}
                    className="h-8 px-2 text-xs border border-border-warm rounded-xs bg-white"
                  >
                    <option value="ALL">All Statuses</option>
                    {PROJECT_STATUSES.map((st) => <option key={st} value={st}>{st}</option>)}
                  </select>
                </div>
              </div>
              <div className="overflow-x-auto">
                <table className="w-full text-xs text-left">
                  <thead>
                    <tr className="border-b">
                      <th className="py-2">Project Code</th>
                      <th>Project Name</th>
                      <th>Purpose</th>
                      <th>Funding Target</th>
                      <th>Verified Collection</th>
                      <th>Assigned Staff</th>
                      <th>Status</th>
                      <th>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {filteredProjects.map((p) => (
                      <tr key={String(p.id)} className="border-b border-border-warm/40">
                        <td className="py-2 font-mono">{String(p.projectCode)}</td>
                        <td className="font-semibold text-forest">{String(p.name)}</td>
                        <td className="max-w-xs truncate">{String(p.objective || p.description || "—")}</td>
                        <td>{p.fundingTarget ? `₹${Number(p.fundingTarget).toLocaleString("en-IN")}` : "—"}</td>
                        <td className="font-semibold">₹{Number(p.verifiedCollectionTotal || 0).toLocaleString("en-IN")}</td>
                        <td>{Number(p.assignedStaffCount || 0)}</td>
                        <td>
                          <select
                            aria-label={`Status for ${String(p.projectCode)}`}
                            value={String(p.status)}
                            onChange={async (e) => {
                              try {
                                await adminUpdateProjectStatus(token, Number(p.id), e.target.value);
                                setMsg(`Updated ${String(p.projectCode)} status to ${e.target.value}`);
                                await refreshAll(token);
                              } catch (ex) { setErr(ex instanceof Error ? ex.message : "Status update failed"); }
                            }}
                            className="h-7 px-1.5 text-[11px] border border-border-warm rounded-xs bg-white"
                          >
                            {PROJECT_STATUSES.map((st) => <option key={st} value={st}>{st}</option>)}
                          </select>
                        </td>
                        <td className="flex gap-1 py-1.5">
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={() => setEditProject({
                              id: p.id,
                              projectCode: p.projectCode,
                              name: p.name || "",
                              description: p.description || "",
                              objective: p.objective || "",
                              fundingTarget: p.fundingTarget ?? "",
                              startDate: p.startDate || "",
                              endDate: p.endDate || "",
                              programmeCode: p.programmeCode || "EDUCATION_LEARNING",
                              publicVisible: p.publicVisible !== false,
                            })}
                            className="gap-1"
                          >
                            <Edit3 className="w-3 h-3" /> Edit
                          </Button>
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={async () => {
                              try {
                                const details = await adminGetProjectDetails(token, Number(p.id));
                                setProjectDetails(details);
                              } catch (ex) { setErr(ex instanceof Error ? ex.message : "Failed to load details"); }
                            }}
                            className="gap-1"
                          >
                            <Eye className="w-3 h-3" /> Details
                          </Button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </Card>

            <Card className="p-5 bg-white space-y-4">
              <h2 className="font-serif text-lg font-bold text-forest">Assign Staff to Project</h2>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                <select value={assignProjId} onChange={(e) => setAssignProjId(e.target.value)} className="h-10 px-3 text-xs border border-border-warm rounded-xs">
                  <option value="">Select Project</option>
                  {projects.map((p) => <option key={String(p.id)} value={String(p.id)}>{String(p.name)} ({String(p.projectCode)})</option>)}
                </select>
                <select value={assignStaffId} onChange={(e) => setAssignStaffId(e.target.value)} className="h-10 px-3 text-xs border border-border-warm rounded-xs">
                  <option value="">Select Staff</option>
                  {staff.map((s) => <option key={String(s.id)} value={String(s.id)}>{String(s.fullName)} ({String(s.staffCode)})</option>)}
                </select>
                <Button variant="primary" disabled={assigning} onClick={async () => {
                  if (!assignProjId || !assignStaffId) {
                    setErr("Please select both a project and an active staff member.");
                    return;
                  }
                  setErr(null);
                  setAssigning(true);
                  try {
                    const res = await adminAssignStaff(token, Number(assignProjId), Number(assignStaffId));
                    setMsg(`Assigned ${String(res.staffCode || "staff")} to project.`);
                    await Promise.all([refreshAssignments(token), refreshProjects(token), refreshStaff(token)]);
                  } catch (ex) {
                    setErr(ex instanceof Error ? ex.message : "Assignment failed");
                  } finally {
                    setAssigning(false);
                  }
                }}>{assigning ? "Assigning..." : "Assign"}</Button>
              </div>

              <div className="overflow-x-auto pt-2">
                <table className="w-full text-xs text-left">
                  <thead><tr className="border-b"><th className="py-2">Project</th><th>Staff</th><th>Status</th><th>Assigned By</th><th>Date</th><th>Action</th></tr></thead>
                  <tbody>
                    {assignments.map((a) => (
                      <tr key={String(a.id)} className="border-b border-border-warm/40">
                        <td className="py-2">{String(a.projectName)} ({String(a.projectCode)})</td>
                        <td>{String(a.staffName)} ({String(a.staffCode)})</td>
                        <td><Badge variant={a.active ? "forest" : "neutral"} size="sm">{a.active ? "ACTIVE" : "INACTIVE"}</Badge></td>
                        <td>{String(a.assignedBy)}</td>
                        <td>{a.assignedAt ? new Date(String(a.assignedAt)).toLocaleDateString("en-IN") : "—"}</td>
                        <td className="py-1.5">
                          {a.active ? (
                            <Button
                              size="sm"
                              variant="outline"
                              onClick={async () => {
                                await adminUnassignStaff(token, Number(a.projectId), Number(a.staffId));
                                setMsg(`Deactivated assignment ${String(a.staffCode)} -> ${String(a.projectCode)}`);
                                await Promise.all([refreshAssignments(token), refreshProjects(token)]);
                              }}
                            >
                              Unassign
                            </Button>
                          ) : (
                            <Button
                              size="sm"
                              variant="outline"
                              onClick={async () => {
                                await adminAssignStaff(token, Number(a.projectId), Number(a.staffId));
                                setMsg(`Reactivated assignment ${String(a.staffCode)} -> ${String(a.projectCode)}`);
                                await Promise.all([refreshAssignments(token), refreshProjects(token)]);
                              }}
                            >
                              Reactivate
                            </Button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </Card>
          </div>
        )}

        {tab === "cash" && (
          <div className="space-y-6">
            <Card className="p-5 bg-white overflow-x-auto space-y-3">
              <h2 className="font-serif text-lg font-bold text-forest">Cash Handovers (Pending &amp; Received)</h2>
              <table className="w-full text-xs text-left">
                <thead><tr className="border-b"><th className="py-2">Ref</th><th>Staff</th><th>Expected</th><th>Received</th><th>Discrepancy</th><th>Status</th><th>Action</th></tr></thead>
                <tbody>
                  {handovers.map((h) => (
                    <tr key={String(h.id)} className="border-b border-border-warm/40">
                      <td className="py-2 font-mono">{String(h.handoverReference)}</td>
                      <td>{String(h.staffName)} ({String(h.staffCode)})</td>
                      <td>₹{Number(h.expectedAmount || 0).toLocaleString("en-IN")}</td>
                      <td>{h.receivedAmount != null ? `₹${Number(h.receivedAmount).toLocaleString("en-IN")}` : "—"}</td>
                      <td>{h.discrepancyAmount != null ? `₹${Number(h.discrepancyAmount).toLocaleString("en-IN")}` : "—"}</td>
                      <td><Badge variant={h.status === "RECEIVED" ? "forest" : "neutral"} size="sm">{String(h.status)}</Badge></td>
                      <td>
                        {h.status === "SUBMITTED" && (
                          <Button size="sm" variant="primary" onClick={async () => {
                            await adminReceiveHandover(token, Number(h.id), Number(h.expectedAmount), "Received full cash");
                            setMsg(`Received handover ${h.handoverReference}`);
                            await refreshAll(token);
                          }}>Confirm Exact Receipt</Button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </Card>
            <Card className="p-5 bg-white overflow-x-auto space-y-3">
              <h2 className="font-serif text-lg font-bold text-forest">All Staff Cash Collections</h2>
              <table className="w-full text-xs text-left">
                <thead><tr className="border-b"><th className="py-2">Ref</th><th>Staff</th><th>Project</th><th>Donor</th><th>Amount</th><th>Status</th><th>Action</th></tr></thead>
                <tbody>
                  {cashList.map((c) => (
                    <tr key={String(c.id)} className="border-b border-border-warm/40">
                      <td className="py-2 font-mono">{String(c.collectionReference)}</td>
                      <td>{String(c.staffCode)}</td>
                      <td>{String(c.projectName)}</td>
                      <td>{String(c.donorName)}</td>
                      <td>₹{Number(c.amount || 0).toLocaleString("en-IN")}</td>
                      <td><Badge variant={c.status === "VERIFIED" ? "forest" : "neutral"} size="sm">{String(c.status)}</Badge></td>
                      <td className="flex gap-1 py-1.5">
                        {c.status !== "VERIFIED" && c.status !== "REJECTED" && (
                          <Button size="sm" variant="outline" onClick={async () => {
                            await adminVerifyCash(token, Number(c.id), false, "Rejected by admin");
                            await refreshAll(token);
                          }}>Reject</Button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </Card>
          </div>
        )}

        {tab === "expenses" && (
          <div className="space-y-6">
            <Card className="p-5 bg-white space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <h2 className="font-serif text-lg font-bold text-forest">Expense Review Queue &amp; Project Expenses</h2>
                <div className="flex flex-wrap gap-2">
                  <Input placeholder="Search ref, staff, project..." value={expenseSearch} onChange={(e) => setExpenseSearch(e.target.value)} className="w-56" />
                  <select value={expenseFilter} onChange={(e) => setExpenseFilter(e.target.value)} className="h-10 px-3 text-xs border border-border-warm rounded-xs">
                    <option value="ALL">All Statuses</option>
                    <option value="PENDING_APPROVAL">Pending Approval</option>
                    <option value="NEEDS_INFORMATION">Needs Info</option>
                    <option value="APPROVED">Approved (Unpaid)</option>
                    <option value="PAID">Paid</option>
                    <option value="REJECTED">Rejected</option>
                  </select>
                </div>
              </div>
              <form
                onSubmit={async (e) => {
                  e.preventDefault();
                  setErr(null);
                  try {
                    await adminSubmitExpense(token, { ...expForm, projectId: Number(expForm.projectId), amount: Number(expForm.amount) });
                    setExpForm({ projectId: "", category: "Field operations", description: "", amount: "" });
                    setMsg("Submitted expense for Finance Officer approval.");
                    await refreshExpenses(token);
                  } catch (ex) { setErr(ex instanceof Error ? ex.message : "Failed to submit expense"); }
                }}
                className="grid grid-cols-1 sm:grid-cols-4 gap-3"
              >
                <select value={expForm.projectId} onChange={(e) => setExpForm({ ...expForm, projectId: e.target.value })} className="h-10 px-3 text-xs border border-border-warm rounded-xs" required>
                  <option value="">Select Project</option>
                  {projects.map((p) => <option key={String(p.id)} value={String(p.id)}>{String(p.name)}</option>)}
                </select>
                <Input placeholder="Category" value={expForm.category} onChange={(e) => setExpForm({ ...expForm, category: e.target.value })} required />
                <Input placeholder="Description" value={expForm.description} onChange={(e) => setExpForm({ ...expForm, description: e.target.value })} required />
                <Input type="number" placeholder="Amount (INR)" value={expForm.amount} onChange={(e) => setExpForm({ ...expForm, amount: e.target.value })} required />
                <Button type="submit" variant="primary" className="sm:col-span-4 sm:w-fit">Submit Admin Expense</Button>
              </form>
              <div className="overflow-x-auto">
                <table className="w-full text-xs text-left mt-4">
                  <thead><tr className="border-b"><th className="py-2">Ref</th><th>Staff</th><th>Project</th><th>Category &amp; Description</th><th>Amount</th><th>Status</th><th>Actions</th></tr></thead>
                  <tbody>
                    {expenses
                      .filter((ex) => expenseFilter === "ALL" || String(ex.status) === expenseFilter)
                      .filter((ex) => {
                        if (!expenseSearch.trim()) return true;
                        const q = expenseSearch.trim().toLowerCase();
                        return String(ex.expenseReference || "").toLowerCase().includes(q)
                          || String(ex.staffName || "").toLowerCase().includes(q)
                          || String(ex.staffCode || "").toLowerCase().includes(q)
                          || String(ex.projectName || "").toLowerCase().includes(q)
                          || String(ex.description || "").toLowerCase().includes(q);
                      })
                      .map((ex) => (
                      <tr key={String(ex.id)} className="border-b border-border-warm/40">
                        <td className="py-2 font-mono">{String(ex.expenseReference)}</td>
                        <td>
                          <div className="font-semibold">{String(ex.staffName || ex.submittedBy)}</div>
                          {Boolean(ex.staffCode) && <div className="text-[10px] text-ink-muted font-mono">{String(ex.staffCode)} · {String(ex.staffDesignation || "")}</div>}
                        </td>
                        <td>{String(ex.projectName)} ({String(ex.projectCode)})</td>
                        <td>
                          <div className="font-semibold">{String(ex.title || ex.category)}</div>
                          <div className="text-ink-muted max-w-xs truncate">{String(ex.description)}</div>
                        </td>
                        <td>₹{Number(ex.amount || 0).toLocaleString("en-IN")}</td>
                        <td><Badge variant={ex.status === "APPROVED" || ex.status === "PAID" ? "forest" : "neutral"} size="sm">{String(ex.status)}</Badge></td>
                        <td className="flex flex-wrap gap-1 py-1.5">
                          <Button size="sm" variant="outline" onClick={() => setExpenseDetails(ex)}>Details</Button>
                          {ex.status === "PENDING_APPROVAL" && (
                            <>
                              <Button size="sm" variant="primary" onClick={async () => {
                                setErr(null);
                                try {
                                  await adminDecideExpense(token, Number(ex.id), true);
                                  setMsg(`Approved ${String(ex.expenseReference)}`);
                                  await Promise.all([refreshExpenses(token), refreshSummary(token), refreshLedger(token)]);
                                } catch (e) { setErr(e instanceof Error ? e.message : "Approval failed"); }
                              }}>Approve</Button>
                              <Button size="sm" variant="outline" onClick={async () => {
                                const notes = window.prompt("Clarification notes for staff:");
                                if (!notes) return;
                                await adminClarifyExpense(token, Number(ex.id), notes);
                                setMsg(`Requested clarification for ${String(ex.expenseReference)}`);
                                await refreshExpenses(token);
                              }}>Clarify</Button>
                              <Button size="sm" variant="outline" onClick={async () => {
                                const reason = window.prompt("Rejection reason:");
                                if (!reason) return;
                                await adminDecideExpense(token, Number(ex.id), false, undefined, reason);
                                setMsg(`Rejected ${String(ex.expenseReference)}`);
                                await refreshExpenses(token);
                              }}>Reject</Button>
                            </>
                          )}
                          {ex.status === "APPROVED" && (
                            <Button size="sm" variant="primary" onClick={async () => {
                              const ref = window.prompt("Enter payment / NEFT / UPI disbursement reference:");
                              if (!ref) return;
                              setErr(null);
                              try {
                                await adminPayExpense(token, Number(ex.id), ref);
                                setMsg(`Marked ${String(ex.expenseReference)} as PAID (${ref})`);
                                await Promise.all([refreshExpenses(token), refreshSummary(token), refreshLedger(token)]);
                              } catch (e) { setErr(e instanceof Error ? e.message : "Payment recording failed"); }
                            }}>Mark Paid</Button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </Card>
            <Card className="p-5 bg-white space-y-3">
              <h2 className="font-serif text-lg font-bold text-forest">Bank Deposits &amp; Reconciliation</h2>
              <form
                onSubmit={async (e) => {
                  e.preventDefault();
                  await adminRecordDeposit(token, { ...depForm, amount: Number(depForm.amount) });
                  setMsg("Recorded bank deposit.");
                  await refreshAll(token);
                }}
                className="grid grid-cols-1 sm:grid-cols-3 gap-3"
              >
                <Input type="number" placeholder="Deposit Amount (INR)" value={depForm.amount} onChange={(e) => setDepForm({ ...depForm, amount: e.target.value })} required />
                <Input placeholder="Bank Account" value={depForm.bankAccountLabel} onChange={(e) => setDepForm({ ...depForm, bankAccountLabel: e.target.value })} required />
                <Input placeholder="Bank Reference / Slip No." value={depForm.bankReference} onChange={(e) => setDepForm({ ...depForm, bankReference: e.target.value })} required />
                <Button type="submit" variant="primary" className="sm:col-span-3 sm:w-fit">Record Deposit</Button>
              </form>
              <table className="w-full text-xs text-left mt-3">
                <thead><tr className="border-b"><th className="py-2">Ref</th><th>Account</th><th>Bank Ref</th><th>Amount</th><th>Reconciled</th><th>Action</th></tr></thead>
                <tbody>
                  {deposits.map((d) => (
                    <tr key={String(d.id)} className="border-b border-border-warm/40">
                      <td className="py-2 font-mono">{String(d.depositReference)}</td>
                      <td>{String(d.bankAccountLabel)}</td>
                      <td className="font-mono">{String(d.bankReference)}</td>
                      <td>₹{Number(d.amount || 0).toLocaleString("en-IN")}</td>
                      <td>{d.reconciled ? "YES" : "NO"}</td>
                      <td>{!d.reconciled && <Button size="sm" variant="outline" onClick={async () => { await adminReconcileDeposit(token, Number(d.id)); await refreshAll(token); }}>Reconcile</Button>}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </Card>
          </div>
        )}

        {tab === "tasks" && (
          <div className="space-y-6">
            <Card className="p-5 bg-white space-y-4">
              <h2 className="font-serif text-lg font-bold text-forest flex items-center gap-2">
                <ClipboardList className="w-4 h-4" /> Assign Project Task
              </h2>
              <form
                onSubmit={async (e) => {
                  e.preventDefault();
                  setErr(null);
                  try {
                    const res = await adminCreateTask(token, {
                      projectId: Number(taskForm.projectId),
                      staffId: Number(taskForm.staffId),
                      title: taskForm.title,
                      description: taskForm.description || undefined,
                      priority: taskForm.priority,
                      dueDate: taskForm.dueDate || undefined,
                    });
                    setTaskForm({ projectId: "", staffId: "", title: "", description: "", priority: "MEDIUM", dueDate: "" });
                    setMsg(`Created task ${res.taskReference}`);
                    await refreshTasks(token);
                  } catch (ex) { setErr(ex instanceof Error ? ex.message : "Failed to create task"); }
                }}
                className="grid grid-cols-1 sm:grid-cols-3 gap-3"
              >
                <select value={taskForm.projectId} onChange={(e) => setTaskForm({ ...taskForm, projectId: e.target.value })} className="h-10 px-3 text-xs border border-border-warm rounded-xs" required>
                  <option value="">Select Active Project</option>
                  {projects.filter((p) => p.status === "ACTIVE").map((p) => <option key={String(p.id)} value={String(p.id)}>{String(p.name)} ({String(p.projectCode)})</option>)}
                </select>
                <select value={taskForm.staffId} onChange={(e) => setTaskForm({ ...taskForm, staffId: e.target.value })} className="h-10 px-3 text-xs border border-border-warm rounded-xs" required>
                  <option value="">Select Assigned Staff</option>
                  {staff.filter((s) => s.status === "ACTIVE").map((s) => <option key={String(s.id)} value={String(s.id)}>{String(s.fullName)} ({String(s.staffCode)})</option>)}
                </select>
                <Input placeholder="Task Title" value={taskForm.title} onChange={(e) => setTaskForm({ ...taskForm, title: e.target.value })} required />
                <Input placeholder="Description" value={taskForm.description} onChange={(e) => setTaskForm({ ...taskForm, description: e.target.value })} />
                <select value={taskForm.priority} onChange={(e) => setTaskForm({ ...taskForm, priority: e.target.value })} className="h-10 px-3 text-xs border border-border-warm rounded-xs">
                  <option value="LOW">LOW</option>
                  <option value="MEDIUM">MEDIUM</option>
                  <option value="HIGH">HIGH</option>
                  <option value="URGENT">URGENT</option>
                </select>
                <Input type="date" value={taskForm.dueDate} onChange={(e) => setTaskForm({ ...taskForm, dueDate: e.target.value })} />
                <Button type="submit" variant="primary" className="sm:col-span-3 sm:w-fit">Create &amp; Assign Task</Button>
              </form>
            </Card>

            <Card className="p-5 bg-white overflow-x-auto space-y-3">
              <h2 className="font-serif text-lg font-bold text-forest">Project Tasks &amp; Work Progress</h2>
              <table className="w-full text-xs text-left">
                <thead><tr className="border-b"><th className="py-2">Ref</th><th>Project</th><th>Staff</th><th>Task</th><th>Priority</th><th>Due</th><th>Status</th><th>Actions</th></tr></thead>
                <tbody>
                  {tasks.map((t) => (
                    <tr key={String(t.id)} className="border-b border-border-warm/40">
                      <td className="py-2 font-mono">{String(t.taskReference)}</td>
                      <td>{String(t.projectName)}</td>
                      <td>{String(t.staffName)} ({String(t.staffCode)})</td>
                      <td>
                        <div className="font-semibold">{String(t.title)}</div>
                        {Boolean(t.completionNotes) && <div className="text-[11px] text-ink-muted">Notes: {String(t.completionNotes)}</div>}
                      </td>
                      <td>{String(t.priority)}</td>
                      <td>{String(t.dueDate || "—")}</td>
                      <td><Badge variant={t.status === "COMPLETED" ? "forest" : "neutral"} size="sm">{String(t.status)}</Badge></td>
                      <td className="flex flex-wrap gap-1 py-1.5">
                        {t.status === "SUBMITTED_FOR_REVIEW" && (
                          <>
                            <Button size="sm" variant="primary" onClick={async () => { await adminUpdateTask(token, Number(t.id), { status: "COMPLETED", notes: "Reviewed and accepted" }); await refreshTasks(token); }}>Complete</Button>
                            <Button size="sm" variant="outline" onClick={async () => {
                              const notes = window.prompt("Reason for reopening:");
                              if (!notes) return;
                              await adminUpdateTask(token, Number(t.id), { status: "IN_PROGRESS", notes });
                              await refreshTasks(token);
                            }}>Reopen</Button>
                          </>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </Card>
          </div>
        )}
      </Container>

      {staffModal && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <div className="bg-white border border-border-warm rounded-sm max-w-2xl w-full p-6 space-y-4 shadow-xl max-h-[85vh] overflow-y-auto text-xs">
            <div className="flex justify-between items-start">
              <div>
                <span className="font-mono font-bold text-terracotta-dark">{String(staffModal.staffCode)}</span>
                <h3 className="font-serif text-lg font-bold text-forest">{String(staffModal.fullName)} — {String(staffModal.designation)}</h3>
              </div>
              <button type="button" onClick={() => setStaffModal(null)}><X className="w-4 h-4" /></button>
            </div>
            <form
              onSubmit={async (e) => {
                e.preventDefault();
                setErr(null);
                try {
                  await adminUpdateStaffProfile(token, Number(staffModal.id), {
                    fullName: staffEditForm.fullName,
                    email: staffEditForm.email,
                    phone: staffEditForm.phone,
                    designationId: staffEditForm.designationId ? Number(staffEditForm.designationId) : null,
                    branchName: staffEditForm.branchName,
                    reason: staffEditForm.reason || "Profile update",
                  });
                  setMsg(`Updated profile for ${String(staffModal.staffCode)}`);
                  setStaffModal(null);
                  await Promise.all([refreshStaff(token), refreshDesignations(token)]);
                } catch (ex) { setErr(ex instanceof Error ? ex.message : "Failed to update staff profile"); }
              }}
              className="grid grid-cols-1 sm:grid-cols-2 gap-3 bg-cream/40 p-4 rounded-xs border border-border-warm"
            >
              <Input placeholder="Full Name" value={staffEditForm.fullName} onChange={(e) => setStaffEditForm({ ...staffEditForm, fullName: e.target.value })} required />
              <Input type="email" placeholder="Email" value={staffEditForm.email} onChange={(e) => setStaffEditForm({ ...staffEditForm, email: e.target.value })} required />
              <Input placeholder="Phone" value={staffEditForm.phone} onChange={(e) => setStaffEditForm({ ...staffEditForm, phone: e.target.value })} />
              <select value={staffEditForm.designationId} onChange={(e) => setStaffEditForm({ ...staffEditForm, designationId: e.target.value })} className="h-10 px-3 text-xs border border-border-warm rounded-xs bg-white">
                <option value="">Keep Current Designation ({String(staffModal.designation)})</option>
                {designations.filter((d) => d.active).map((d) => (
                  <option key={String(d.id)} value={String(d.id)}>{String(d.name)}</option>
                ))}
              </select>
              <Input placeholder="Branch" value={staffEditForm.branchName} onChange={(e) => setStaffEditForm({ ...staffEditForm, branchName: e.target.value })} />
              <Input placeholder="Reason for update" value={staffEditForm.reason} onChange={(e) => setStaffEditForm({ ...staffEditForm, reason: e.target.value })} />
              <Button type="submit" variant="primary" size="sm" className="sm:col-span-2 sm:w-fit">Save Profile Changes</Button>
            </form>
            <div>
              <h4 className="font-semibold text-forest uppercase mb-1">Assigned Projects</h4>
              {Array.isArray(staffModal.assignedProjects) && staffModal.assignedProjects.length > 0 ? (
                <div className="space-y-1">
                  {staffModal.assignedProjects.map((p: Record<string, unknown>) => (
                    <div key={String(p.projectCode)} className="border-b py-1 flex justify-between">
                      <span>{String(p.projectName)} ({String(p.projectCode)})</span>
                      <Badge variant="forest" size="sm">{String(p.status)}</Badge>
                    </div>
                  ))}
                </div>
              ) : <p className="text-ink-muted">No active project assignments.</p>}
            </div>
            <div>
              <h4 className="font-semibold text-forest uppercase mb-1">Profile Audit History</h4>
              {Array.isArray(staffModal.auditHistory) && staffModal.auditHistory.length > 0 ? (
                <div className="space-y-1 max-h-36 overflow-y-auto">
                  {staffModal.auditHistory.map((h: Record<string, unknown>, idx: number) => (
                    <div key={idx} className="border-b py-1 flex justify-between">
                      <span>{String(h.fieldName)}: {String(h.oldValue || "—")} → {String(h.newValue || "—")} (by {String(h.changedBy)})</span>
                      <span className="text-ink-muted">{new Date(String(h.createdAt)).toLocaleDateString("en-IN")}</span>
                    </div>
                  ))}
                </div>
              ) : <p className="text-ink-muted">No profile changes recorded yet.</p>}
            </div>
          </div>
        </div>
      )}

      {expenseDetails && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <div className="bg-white border border-border-warm rounded-sm max-w-lg w-full p-6 space-y-4 shadow-xl max-h-[85vh] overflow-y-auto text-xs">
            <div className="flex justify-between items-start">
              <div>
                <span className="font-mono font-bold text-terracotta-dark">{String(expenseDetails.expenseReference)}</span>
                <h3 className="font-serif text-lg font-bold text-forest">{String(expenseDetails.title || expenseDetails.category)}</h3>
              </div>
              <button type="button" onClick={() => setExpenseDetails(null)}><X className="w-4 h-4" /></button>
            </div>
            <div className="grid grid-cols-2 gap-2 bg-cream/40 p-3 rounded-xs">
              <div><span className="text-ink-muted block">Staff</span><strong>{String(expenseDetails.staffName || expenseDetails.submittedBy)} ({String(expenseDetails.staffCode || "Admin")})</strong></div>
              <div><span className="text-ink-muted block">Project</span><strong>{String(expenseDetails.projectName)} ({String(expenseDetails.projectCode)})</strong></div>
              <div><span className="text-ink-muted block">Amount</span><strong>₹{Number(expenseDetails.amount || 0).toLocaleString("en-IN")}</strong></div>
              <div><span className="text-ink-muted block">Status</span><strong>{String(expenseDetails.status)}</strong></div>
            </div>
            <p><strong className="text-forest">Description:</strong> {String(expenseDetails.description)}</p>
            {Array.isArray(expenseDetails.attachments) && expenseDetails.attachments.length > 0 && (
              <div className="space-y-1">
                <strong className="text-forest block">Supporting Documents:</strong>
                {expenseDetails.attachments.map((att: Record<string, unknown>) => (
                  <Button
                    key={String(att.id)}
                    size="sm"
                    variant="outline"
                    onClick={async () => {
                      const blob = await downloadAttachmentBlob(token, `/admin/collection/expenses/${expenseDetails.id}/attachments/${att.id}`);
                      const url = URL.createObjectURL(blob);
                      const a = document.createElement("a");
                      a.href = url;
                      a.download = String(att.originalFilename || "receipt");
                      a.click();
                      URL.revokeObjectURL(url);
                    }}
                  >
                    Download {String(att.originalFilename)}
                  </Button>
                ))}
              </div>
            )}
            {Array.isArray(expenseDetails.history) && expenseDetails.history.length > 0 && (
              <div className="space-y-1">
                <strong className="text-forest block">Audit Timeline:</strong>
                {expenseDetails.history.map((h: Record<string, unknown>, idx: number) => (
                  <div key={idx} className="border-b py-1 flex justify-between">
                    <span>{String(h.toStatus)} by {String(h.actorUsername)} {h.notes ? `— ${String(h.notes)}` : ""}</span>
                    <span className="text-ink-muted">{new Date(String(h.createdAt)).toLocaleDateString("en-IN")}</span>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}

      {qrModal && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <div className="bg-white border-2 border-forest rounded-sm max-w-md w-full p-6 space-y-4 text-center shadow-xl">
            <div className="flex justify-between items-center print:hidden">
              <span className="text-xs font-semibold text-ink-muted">Staff QR Card</span>
              <button type="button" onClick={() => setQrModal(null)}><X className="w-4 h-4" /></button>
            </div>
            <div className="border border-border-warm p-5 rounded-xs bg-cream/30 space-y-3">
              <p className="font-serif text-sm font-bold text-forest uppercase">MAHAVEER EDUCATIONAL &amp; CHARITABLE TRUST</p>
              <div>
                <p className="font-serif text-lg font-bold text-ink">{String(qrModal.staff.fullName)}</p>
                <p className="text-xs text-ink-muted">{String(qrModal.staff.designation)}</p>
                <p className="font-mono text-xs font-bold text-terracotta-dark">{String(qrModal.staff.staffCode)}</p>
              </div>
              <div className="flex justify-center py-2">
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img src={qrModal.imgUrl} alt="Staff QR" className="w-48 h-48 border border-border-warm bg-white p-2" />
              </div>
              <p className="text-xs font-bold uppercase tracking-widest text-forest">Scan to Donate</p>
              <p className="text-[10px] font-mono break-all text-ink-muted">{String(qrModal.staff.qrDonationUrl || "")}</p>
            </div>
            <div className="flex flex-wrap gap-2 justify-center print:hidden">
              <a href={qrModal.imgUrl} download={`${String(qrModal.staff.staffCode)}-qr.png`} className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-semibold bg-forest text-white rounded-xs">
                <Download className="w-3.5 h-3.5" /> Download PNG
              </a>
              <Button variant="outline" size="sm" onClick={() => window.print()} className="gap-1.5">
                <Printer className="w-3.5 h-3.5" /> Print Card
              </Button>
              <Button variant="outline" size="sm" onClick={() => setQrModal(null)}>Close</Button>
            </div>
          </div>
        </div>
      )}

      {editProject && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <div className="bg-white border border-border-warm rounded-sm max-w-lg w-full p-6 space-y-4 shadow-xl">
            <div className="flex justify-between items-center">
              <h3 className="font-serif text-lg font-bold text-forest">Edit Project {String(editProject.projectCode)}</h3>
              <button type="button" onClick={() => setEditProject(null)}><X className="w-4 h-4" /></button>
            </div>
            <form
              onSubmit={async (e) => {
                e.preventDefault();
                setErr(null);
                try {
                  await adminUpdateProject(token, Number(editProject.id), {
                    name: String(editProject.name || ""),
                    description: String(editProject.description || ""),
                    objective: String(editProject.objective || ""),
                    fundingTarget: editProject.fundingTarget ? Number(editProject.fundingTarget) : null,
                    startDate: editProject.startDate || null,
                    endDate: editProject.endDate || null,
                    programmeCode: String(editProject.programmeCode || "EDUCATION_LEARNING"),
                    publicVisible: Boolean(editProject.publicVisible),
                  });
                  setMsg(`Updated project ${String(editProject.projectCode)}`);
                  setEditProject(null);
                  await refreshAll(token);
                } catch (ex) { setErr(ex instanceof Error ? ex.message : "Failed to update project"); }
              }}
              className="space-y-3"
            >
              <Input placeholder="Project Name" value={String(editProject.name || "")} onChange={(e) => setEditProject({ ...editProject, name: e.target.value })} required />
              <Input placeholder="Purpose / Objective" value={String(editProject.objective || "")} onChange={(e) => setEditProject({ ...editProject, objective: e.target.value })} />
              <Input placeholder="Description" value={String(editProject.description || "")} onChange={(e) => setEditProject({ ...editProject, description: e.target.value })} />
              <div className="grid grid-cols-2 gap-3">
                <Input type="number" placeholder="Funding Target" value={String(editProject.fundingTarget || "")} onChange={(e) => setEditProject({ ...editProject, fundingTarget: e.target.value })} />
                <Input placeholder="Programme Code" value={String(editProject.programmeCode || "")} onChange={(e) => setEditProject({ ...editProject, programmeCode: e.target.value })} />
                <Input type="date" value={String(editProject.startDate || "")} onChange={(e) => setEditProject({ ...editProject, startDate: e.target.value })} />
                <Input type="date" value={String(editProject.endDate || "")} onChange={(e) => setEditProject({ ...editProject, endDate: e.target.value })} />
              </div>
              <label className="flex items-center gap-2 text-xs text-ink">
                <input type="checkbox" checked={Boolean(editProject.publicVisible)} onChange={(e) => setEditProject({ ...editProject, publicVisible: e.target.checked })} />
                <span>Publicly Visible on Donation Pages</span>
              </label>
              <div className="flex justify-end gap-2 pt-2">
                <Button type="button" variant="outline" size="sm" onClick={() => setEditProject(null)}>Cancel</Button>
                <Button type="submit" variant="primary" size="sm">Save Project Changes</Button>
              </div>
            </form>
          </div>
        </div>
      )}

      {projectDetails && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <div className="bg-white border border-border-warm rounded-sm max-w-2xl w-full max-h-[85vh] overflow-y-auto p-6 space-y-4 shadow-xl">
            <div className="flex justify-between items-center border-b pb-2">
              <div>
                <span className="font-mono text-xs text-terracotta-dark font-bold">{String(projectDetails.projectCode)}</span>
                <h3 className="font-serif text-lg font-bold text-forest">{String(projectDetails.name)}</h3>
              </div>
              <button type="button" onClick={() => setProjectDetails(null)}><X className="w-4 h-4" /></button>
            </div>
            {Boolean(projectDetails.summary) && (() => {
              const s = projectDetails.summary as Record<string, number>;
              return (
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 text-xs">
                  <div className="p-2.5 bg-cream rounded-xs"><span className="text-ink-muted block">Online Verified</span><strong>₹{Number(s.onlineVerifiedTotal || 0).toLocaleString("en-IN")}</strong></div>
                  <div className="p-2.5 bg-cream rounded-xs"><span className="text-ink-muted block">Cash Verified</span><strong>₹{Number(s.cashVerifiedTotal || 0).toLocaleString("en-IN")}</strong></div>
                  <div className="p-2.5 bg-cream rounded-xs"><span className="text-ink-muted block">Approved Expenses</span><strong>₹{Number(s.approvedExpensesTotal || 0).toLocaleString("en-IN")}</strong></div>
                  <div className="p-2.5 bg-cream rounded-xs"><span className="text-ink-muted block">Available Balance</span><strong className="text-forest">₹{Number(s.availableProjectBalance || 0).toLocaleString("en-IN")}</strong></div>
                </div>
              );
            })()}
            <div className="space-y-2">
              <h4 className="font-semibold text-xs text-forest uppercase">Recent Project Transactions</h4>
              {(() => {
                const tx = (projectDetails.transactions || {}) as { onlineDonations?: Array<Record<string, unknown>>; cashCollections?: Array<Record<string, unknown>> };
                const online = tx.onlineDonations || [];
                const cash = tx.cashCollections || [];
                return (
                  <div className="text-xs space-y-1">
                    {online.length === 0 && cash.length === 0 ? (
                      <p className="text-ink-muted">No transactions recorded for this project yet.</p>
                    ) : (
                      <>
                        {online.map((d) => (
                          <div key={String(d.reference)} className="flex justify-between border-b py-1">
                            <span>[Online] {String(d.reference)} — {String(d.donorName)} ({String(d.staffCode || "Direct")})</span>
                            <span>₹{Number(d.amount || 0).toLocaleString("en-IN")} ({String(d.status)})</span>
                          </div>
                        ))}
                        {cash.map((c) => (
                          <div key={String(c.reference)} className="flex justify-between border-b py-1">
                            <span>[Cash] {String(c.reference)} — {String(c.donorName)} ({String(c.staffCode)})</span>
                            <span>₹{Number(c.amount || 0).toLocaleString("en-IN")} ({String(c.status)})</span>
                          </div>
                        ))}
                      </>
                    )}
                  </div>
                );
              })()}
            </div>
          </div>
        </div>
      )}

      {paymentDetail && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <div className="bg-white rounded-sm max-w-2xl w-full max-h-[85vh] overflow-y-auto p-5 sm:p-6 space-y-4">
            <div className="flex items-start justify-between gap-2">
              <div className="min-w-0">
                <h3 className="font-serif text-lg font-bold text-forest break-all">{String(paymentDetail.donationReference)}</h3>
                <p className="text-xs text-ink-muted">Complete Payment Intelligence Record</p>
              </div>
              <Button size="sm" variant="outline" onClick={() => setPaymentDetail(null)}><X className="w-4 h-4" /></Button>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
              {[
                ["Donor Name", paymentDetail.donorName],
                ["Donor Phone", paymentDetail.donorPhone],
                ["Donor Email", paymentDetail.donorEmail],
                ["Actual Payer UPI ID", paymentDetail.payerUpiId],
                ["Payment Method", paymentDetail.paymentMethodType || paymentDetail.paymentMethod],
                ["UPI Channel", paymentDetail.upiChannel],
                ["Amount", `₹${Number(paymentDetail.amount || 0).toLocaleString("en-IN")} ${String(paymentDetail.currency || "INR")}`],
                ["Payment Status", paymentDetail.status],
                ["Cashfree Order ID", paymentDetail.cfOrderId || paymentDetail.providerOrderId],
                ["Cashfree Payment ID", paymentDetail.providerPaymentId],
                ["UTR / Bank Reference", paymentDetail.bankReference],
                ["Payment Timestamp", paymentDetail.paymentTimestamp ? new Date(String(paymentDetail.paymentTimestamp)).toLocaleString("en-IN") : null],
                ["Associated Staff", paymentDetail.staffName],
                ["Staff Code", paymentDetail.staffCode],
                ["Collection Project", paymentDetail.projectName],
                ["Collection Project Code", paymentDetail.projectCode],
                ["Programme", paymentDetail.programmeName],
                ["Donation Purpose", paymentDetail.purpose],
              ].map(([label, val]) => (
                <div key={String(label)} className="p-2.5 bg-cream/60 rounded-xs border border-border-warm/50 min-w-0">
                  <span className="text-[11px] text-ink-muted block">{String(label)}</span>
                  <strong className="text-forest break-words break-all">
                    {val !== null && val !== undefined && String(val).trim() !== "" ? String(val) : "Not provided by payment provider"}
                  </strong>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
