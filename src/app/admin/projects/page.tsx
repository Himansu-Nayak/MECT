"use client";

import React, { useEffect, useState, useCallback } from "react";
import { useAdminAuth } from "@/context/AdminAuthContext";
import { AdminPageHeader } from "@/components/admin/AdminPageHeader";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { Input } from "@/components/ui/Input";
import { adminListProjects, adminCreateProject, adminUpdateProjectStatus } from "@/lib/collection-api";

export default function AdminProjectsPage() {
  const { token } = useAdminAuth();
  const [projects, setProjects] = useState<Array<Record<string, unknown>>>([]);
  const [form, setForm] = useState({ name: "", objective: "", fundingTarget: "", programmeCode: "EDUCATION_LEARNING" });
  const [search, setSearch] = useState("");
  const [msg, setMsg] = useState<string | null>(null);
  const [err, setErr] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!token) return;
    try { setProjects(await adminListProjects(token)); } catch (e) { setErr(e instanceof Error ? e.message : "Failed to load projects"); }
  }, [token]);

  useEffect(() => {
    if (!token) return;
    let active = true;
    adminListProjects(token).then((v) => { if (active) setProjects(v); }).catch((e) => { if (active) setErr(e instanceof Error ? e.message : "Failed to load projects"); });
    return () => { active = false; };
  }, [token]);

  const filtered = projects.filter((p) => {
    const q = search.trim().toLowerCase();
    return !q || String(p.projectCode || "").toLowerCase().includes(q) || String(p.name || "").toLowerCase().includes(q);
  });

  return (
    <div className="space-y-6">
      <AdminPageHeader title="Project Management" description="Create, activate, pause, and close collection projects linked to verified programmes." error={err} message={msg} />
      <Card className="p-4 sm:p-5 bg-white space-y-3">
        <h2 className="font-serif text-lg font-bold text-forest">Create Collection Project</h2>
        <form
          className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3"
          onSubmit={async (e) => {
            e.preventDefault();
            if (!token) return;
            setErr(null); setMsg(null);
            try {
              await adminCreateProject(token, {
                name: form.name,
                objective: form.objective,
                fundingTarget: form.fundingTarget ? Number(form.fundingTarget) : undefined,
                programmeCode: form.programmeCode,
                status: "ACTIVE",
                publicVisible: true,
              });
              setForm({ name: "", objective: "", fundingTarget: "", programmeCode: "EDUCATION_LEARNING" });
              setMsg("Project created and activated.");
              await load();
            } catch (ex) { setErr(ex instanceof Error ? ex.message : "Failed"); }
          }}
        >
          <Input placeholder="Project Name" required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
          <Input placeholder="Objective" value={form.objective} onChange={(e) => setForm({ ...form, objective: e.target.value })} />
          <Input placeholder="Funding Target (INR)" type="number" min="0" value={form.fundingTarget} onChange={(e) => setForm({ ...form, fundingTarget: e.target.value })} />
          <div className="flex gap-2">
            <select aria-label="Programme" value={form.programmeCode} onChange={(e) => setForm({ ...form, programmeCode: e.target.value })} className="h-9 text-xs border border-border-warm rounded-xs px-2 bg-white flex-1">
              <option value="EDUCATION_LEARNING">EDUCATION_LEARNING</option>
              <option value="GENERAL_FUND">GENERAL_FUND</option>
            </select>
            <Button type="submit" variant="primary" size="sm">Create</Button>
          </div>
        </form>
      </Card>

      <Card className="p-4 sm:p-5 bg-white space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h2 className="font-serif text-lg font-bold text-forest">Projects ({filtered.length})</h2>
          <Input placeholder="Search projects..." value={search} onChange={(e) => setSearch(e.target.value)} className="w-full sm:w-64 h-8 text-xs" />
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead><tr className="border-b"><th className="py-2 pr-2">Code</th><th className="pr-2">Name</th><th className="pr-2">Target</th><th className="pr-2">Status</th><th>Actions</th></tr></thead>
            <tbody>
              {filtered.map((p) => (
                <tr key={String(p.id)} className="border-b border-border-warm/40">
                  <td className="py-2 pr-2 font-mono">{String(p.projectCode)}</td>
                  <td className="pr-2 font-medium">{String(p.name)}</td>
                  <td className="pr-2">₹{Number(p.fundingTarget || 0).toLocaleString("en-IN")}</td>
                  <td className="pr-2">{String(p.status)}</td>
                  <td className="flex flex-wrap gap-1 py-1.5">
                    {token && String(p.status) !== "ACTIVE" && (
                      <Button size="sm" variant="primary" onClick={async () => { await adminUpdateProjectStatus(token, Number(p.id), "ACTIVE"); setMsg("Activated."); await load(); }}>Activate</Button>
                    )}
                    {token && String(p.status) === "ACTIVE" && (
                      <Button size="sm" variant="outline" onClick={async () => { await adminUpdateProjectStatus(token, Number(p.id), "PAUSED"); setMsg("Paused."); await load(); }}>Pause</Button>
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
