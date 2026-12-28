"use client";

import React, { useEffect, useState, useCallback } from "react";
import { useAdminAuth } from "@/context/AdminAuthContext";
import { AdminPageHeader } from "@/components/admin/AdminPageHeader";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { adminListProjects, adminListStaff, adminListAssignments, adminAssignStaff, adminUnassignStaff } from "@/lib/collection-api";

export default function AdminWorkforceAssignmentsPage() {
  const { token } = useAdminAuth();
  const [projects, setProjects] = useState<Array<Record<string, unknown>>>([]);
  const [staff, setStaff] = useState<Array<Record<string, unknown>>>([]);
  const [assignments, setAssignments] = useState<Array<Record<string, unknown>>>([]);
  const [projectId, setProjectId] = useState("");
  const [staffId, setStaffId] = useState("");
  const [msg, setMsg] = useState<string | null>(null);
  const [err, setErr] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!token) return;
    try {
      const [p, s, a] = await Promise.all([adminListProjects(token), adminListStaff(token), adminListAssignments(token)]);
      setProjects(p); setStaff(s); setAssignments(a);
    } catch (e) { setErr(e instanceof Error ? e.message : "Failed to load assignments"); }
  }, [token]);

  useEffect(() => {
    if (!token) return;
    let active = true;
    Promise.all([adminListProjects(token), adminListStaff(token), adminListAssignments(token)])
      .then(([p, s, a]) => { if (active) { setProjects(p); setStaff(s); setAssignments(a); } })
      .catch((e) => { if (active) setErr(e instanceof Error ? e.message : "Failed to load assignments"); });
    return () => { active = false; };
  }, [token]);

  return (
    <div className="space-y-6">
      <AdminPageHeader title="Staff-to-Project Assignments" description="Control which active collection projects appear on each staff member's official QR." error={err} message={msg} />
      <Card className="p-4 sm:p-5 bg-white space-y-3">
        <h2 className="font-serif text-lg font-bold text-forest">Assign Staff to Project</h2>
        <form
          className="grid grid-cols-1 sm:grid-cols-3 gap-3"
          onSubmit={async (e) => {
            e.preventDefault();
            if (!token || !projectId || !staffId) return;
            setErr(null); setMsg(null);
            try {
              await adminAssignStaff(token, Number(projectId), Number(staffId));
              setMsg("Staff assigned to project.");
              await load();
            } catch (ex) { setErr(ex instanceof Error ? ex.message : "Assignment failed"); }
          }}
        >
          <select aria-label="Select project" required value={projectId} onChange={(e) => setProjectId(e.target.value)} className="h-9 text-xs border border-border-warm rounded-xs px-2 bg-white">
            <option value="">Select Project...</option>
            {projects.map((p) => <option key={String(p.id)} value={String(p.id)}>{String(p.projectCode)} — {String(p.name)}</option>)}
          </select>
          <select aria-label="Select staff" required value={staffId} onChange={(e) => setStaffId(e.target.value)} className="h-9 text-xs border border-border-warm rounded-xs px-2 bg-white">
            <option value="">Select Staff...</option>
            {staff.map((s) => <option key={String(s.id)} value={String(s.id)}>{String(s.staffCode)} — {String(s.fullName)}</option>)}
          </select>
          <Button type="submit" variant="primary" size="sm">Assign Staff</Button>
        </form>
      </Card>
      <Card className="p-4 sm:p-5 bg-white space-y-3">
        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead><tr className="border-b"><th className="py-2 pr-2">Project</th><th className="pr-2">Staff</th><th className="pr-2">Status</th><th>Action</th></tr></thead>
            <tbody>
              {assignments.map((a) => (
                <tr key={String(a.id)} className="border-b border-border-warm/40">
                  <td className="py-2 pr-2">{String(a.projectCode)} — {String(a.projectName)}</td>
                  <td className="pr-2">{String(a.staffCode)} — {String(a.staffName)}</td>
                  <td className="pr-2">{a.active ? "ACTIVE" : "UNASSIGNED"}</td>
                  <td>
                    {Boolean(a.active) && token ? (
                      <Button size="sm" variant="outline" onClick={async () => {
                        if (!window.confirm(`Unassign ${String(a.staffCode)} from ${String(a.projectCode)}?`)) return;
                        await adminUnassignStaff(token, Number(a.projectId), Number(a.staffId));
                        setMsg("Staff unassigned.");
                        await load();
                      }}>Unassign</Button>
                    ) : null}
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
