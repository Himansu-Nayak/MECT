"use client";

import React, { useEffect, useState, useCallback } from "react";
import { useAdminAuth } from "@/context/AdminAuthContext";
import { AdminPageHeader } from "@/components/admin/AdminPageHeader";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { adminListStaff, adminRegenerateQr, adminRevokeQr, adminFetchStaffQrBlob } from "@/lib/collection-api";
import { QrCode, X } from "lucide-react";

export default function AdminWorkforceQrPage() {
  const { token } = useAdminAuth();
  const [staff, setStaff] = useState<Array<Record<string, unknown>>>([]);
  const [qrModal, setQrModal] = useState<{ staff: Record<string, unknown>; imgUrl: string } | null>(null);
  const [msg, setMsg] = useState<string | null>(null);
  const [err, setErr] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!token) return;
    try { setStaff(await adminListStaff(token)); } catch (e) { setErr(e instanceof Error ? e.message : "Failed to load staff QR list"); }
  }, [token]);

  useEffect(() => {
    if (!token) return;
    let active = true;
    adminListStaff(token).then((v) => { if (active) setStaff(v); }).catch((e) => { if (active) setErr(e instanceof Error ? e.message : "Failed to load staff QR list"); });
    return () => { active = false; };
  }, [token]);

  return (
    <div className="space-y-6">
      <AdminPageHeader title="Staff QR Identity Management" description="Inspect, regenerate, or revoke official one-active-QR-per-staff tokens." error={err} message={msg} />
      <Card className="p-4 sm:p-5 bg-white">
        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead><tr className="border-b"><th className="py-2 pr-2">Staff Code</th><th className="pr-2">Name</th><th className="pr-2">QR Status</th><th>Actions</th></tr></thead>
            <tbody>
              {staff.map((s) => (
                <tr key={String(s.id)} className="border-b border-border-warm/40">
                  <td className="py-2 pr-2 font-mono">{String(s.staffCode)}</td>
                  <td className="pr-2 font-medium">{String(s.fullName)}</td>
                  <td className="pr-2">{s.qrActive ? "ACTIVE" : "REVOKED / NONE"}</td>
                  <td className="flex flex-wrap gap-1 py-1.5">
                    {token && (
                      <>
                        <Button size="sm" variant="outline" onClick={async () => {
                          const blob = await adminFetchStaffQrBlob(token, Number(s.id));
                          setQrModal({ staff: s, imgUrl: URL.createObjectURL(blob) });
                        }}><QrCode className="w-3.5 h-3.5" /> View QR</Button>
                        <Button size="sm" variant="outline" onClick={async () => {
                          if (!window.confirm(`Regenerate QR for ${String(s.staffCode)}? Previous QR will be revoked.`)) return;
                          await adminRegenerateQr(token, Number(s.id));
                          setMsg(`QR regenerated for ${String(s.staffCode)}.`);
                          await load();
                        }}>Regenerate</Button>
                        {s.qrActive ? (
                          <Button size="sm" variant="outline" onClick={async () => {
                            if (!window.confirm(`Revoke active QR for ${String(s.staffCode)}?`)) return;
                            await adminRevokeQr(token, Number(s.id));
                            setMsg(`QR revoked for ${String(s.staffCode)}.`);
                            await load();
                          }}>Revoke</Button>
                        ) : null}
                      </>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>

      {qrModal && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <div className="bg-white rounded-sm max-w-sm w-full p-5 space-y-4 text-center">
            <div className="flex items-center justify-between">
              <h3 className="font-serif font-bold text-forest">{String(qrModal.staff.staffCode)}</h3>
              <Button size="sm" variant="outline" onClick={() => setQrModal(null)}><X className="w-4 h-4" /></Button>
            </div>
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img src={qrModal.imgUrl} alt="Staff QR" className="w-56 h-56 mx-auto object-contain border border-border-warm p-2 bg-cream" />
            <p className="text-xs text-ink-muted">{String(qrModal.staff.fullName)}</p>
          </div>
        </div>
      )}
    </div>
  );
}
