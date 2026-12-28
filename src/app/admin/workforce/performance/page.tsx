"use client";

import React, { useEffect, useState, useCallback } from "react";
import { useAdminAuth } from "@/context/AdminAuthContext";
import { AdminPageHeader } from "@/components/admin/AdminPageHeader";
import { Card } from "@/components/ui/Card";
import { adminStaffReports, adminListTasks } from "@/lib/collection-api";

export default function AdminWorkforcePerformancePage() {
  const { token } = useAdminAuth();
  const [reports, setReports] = useState<Array<Record<string, unknown>>>([]);
  const [tasks, setTasks] = useState<Array<Record<string, unknown>>>([]);
  const [err, setErr] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!token) return;
    try {
      const [r, t] = await Promise.all([adminStaffReports(token), adminListTasks(token)]);
      setReports(r); setTasks(t);
    } catch (e) { setErr(e instanceof Error ? e.message : "Failed to load staff performance"); }
  }, [token]);

  useEffect(() => {
    if (!token) return;
    let active = true;
    Promise.all([adminStaffReports(token), adminListTasks(token)])
      .then(([r, t]) => { if (active) { setReports(r); setTasks(t); } })
      .catch((e) => { if (active) setErr(e instanceof Error ? e.message : "Failed to load staff performance"); });
    return () => { active = false; };
  }, [token]);

  return (
    <div className="space-y-6">
      <AdminPageHeader title="Staff Accountability & Performance" description="Staff-wise verified online/cash collection totals and assigned project task status." error={err} />
      <Card className="p-4 sm:p-5 bg-white space-y-3">
        <h2 className="font-serif text-lg font-bold text-forest">Staff Collection Totals</h2>
        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead><tr className="border-b"><th className="py-2 pr-2">Staff Code</th><th className="pr-2">Name</th><th className="pr-2">Online Verified</th><th className="pr-2">Cash Verified</th><th className="pr-2">Total Verified</th></tr></thead>
            <tbody>
              {reports.map((r) => (
                <tr key={String(r.staffCode)} className="border-b border-border-warm/40">
                  <td className="py-2 pr-2 font-mono">{String(r.staffCode)}</td>
                  <td className="pr-2 font-medium">{String(r.fullName)}</td>
                  <td className="pr-2">₹{Number(r.onlineVerifiedTotal || 0).toLocaleString("en-IN")}</td>
                  <td className="pr-2">₹{Number(r.cashVerifiedTotal || 0).toLocaleString("en-IN")}</td>
                  <td className="pr-2 font-semibold text-forest">₹{Number(r.totalVerifiedCollections || 0).toLocaleString("en-IN")}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>
      <Card className="p-4 sm:p-5 bg-white space-y-3">
        <h2 className="font-serif text-lg font-bold text-forest">Assigned Tasks ({tasks.length})</h2>
        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead><tr className="border-b"><th className="py-2 pr-2">Title</th><th className="pr-2">Staff</th><th className="pr-2">Project</th><th className="pr-2">Priority</th><th>Status</th></tr></thead>
            <tbody>
              {tasks.length === 0 ? (
                <tr><td colSpan={5} className="py-4 text-center text-ink-muted">No tasks assigned.</td></tr>
              ) : tasks.map((t) => (
                <tr key={String(t.id)} className="border-b border-border-warm/40">
                  <td className="py-2 pr-2 font-medium">{String(t.title)}</td>
                  <td className="pr-2">{String(t.staffCode)}</td>
                  <td className="pr-2">{String(t.projectCode)}</td>
                  <td className="pr-2">{String(t.priority)}</td>
                  <td>{String(t.status)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>
    </div>
  );
}
