"use client";

import React, { useEffect, useState, useCallback } from "react";
import { useAdminAuth } from "@/context/AdminAuthContext";
import { AdminPageHeader } from "@/components/admin/AdminPageHeader";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { Input } from "@/components/ui/Input";
import { adminListExpenses, adminDecideExpense, adminPayExpense, adminListProjects, adminSubmitExpense } from "@/lib/collection-api";

export default function AdminWorkforceExpensesPage() {
  const { token } = useAdminAuth();
  const [expenses, setExpenses] = useState<Array<Record<string, unknown>>>([]);
  const [projects, setProjects] = useState<Array<Record<string, unknown>>>([]);
  const [filter, setFilter] = useState("ALL");
  const [expForm, setExpForm] = useState({ projectId: "", category: "Field operations", description: "", amount: "" });
  const [msg, setMsg] = useState<string | null>(null);
  const [err, setErr] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!token) return;
    try {
      const [e, p] = await Promise.all([adminListExpenses(token), adminListProjects(token)]);
      setExpenses(e); setProjects(p);
    } catch (ex) { setErr(ex instanceof Error ? ex.message : "Failed to load expenses"); }
  }, [token]);

  useEffect(() => {
    if (!token) return;
    let active = true;
    Promise.all([adminListExpenses(token), adminListProjects(token)])
      .then(([e, p]) => { if (active) { setExpenses(e); setProjects(p); } })
      .catch((ex) => { if (active) setErr(ex instanceof Error ? ex.message : "Failed to load expenses"); });
    return () => { active = false; };
  }, [token]);

  const visible = expenses.filter((e) => filter === "ALL" || String(e.status) === filter);

  return (
    <div className="space-y-6">
      <AdminPageHeader title="Staff Expenses & Approvals" description="Review staff expense claims, approve/reject within project balances, and mark payouts." error={err} message={msg} />
      <Card className="p-4 sm:p-5 bg-white space-y-3">
        <h2 className="font-serif text-lg font-bold text-forest">Record Admin Expense</h2>
        <form
          className="grid grid-cols-1 sm:grid-cols-4 gap-3"
          onSubmit={async (e) => {
            e.preventDefault();
            if (!token || !expForm.projectId) return;
            setErr(null); setMsg(null);
            try {
              await adminSubmitExpense(token, { projectId: Number(expForm.projectId), category: expForm.category, description: expForm.description, amount: Number(expForm.amount) });
              setExpForm({ projectId: "", category: "Field operations", description: "", amount: "" });
              setMsg("Expense recorded.");
              await load();
            } catch (ex) { setErr(ex instanceof Error ? ex.message : "Failed"); }
          }}
        >
          <select aria-label="Project" required value={expForm.projectId} onChange={(e) => setExpForm({ ...expForm, projectId: e.target.value })} className="h-9 text-xs border border-border-warm rounded-xs px-2 bg-white">
            <option value="">Select Project...</option>
            {projects.map((p) => <option key={String(p.id)} value={String(p.id)}>{String(p.projectCode)} — {String(p.name)}</option>)}
          </select>
          <Input placeholder="Category" required value={expForm.category} onChange={(e) => setExpForm({ ...expForm, category: e.target.value })} />
          <Input placeholder="Description" required value={expForm.description} onChange={(e) => setExpForm({ ...expForm, description: e.target.value })} />
          <div className="flex gap-2">
            <Input placeholder="Amount" type="number" min="1" step="0.01" required value={expForm.amount} onChange={(e) => setExpForm({ ...expForm, amount: e.target.value })} />
            <Button type="submit" variant="primary" size="sm">Submit</Button>
          </div>
        </form>
      </Card>

      <Card className="p-4 sm:p-5 bg-white space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h2 className="font-serif text-lg font-bold text-forest">Expense Claims ({visible.length})</h2>
          <select aria-label="Filter status" value={filter} onChange={(e) => setFilter(e.target.value)} className="h-8 text-xs border border-border-warm rounded-xs px-2 bg-white">
            <option value="ALL">All Statuses</option>
            <option value="SUBMITTED">SUBMITTED</option>
            <option value="APPROVED">APPROVED</option>
            <option value="PAID">PAID</option>
            <option value="REJECTED">REJECTED</option>
          </select>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead><tr className="border-b"><th className="py-2 pr-2">Ref</th><th className="pr-2">Project</th><th className="pr-2">Description</th><th className="pr-2">Amount</th><th className="pr-2">Status</th><th>Actions</th></tr></thead>
            <tbody>
              {visible.map((e) => (
                <tr key={String(e.id)} className="border-b border-border-warm/40">
                  <td className="py-2 pr-2 font-mono">{String(e.expenseReference)}</td>
                  <td className="pr-2">{String(e.projectName || e.projectCode)}</td>
                  <td className="pr-2 break-words max-w-xs">{String(e.title || e.category)} — {String(e.description)}</td>
                  <td className="pr-2 font-semibold">₹{Number(e.amount || 0).toLocaleString("en-IN")}</td>
                  <td className="pr-2">{String(e.status)}</td>
                  <td className="flex flex-wrap gap-1 py-1.5">
                    {token && String(e.status) === "SUBMITTED" && (
                      <>
                        <Button size="sm" variant="primary" onClick={async () => { await adminDecideExpense(token, Number(e.id), true); setMsg("Approved."); await load(); }}>Approve</Button>
                        <Button size="sm" variant="outline" onClick={async () => { await adminDecideExpense(token, Number(e.id), false, "Rejected by admin"); setMsg("Rejected."); await load(); }}>Reject</Button>
                      </>
                    )}
                    {token && String(e.status) === "APPROVED" && (
                      <Button size="sm" variant="outline" onClick={async () => { await adminPayExpense(token, Number(e.id), "PAY-" + Date.now()); setMsg("Marked Paid."); await load(); }}>Mark Paid</Button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>
    </div>
  );
}
