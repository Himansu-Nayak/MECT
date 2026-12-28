"use client";

import React, { useEffect, useState } from "react";
import { useAdminAuth } from "@/context/AdminAuthContext";
import { AdminPageHeader } from "@/components/admin/AdminPageHeader";
import { Card } from "@/components/ui/Card";
import { adminListProjects, adminGetProjectDetails } from "@/lib/collection-api";

export default function AdminProjectReportsPage() {
  const { token } = useAdminAuth();
  const [rows, setRows] = useState<Array<{ project: Record<string, unknown>; summary: Record<string, unknown> }>>([]);
  const [err, setErr] = useState<string | null>(null);

  useEffect(() => {
    if (!token) return;
    adminListProjects(token)
      .then(async (list) => {
        const enriched = await Promise.all(
          list.map(async (p) => {
            const det = await adminGetProjectDetails(token, Number(p.id)).catch(() => ({}));
            return {
              project: p,
              summary: ((det as Record<string, unknown>)?.summary as Record<string, unknown>) || {},
            };
          })
        );
        setRows(enriched);
      })
      .catch((e) => setErr(e instanceof Error ? e.message : "Failed to load project reports"));
  }, [token]);

  return (
    <div className="space-y-6">
      <AdminPageHeader title="Project Financial & Progress Reports" description="Real-time verified receipts, approved expenses, and net balances per project." error={err} />
      <Card className="p-4 sm:p-5 bg-white">
        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead><tr className="border-b"><th className="py-2 pr-2">Code</th><th className="pr-2">Project</th><th className="pr-2">Online Verified</th><th className="pr-2">Cash Verified</th><th className="pr-2">Expenses</th><th>Available Balance</th></tr></thead>
            <tbody>
              {rows.length === 0 ? (
                <tr><td colSpan={6} className="py-4 text-center text-ink-muted">No project reports available.</td></tr>
              ) : rows.map(({ project, summary }) => (
                <tr key={String(project.id)} className="border-b border-border-warm/40">
                  <td className="py-2 pr-2 font-mono">{String(project.projectCode)}</td>
                  <td className="pr-2 font-medium">{String(project.name)}</td>
                  <td className="pr-2">₹{Number(summary.onlineVerifiedTotal || 0).toLocaleString("en-IN")}</td>
                  <td className="pr-2">₹{Number(summary.cashVerifiedTotal || 0).toLocaleString("en-IN")}</td>
                  <td className="pr-2">₹{Number(summary.approvedExpensesTotal || 0).toLocaleString("en-IN")}</td>
                  <td className="font-semibold text-forest">₹{Number(summary.availableProjectBalance || 0).toLocaleString("en-IN")}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>
    </div>
  );
}
