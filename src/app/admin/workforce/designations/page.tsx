"use client";

import React, { useEffect, useState, useCallback } from "react";
import { useAdminAuth } from "@/context/AdminAuthContext";
import { AdminPageHeader } from "@/components/admin/AdminPageHeader";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { Input } from "@/components/ui/Input";
import { adminListDesignations, adminCreateDesignation, adminUpdateDesignation } from "@/lib/collection-api";

export default function AdminWorkforceDesignationsPage() {
  const { token } = useAdminAuth();
  const [list, setList] = useState<Array<Record<string, unknown>>>([]);
  const [form, setForm] = useState({ name: "", description: "" });
  const [msg, setMsg] = useState<string | null>(null);
  const [err, setErr] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!token) return;
    try { setList(await adminListDesignations(token)); } catch (e) { setErr(e instanceof Error ? e.message : "Failed to load designations"); }
  }, [token]);

  useEffect(() => {
    if (!token) return;
    let active = true;
    adminListDesignations(token).then((v) => { if (active) setList(v); }).catch((e) => { if (active) setErr(e instanceof Error ? e.message : "Failed to load designations"); });
    return () => { active = false; };
  }, [token]);

  return (
    <div className="space-y-6">
      <AdminPageHeader title="Staff Designations" description="Create and toggle active institutional roles for field and office staff." error={err} message={msg} />
      <Card className="p-4 sm:p-5 bg-white space-y-3">
        <h2 className="font-serif text-lg font-bold text-forest">Add Designation</h2>
        <form
          className="grid grid-cols-1 sm:grid-cols-3 gap-3"
          onSubmit={async (e) => {
            e.preventDefault();
            if (!token) return;
            setErr(null); setMsg(null);
            try {
              await adminCreateDesignation(token, form);
              setForm({ name: "", description: "" });
              setMsg("Designation created.");
              await load();
            } catch (ex) { setErr(ex instanceof Error ? ex.message : "Failed"); }
          }}
        >
          <Input placeholder="Designation Title" required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
          <Input placeholder="Description" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
          <Button type="submit" variant="primary" size="sm">Create Designation</Button>
        </form>
      </Card>
      <Card className="p-4 sm:p-5 bg-white space-y-3">
        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead><tr className="border-b"><th className="py-2 pr-2">Title</th><th className="pr-2">Description</th><th className="pr-2">Status</th><th>Action</th></tr></thead>
            <tbody>
              {list.map((d) => (
                <tr key={String(d.id)} className="border-b border-border-warm/40">
                  <td className="py-2 pr-2 font-medium">{String(d.name)}</td>
                  <td className="pr-2">{String(d.description || "—")}</td>
                  <td className="pr-2">{d.active ? "ACTIVE" : "INACTIVE"}</td>
                  <td>
                    {token && (
                      <Button size="sm" variant="outline" onClick={async () => { await adminUpdateDesignation(token, Number(d.id), { name: String(d.name), description: d.description ? String(d.description) : undefined, active: !d.active }); setMsg("Updated."); await load(); }}>
                        {d.active ? "Deactivate" : "Activate"}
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
  );
}
