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
  type LedgerFilterParams,
} from "@/lib/collection-api";
import { ArrowLeft, Download, CheckCircle2, QrCode, Copy, Printer, Edit3, Eye, X } from "lucide-react";

type Tab = "overview" | "staff" | "projects" | "cash" | "expenses";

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
  const [msg, setMsg] = useState<string | null>(null);
  const [err, setErr] = useState<string | null>(null);

  // Forms
  const [newStaff, setNewStaff] = useState({ username: "", email: "", password: "", fullName: "", designation: "Field Coordinator", branchName: "Balangir" });
  const [newProject, setNewProject] = useState({ name: "", description: "", objective: "", fundingTarget: "", programmeCode: "EDUCATION_LEARNING" });
  const [assignProjId, setAssignProjId] = useState("");
  const [assignStaffId, setAssignStaffId] = useState("");
  const [expForm, setExpForm] = useState({ projectId: "", category: "PROGRAMME", description: "", amount: "" });
  const [depForm, setDepForm] = useState({ amount: "", bankAccountLabel: "SBI Balangir Main", bankReference: "" });

  // Filters & Modals
  const [projectSearch, setProjectSearch] = useState("");
  const [projectStatusFilter, setProjectStatusFilter] = useState("ALL");
  const [ledgerFilters, setLedgerFilters] = useState<LedgerFilterParams>({});
  const [qrModal, setQrModal] = useState<{ staff: Record<string, unknown>; imgUrl: string } | null>(null);
  const [editProject, setEditProject] = useState<Record<string, unknown> | null>(null);
  const [projectDetails, setProjectDetails] = useState<Record<string, unknown> | null>(null);

  const refreshAll = async (jwt: string, lFilters: LedgerFilterParams = ledgerFilters) => {
    try {
      const [sum, st, sr, pr, asgn, cc, hnd, exp, dep, ldg] = await Promise.all([
        adminCollectionSummary(jwt),
        adminListStaff(jwt),
        adminStaffReports(jwt),
        adminListProjects(jwt),
        adminListAssignments(jwt),
        adminListCashCollections(jwt),
        adminListHandovers(jwt),
        adminListExpenses(jwt),
        adminListDeposits(jwt),
        adminListLedger(jwt, lFilters),
      ]);
      setSummary(sum);
      setStaff(st);
      setStaffReports(sr);
      setProjects(pr);
      setAssignments(asgn);
      setCashList(cc);
      setHandovers(hnd);
      setExpenses(exp);
      setDeposits(dep);
      setLedger(ldg);
    } catch (ex) {
      setErr(ex instanceof Error ? ex.message : "Failed to load collection data");
    }
  };

  useEffect(() => {
    if (!token) return;
    let active = true;
    Promise.all([
      adminCollectionSummary(token),
      adminListStaff(token),
      adminStaffReports(token),
      adminListProjects(token),
      adminListAssignments(token),
      adminListCashCollections(token),
      adminListHandovers(token),
      adminListExpenses(token),
      adminListDeposits(token),
      adminListLedger(token),
    ])
      .then(([sum, st, sr, pr, asgn, cc, hnd, exp, dep, ldg]) => {
        if (!active) return;
        setSummary(sum);
        setStaff(st);
        setStaffReports(sr);
        setProjects(pr);
        setAssignments(asgn);
        setCashList(cc);
        setHandovers(hnd);
        setExpenses(exp);
        setDeposits(dep);
        setLedger(ldg);
      })
      .catch((ex) => {
        if (active) setErr(ex instanceof Error ? ex.message : "Failed to load collection data");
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
          <Button variant="outline" size="sm" onClick={handleExportCsv} className="gap-1.5">
            <Download className="w-4 h-4" /> Export Ledger CSV
          </Button>
        </div>

        {err && <div role="alert" className="p-3 bg-red-50 border border-red-200 text-xs text-red-700 rounded-xs">{err}</div>}
        {msg && (
          <div className="p-3 bg-emerald-50 border border-emerald-200 text-xs text-emerald-800 rounded-xs flex items-center gap-2">
            <CheckCircle2 className="w-4 h-4" /> {msg}
          </div>
        )}

        <div className="flex flex-wrap gap-2 border-b border-border-warm pb-3">
          {(["overview", "staff", "projects", "cash", "expenses"] as Tab[]).map((t) => (
            <Button key={t} variant={tab === t ? "primary" : "outline"} size="sm" onClick={() => setTab(t)}>
              {t === "overview" ? "Overview & Ledger" : t === "staff" ? "Staff & QR" : t === "projects" ? "Projects & Assignments" : t === "cash" ? "Cash & Handovers" : "Expenses & Deposits"}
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
                <div className="flex flex-wrap gap-2 items-center">
                  <Input
                    placeholder="Project Code"
                    value={ledgerFilters.projectCode || ""}
                    onChange={(e) => setLedgerFilters({ ...ledgerFilters, projectCode: e.target.value })}
                    className="w-36 h-8 text-xs"
                  />
                  <Input
                    placeholder="Staff Code"
                    value={ledgerFilters.staffCode || ""}
                    onChange={(e) => setLedgerFilters({ ...ledgerFilters, staffCode: e.target.value })}
                    className="w-32 h-8 text-xs"
                  />
                  <Input
                    placeholder="Event Type"
                    value={ledgerFilters.eventType || ""}
                    onChange={(e) => setLedgerFilters({ ...ledgerFilters, eventType: e.target.value })}
                    className="w-40 h-8 text-xs"
                  />
                  <Input
                    type="date"
                    value={ledgerFilters.dateFrom || ""}
                    onChange={(e) => setLedgerFilters({ ...ledgerFilters, dateFrom: e.target.value })}
                    className="w-36 h-8 text-xs"
                  />
                  <Input
                    type="date"
                    value={ledgerFilters.dateTo || ""}
                    onChange={(e) => setLedgerFilters({ ...ledgerFilters, dateTo: e.target.value })}
                    className="w-36 h-8 text-xs"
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
                        <td className="py-2 font-mono">{String(l.entryReference)}</td>
                        <td>{String(l.eventType)}</td>
                        <td className="font-semibold">₹{Number(l.amount || 0).toLocaleString("en-IN")}</td>
                        <td>{String(l.projectCode || "—")}</td>
                        <td>{String(l.staffCode || "—")}</td>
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
                            const nextStatus = s.status === "ACTIVE" ? "SUSPENDED" : "ACTIVE";
                            if (!window.confirm(`Change status of ${String(s.staffCode)} to ${nextStatus}?`)) return;
                            await adminUpdateStaffStatus(token, Number(s.id), nextStatus);
                            setMsg(`Updated ${String(s.staffCode)} to ${nextStatus}`);
                            await refreshAll(token);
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
                <Button variant="primary" onClick={async () => {
                  if (!assignProjId || !assignStaffId) return;
                  setErr(null);
                  try {
                    await adminAssignStaff(token, Number(assignProjId), Number(assignStaffId));
                    setMsg("Assigned staff to project.");
                    await refreshAll(token);
                  } catch (ex) { setErr(ex instanceof Error ? ex.message : "Assignment failed"); }
                }}>Assign</Button>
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
                                await refreshAll(token);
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
                                await refreshAll(token);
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
              <h2 className="font-serif text-lg font-bold text-forest">Submit Project Expense</h2>
              <form
                onSubmit={async (e) => {
                  e.preventDefault();
                  await adminSubmitExpense(token, { ...expForm, projectId: Number(expForm.projectId), amount: Number(expForm.amount) });
                  setMsg("Submitted expense for Finance Officer approval.");
                  await refreshAll(token);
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
                <Button type="submit" variant="primary" className="sm:col-span-4 sm:w-fit">Submit Expense</Button>
              </form>
              <table className="w-full text-xs text-left mt-4">
                <thead><tr className="border-b"><th className="py-2">Ref</th><th>Project</th><th>Description</th><th>Amount</th><th>Status</th><th>Actions</th></tr></thead>
                <tbody>
                  {expenses.map((ex) => (
                    <tr key={String(ex.id)} className="border-b border-border-warm/40">
                      <td className="py-2 font-mono">{String(ex.expenseReference)}</td>
                      <td>{String(ex.projectName)}</td>
                      <td>{String(ex.description)}</td>
                      <td>₹{Number(ex.amount || 0).toLocaleString("en-IN")}</td>
                      <td><Badge variant={ex.status === "APPROVED" ? "forest" : "neutral"} size="sm">{String(ex.status)}</Badge></td>
                      <td className="flex gap-1 py-1.5">
                        {ex.status === "PENDING_APPROVAL" && (
                          <>
                            <Button size="sm" variant="primary" onClick={async () => { await adminDecideExpense(token, Number(ex.id), true, "NEFT-MANUAL"); await refreshAll(token); }}>Approve</Button>
                            <Button size="sm" variant="outline" onClick={async () => { await adminDecideExpense(token, Number(ex.id), false, undefined, "Declined"); await refreshAll(token); }}>Reject</Button>
                          </>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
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
      </Container>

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
    </div>
  );
}
