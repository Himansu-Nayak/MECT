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
  adminListProjects,
  adminCreateProject,
  adminAssignStaff,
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
} from "@/lib/collection-api";
import { ArrowLeft, Download, CheckCircle2 } from "lucide-react";

type Tab = "overview" | "staff" | "projects" | "cash" | "expenses";

export default function AdminCollectionPage() {
  const { token, isAuthenticated, isLoading } = useAdminAuth();
  const [tab, setTab] = useState<Tab>("overview");
  const [summary, setSummary] = useState<Record<string, number>>({});
  const [staff, setStaff] = useState<Array<Record<string, unknown>>>([]);
  const [projects, setProjects] = useState<Array<Record<string, unknown>>>([]);
  const [cashList, setCashList] = useState<Array<Record<string, unknown>>>([]);
  const [handovers, setHandovers] = useState<Array<Record<string, unknown>>>([]);
  const [expenses, setExpenses] = useState<Array<Record<string, unknown>>>([]);
  const [deposits, setDeposits] = useState<Array<Record<string, unknown>>>([]);
  const [ledger, setLedger] = useState<Array<Record<string, unknown>>>([]);
  const [msg, setMsg] = useState<string | null>(null);
  const [err, setErr] = useState<string | null>(null);

  // Forms
  const [newStaff, setNewStaff] = useState({ username: "", email: "", password: "", fullName: "", designation: "Field Coordinator", branchName: "Balangir" });
  const [newProject, setNewProject] = useState({ name: "", fundingTarget: "", programmeCode: "EDUCATION_LEARNING" });
  const [assignProjId, setAssignProjId] = useState("");
  const [assignStaffId, setAssignStaffId] = useState("");
  const [expForm, setExpForm] = useState({ projectId: "", category: "PROGRAMME", description: "", amount: "" });
  const [depForm, setDepForm] = useState({ amount: "", bankAccountLabel: "SBI Balangir Main", bankReference: "" });

  const refreshAll = async (jwt: string) => {
    try {
      const [sum, st, pr, ca, hn, ex, dp, ld] = await Promise.all([
        adminCollectionSummary(jwt),
        adminListStaff(jwt),
        adminListProjects(jwt),
        adminListCashCollections(jwt),
        adminListHandovers(jwt),
        adminListExpenses(jwt),
        adminListDeposits(jwt),
        adminListLedger(jwt),
      ]);
      setSummary(sum);
      setStaff(st);
      setProjects(pr);
      setCashList(ca);
      setHandovers(hn);
      setExpenses(ex);
      setDeposits(dp);
      setLedger(ld);
    } catch (e) {
      setErr(e instanceof Error ? e.message : "Failed to load collection data.");
    }
  };

  useEffect(() => {
    if (!token) return;
    let active = true;
    Promise.all([
      adminCollectionSummary(token),
      adminListStaff(token),
      adminListProjects(token),
      adminListCashCollections(token),
      adminListHandovers(token),
      adminListExpenses(token),
      adminListDeposits(token),
      adminListLedger(token),
    ])
      .then(([sum, st, pr, ca, hn, ex, dp, ld]) => {
        if (!active) return;
        setSummary(sum);
        setStaff(st);
        setProjects(pr);
        setCashList(ca);
        setHandovers(hn);
        setExpenses(ex);
        setDeposits(dp);
        setLedger(ld);
      })
      .catch((e) => {
        if (active) setErr(e instanceof Error ? e.message : "Failed to load collection data.");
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
    const csv = await downloadLedgerCsv(token);
    const blob = new Blob([csv], { type: "text/csv" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = "mect-financial-ledger.csv";
    a.click();
  };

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

        {err && <div className="p-3 bg-red-50 border border-red-200 text-xs text-red-700 rounded-xs">{err}</div>}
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
            <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
              <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Total Verified Donations</span><strong className="text-xl font-serif text-forest">₹{Number(summary.totalVerifiedDonations || 0).toLocaleString("en-IN")}</strong></Card>
              <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Online Verified</span><strong className="text-xl font-serif text-forest">₹{Number(summary.onlineVerifiedTotal || 0).toLocaleString("en-IN")}</strong></Card>
              <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Cash Verified</span><strong className="text-xl font-serif text-forest">₹{Number(summary.cashVerifiedTotal || 0).toLocaleString("en-IN")}</strong></Card>
              <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Available Net Balance</span><strong className="text-xl font-serif text-terracotta-dark">₹{Number(summary.availableNetBalance || 0).toLocaleString("en-IN")}</strong></Card>
            </div>
            <Card className="p-5 bg-white space-y-3">
              <h2 className="font-serif text-lg font-bold text-forest">Immutable Financial Ledger</h2>
              <div className="overflow-x-auto">
                <table className="w-full text-xs text-left">
                  <thead><tr className="border-b"><th className="py-2">Ref</th><th>Event</th><th>Amount</th><th>Project</th><th>Staff</th><th>Actor</th></tr></thead>
                  <tbody>
                    {ledger.map((l, i) => (
                      <tr key={i} className="border-b border-border-warm/40">
                        <td className="py-2 font-mono">{String(l.entryReference)}</td>
                        <td>{String(l.eventType)}</td>
                        <td className="font-semibold">₹{Number(l.amount || 0).toLocaleString("en-IN")}</td>
                        <td>{String(l.projectCode || "—")}</td>
                        <td>{String(l.staffCode || "—")}</td>
                        <td>{String(l.actorUsername)}</td>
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
            <Card className="p-5 bg-white overflow-x-auto">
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
                      <td className="flex gap-1 py-1.5">
                        <Button size="sm" variant="outline" onClick={async () => { await adminRegenerateQr(token, Number(s.id)); await refreshAll(token); }}>Regen QR</Button>
                        <Button size="sm" variant="outline" onClick={async () => { await adminUpdateStaffStatus(token, Number(s.id), s.status === "ACTIVE" ? "SUSPENDED" : "ACTIVE"); await refreshAll(token); }}>
                          {s.status === "ACTIVE" ? "Suspend" : "Activate"}
                        </Button>
                      </td>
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
                  const res = await adminCreateProject(token, {
                    name: newProject.name,
                    fundingTarget: newProject.fundingTarget ? Number(newProject.fundingTarget) : null,
                    programmeCode: newProject.programmeCode,
                    status: "ACTIVE",
                  });
                  setMsg(`Created project ${res.projectCode}`);
                  setNewProject({ name: "", fundingTarget: "", programmeCode: "EDUCATION_LEARNING" });
                  await refreshAll(token);
                }}
                className="grid grid-cols-1 sm:grid-cols-4 gap-3"
              >
                <Input placeholder="Project Name (e.g. Hanuman Murti)" value={newProject.name} onChange={(e) => setNewProject({ ...newProject, name: e.target.value })} required />
                <Input type="number" placeholder="Funding Target (INR)" value={newProject.fundingTarget} onChange={(e) => setNewProject({ ...newProject, fundingTarget: e.target.value })} />
                <Input placeholder="Programme Code" value={newProject.programmeCode} onChange={(e) => setNewProject({ ...newProject, programmeCode: e.target.value })} />
                <Button type="submit" variant="primary">Create Active Project</Button>
              </form>
            </Card>
            <Card className="p-5 bg-white space-y-3">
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
                  await adminAssignStaff(token, Number(assignProjId), Number(assignStaffId));
                  setMsg("Assigned staff to project.");
                }}>Assign</Button>
              </div>
            </Card>
          </div>
        )}

        {tab === "cash" && (
          <div className="space-y-6">
            <Card className="p-5 bg-white space-y-3 overflow-x-auto">
              <h2 className="font-serif text-lg font-bold text-forest">Cash Collections</h2>
              <table className="w-full text-xs text-left">
                <thead><tr className="border-b"><th className="py-2">Ref</th><th>Staff</th><th>Donor</th><th>Amount</th><th>Status</th><th>Action</th></tr></thead>
                <tbody>
                  {cashList.map((c) => (
                    <tr key={String(c.id)} className="border-b border-border-warm/40">
                      <td className="py-2 font-mono">{String(c.collectionReference)}</td>
                      <td>{String(c.staffName)}</td>
                      <td>{String(c.donorName)}</td>
                      <td>₹{Number(c.amount || 0).toLocaleString("en-IN")}</td>
                      <td>{String(c.status)}</td>
                      <td className="flex gap-1 py-1">
                        {c.status !== "VERIFIED" && c.status !== "REJECTED" && (
                          <Button size="sm" variant="primary" onClick={async () => { await adminVerifyCash(token, Number(c.id), true); await refreshAll(token); }}>Verify</Button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </Card>
            <Card className="p-5 bg-white space-y-3 overflow-x-auto">
              <h2 className="font-serif text-lg font-bold text-forest">Cash Handovers</h2>
              <table className="w-full text-xs text-left">
                <thead><tr className="border-b"><th className="py-2">Ref</th><th>Staff</th><th>Expected</th><th>Received</th><th>Status</th><th>Action</th></tr></thead>
                <tbody>
                  {handovers.map((h) => (
                    <tr key={String(h.id)} className="border-b border-border-warm/40">
                      <td className="py-2 font-mono">{String(h.handoverReference)}</td>
                      <td>{String(h.staffName)}</td>
                      <td>₹{Number(h.expectedAmount || 0).toLocaleString("en-IN")}</td>
                      <td>{h.receivedAmount != null ? `₹${Number(h.receivedAmount).toLocaleString("en-IN")}` : "—"}</td>
                      <td>{String(h.status)}</td>
                      <td>
                        {h.status === "SUBMITTED" && (
                          <Button size="sm" variant="primary" onClick={async () => { await adminReceiveHandover(token, Number(h.id), Number(h.expectedAmount), "Confirmed"); await refreshAll(token); }}>
                            Confirm Full Receipt
                          </Button>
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
                  setMsg("Expense submitted for approval.");
                  await refreshAll(token);
                }}
                className="grid grid-cols-1 sm:grid-cols-4 gap-3"
              >
                <select value={expForm.projectId} onChange={(e) => setExpForm({ ...expForm, projectId: e.target.value })} className="h-10 px-3 text-xs border border-border-warm rounded-xs" required>
                  <option value="">Select Project</option>
                  {projects.map((p) => <option key={String(p.id)} value={String(p.id)}>{String(p.name)}</option>)}
                </select>
                <Input placeholder="Description" value={expForm.description} onChange={(e) => setExpForm({ ...expForm, description: e.target.value })} required />
                <Input type="number" placeholder="Amount (INR)" value={expForm.amount} onChange={(e) => setExpForm({ ...expForm, amount: e.target.value })} required />
                <Button type="submit" variant="primary">Submit Expense</Button>
              </form>
              <div className="overflow-x-auto pt-2">
                <table className="w-full text-xs text-left">
                  <thead><tr className="border-b"><th className="py-2">Ref</th><th>Project</th><th>Description</th><th>Amount</th><th>Status</th><th>Action</th></tr></thead>
                  <tbody>
                    {expenses.map((ex) => (
                      <tr key={String(ex.id)} className="border-b border-border-warm/40">
                        <td className="py-2 font-mono">{String(ex.expenseReference)}</td>
                        <td>{String(ex.projectName)}</td>
                        <td>{String(ex.description)}</td>
                        <td>₹{Number(ex.amount || 0).toLocaleString("en-IN")}</td>
                        <td>{String(ex.status)}</td>
                        <td>
                          {ex.status === "PENDING_APPROVAL" && (
                            <Button size="sm" variant="primary" onClick={async () => { await adminDecideExpense(token, Number(ex.id), true, "APPROVED-BY-FINANCE"); await refreshAll(token); }}>Approve</Button>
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
                  setMsg("Bank deposit recorded.");
                  await refreshAll(token);
                }}
                className="grid grid-cols-1 sm:grid-cols-4 gap-3"
              >
                <Input type="number" placeholder="Amount (INR)" value={depForm.amount} onChange={(e) => setDepForm({ ...depForm, amount: e.target.value })} required />
                <Input placeholder="Bank Account" value={depForm.bankAccountLabel} onChange={(e) => setDepForm({ ...depForm, bankAccountLabel: e.target.value })} required />
                <Input placeholder="Bank Slip / Ref" value={depForm.bankReference} onChange={(e) => setDepForm({ ...depForm, bankReference: e.target.value })} required />
                <Button type="submit" variant="primary">Record Deposit</Button>
              </form>
              <div className="overflow-x-auto pt-2">
                <table className="w-full text-xs text-left">
                  <thead><tr className="border-b"><th className="py-2">Ref</th><th>Amount</th><th>Bank Ref</th><th>Reconciled</th><th>Action</th></tr></thead>
                  <tbody>
                    {deposits.map((d) => (
                      <tr key={String(d.id)} className="border-b border-border-warm/40">
                        <td className="py-2 font-mono">{String(d.depositReference)}</td>
                        <td>₹{Number(d.amount || 0).toLocaleString("en-IN")}</td>
                        <td>{String(d.bankReference)}</td>
                        <td>{d.reconciled ? "YES" : "NO"}</td>
                        <td>{!d.reconciled && <Button size="sm" variant="outline" onClick={async () => { await adminReconcileDeposit(token, Number(d.id)); await refreshAll(token); }}>Reconcile</Button>}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </Card>
          </div>
        )}
      </Container>
    </div>
  );
}
