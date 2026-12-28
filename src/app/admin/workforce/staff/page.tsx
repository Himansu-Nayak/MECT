"use client";

import React, { useEffect, useState, useCallback } from "react";
import { useAdminAuth } from "@/context/AdminAuthContext";
import { AdminPageHeader } from "@/components/admin/AdminPageHeader";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { Input } from "@/components/ui/Input";
import {
  adminListStaff,
  adminRegisterStaff,
  adminUpdateStaffStatus,
  adminGetStaffDetails,
  adminUpdateStaffProfile,
  adminListDesignations,
} from "@/lib/collection-api";
import { Eye, X } from "lucide-react";

export default function AdminWorkforceStaffPage() {
  const { token } = useAdminAuth();
  const [staff, setStaff] = useState<Array<Record<string, unknown>>>([]);
  const [designations, setDesignations] = useState<Array<Record<string, unknown>>>([]);
  const [search, setSearch] = useState("");
  const [form, setForm] = useState({ username: "", email: "", password: "", fullName: "", designation: "Field Coordinator", branchName: "Balangir" });
  const [detailModal, setDetailModal] = useState<Record<string, unknown> | null>(null);
  const [editForm, setEditForm] = useState({ fullName: "", email: "", phone: "", designationId: "", branchName: "", reason: "" });
  const [msg, setMsg] = useState<string | null>(null);
  const [err, setErr] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!token) return;
    try {
      const [s, d] = await Promise.all([adminListStaff(token), adminListDesignations(token)]);
      setStaff(s);
      setDesignations(d);
    } catch (e) {
      setErr(e instanceof Error ? e.message : "Failed to load staff directory");
    }
  }, [token]);

  useEffect(() => {
    if (!token) return;
    let active = true;
    Promise.all([adminListStaff(token), adminListDesignations(token)])
      .then(([s, d]) => { if (active) { setStaff(s); setDesignations(d); } })
      .catch((e) => { if (active) setErr(e instanceof Error ? e.message : "Failed to load staff directory"); });
    return () => { active = false; };
  }, [token]);

  const filtered = staff.filter((s) => {
    const q = search.trim().toLowerCase();
    return !q || String(s.staffCode || "").toLowerCase().includes(q) || String(s.fullName || "").toLowerCase().includes(q) || String(s.designation || "").toLowerCase().includes(q);
  });

  return (
    <div className="space-y-6">
      <AdminPageHeader title="Staff Directory & Profiles" description="Register collection staff, manage status, and update profile designations with audit history." error={err} message={msg} />

      <Card className="p-4 sm:p-5 bg-white space-y-3">
        <h2 className="font-serif text-lg font-bold text-forest">Register New Staff Member</h2>
        <form
          className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3"
          onSubmit={async (e) => {
            e.preventDefault();
            if (!token) return;
            setErr(null); setMsg(null);
            try {
              await adminRegisterStaff(token, form);
              setForm({ username: "", email: "", password: "", fullName: "", designation: "Field Coordinator", branchName: "Balangir" });
              setMsg("Staff member registered and official QR identity generated.");
              await load();
            } catch (ex) {
              setErr(ex instanceof Error ? ex.message : "Registration failed");
            }
          }}
        >
          <Input placeholder="Username" required value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} />
          <Input placeholder="Email" type="email" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
          <Input placeholder="Password (min 8)" type="password" minLength={8} required value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} />
          <Input placeholder="Full Name" required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
          <Input placeholder="Designation" required value={form.designation} onChange={(e) => setForm({ ...form, designation: e.target.value })} />
          <div className="flex gap-2">
            <Input placeholder="Branch" value={form.branchName} onChange={(e) => setForm({ ...form, branchName: e.target.value })} />
            <Button type="submit" variant="primary" size="sm">Register</Button>
          </div>
        </form>
      </Card>

      <Card className="p-4 sm:p-5 bg-white space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h2 className="font-serif text-lg font-bold text-forest">Staff Directory ({filtered.length})</h2>
          <Input placeholder="Search by code, name, designation..." value={search} onChange={(e) => setSearch(e.target.value)} className="w-full sm:w-64 h-8 text-xs" />
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead><tr className="border-b"><th className="py-2 pr-2">Code</th><th className="pr-2">Name</th><th className="pr-2">Designation</th><th className="pr-2">Branch</th><th className="pr-2">Status</th><th>Actions</th></tr></thead>
            <tbody>
              {filtered.length === 0 ? (
                <tr><td colSpan={6} className="py-4 text-center text-ink-muted">No staff members match.</td></tr>
              ) : filtered.map((s) => (
                <tr key={String(s.id)} className="border-b border-border-warm/40">
                  <td className="py-2 pr-2 font-mono">{String(s.staffCode)}</td>
                  <td className="pr-2 font-medium">{String(s.fullName)}</td>
                  <td className="pr-2">{String(s.designation)}</td>
                  <td className="pr-2">{String(s.branchName || "—")}</td>
                  <td className="pr-2">{String(s.status)}</td>
                  <td className="flex flex-wrap gap-1 py-1.5">
                    {token && (
                      <>
                        <Button
                          size="sm"
                          variant="outline"
                          onClick={async () => {
                            const det = await adminGetStaffDetails(token, Number(s.id));
                            setDetailModal(det);
                            setEditForm({ fullName: String(det.fullName || ""), email: String(det.email || ""), phone: String(det.phone || ""), designationId: det.designationId ? String(det.designationId) : "", branchName: String(det.branchName || ""), reason: "" });
                          }}
                        >
                          <Eye className="w-3.5 h-3.5" /> Profile
                        </Button>
                        <Button
                          size="sm"
                          variant="outline"
                          onClick={async () => {
                            const next = String(s.status) === "ACTIVE" ? "SUSPENDED" : "ACTIVE";
                            if (!window.confirm(`Set ${String(s.staffCode)} status to ${next}?`)) return;
                            await adminUpdateStaffStatus(token, Number(s.id), next);
                            setMsg(`Updated ${String(s.staffCode)} to ${next}.`);
                            await load();
                          }}
                        >
                          {String(s.status) === "ACTIVE" ? "Suspend" : "Activate"}
                        </Button>
                      </>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>

      {detailModal && token && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <div className="bg-white rounded-sm max-w-lg w-full max-h-[85vh] overflow-y-auto p-5 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="font-serif text-lg font-bold text-forest">{String(detailModal.staffCode)} — {String(detailModal.fullName)}</h3>
              <Button size="sm" variant="outline" onClick={() => setDetailModal(null)}><X className="w-4 h-4" /></Button>
            </div>
            <form
              className="space-y-3 text-xs"
              onSubmit={async (e) => {
                e.preventDefault();
                await adminUpdateStaffProfile(token, Number(detailModal.id), {
                  fullName: editForm.fullName,
                  email: editForm.email,
                  phone: editForm.phone,
                  designationId: editForm.designationId ? Number(editForm.designationId) : undefined,
                  branchName: editForm.branchName,
                  reason: editForm.reason || "Profile update",
                });
                setDetailModal(null);
                setMsg("Staff profile updated.");
                await load();
              }}
            >
              <Input placeholder="Full Name" value={editForm.fullName} onChange={(e) => setEditForm({ ...editForm, fullName: e.target.value })} />
              <Input placeholder="Email" value={editForm.email} onChange={(e) => setEditForm({ ...editForm, email: e.target.value })} />
              <Input placeholder="Phone" value={editForm.phone} onChange={(e) => setEditForm({ ...editForm, phone: e.target.value })} />
              <select className="w-full h-9 text-xs border border-border-warm rounded-xs px-2 bg-white" value={editForm.designationId} onChange={(e) => setEditForm({ ...editForm, designationId: e.target.value })}>
                <option value="">Keep current designation</option>
                {designations.map((d) => <option key={String(d.id)} value={String(d.id)}>{String(d.name)}</option>)}
              </select>
              <Input placeholder="Branch Name" value={editForm.branchName} onChange={(e) => setEditForm({ ...editForm, branchName: e.target.value })} />
              <Input placeholder="Audit Reason" required value={editForm.reason} onChange={(e) => setEditForm({ ...editForm, reason: e.target.value })} />
              <Button type="submit" variant="primary" size="sm">Save Profile Changes</Button>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
