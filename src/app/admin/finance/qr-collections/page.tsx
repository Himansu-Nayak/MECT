"use client";

import React, { useEffect, useState, useCallback } from "react";
import { useAdminAuth } from "@/context/AdminAuthContext";
import { AdminPageHeader } from "@/components/admin/AdminPageHeader";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import {
  adminListCashCollections,
  adminListHandovers,
  adminVerifyCash,
  adminReceiveHandover,
} from "@/lib/collection-api";

export default function AdminQrCollectionsPage() {
  const { token } = useAdminAuth();
  const [cashList, setCashList] = useState<Array<Record<string, unknown>>>([]);
  const [handovers, setHandovers] = useState<Array<Record<string, unknown>>>([]);
  const [msg, setMsg] = useState<string | null>(null);
  const [err, setErr] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!token) return;
    try {
      const [c, h] = await Promise.all([adminListCashCollections(token), adminListHandovers(token)]);
      setCashList(c);
      setHandovers(h);
    } catch (e) {
      setErr(e instanceof Error ? e.message : "Failed to load cash collections");
    }
  }, [token]);

  useEffect(() => {
    if (!token) return;
    let active = true;
    Promise.all([adminListCashCollections(token), adminListHandovers(token)])
      .then(([c, h]) => {
        if (active) { setCashList(c); setHandovers(h); }
      })
      .catch((e) => { if (active) setErr(e instanceof Error ? e.message : "Failed to load cash collections"); });
    return () => { active = false; };
  }, [token]);

  const handleVerifyCash = async (id: number, ref: string, approve: boolean) => {
    if (!token) return;
    if (!window.confirm(`${approve ? "Verify" : "Reject"} cash collection ${ref}?`)) return;
    setErr(null);
    setMsg(null);
    try {
      await adminVerifyCash(token, id, approve);
      setMsg(`Cash collection ${ref} ${approve ? "verified" : "rejected"}.`);
      await load();
    } catch (e) {
      setErr(e instanceof Error ? e.message : "Action failed");
    }
  };

  const handleHandover = async (id: number, ref: string, amount: number) => {
    if (!token) return;
    if (!window.confirm(`Receive cash handover ${ref} (₹${amount.toLocaleString("en-IN")})?`)) return;
    setErr(null);
    setMsg(null);
    try {
      await adminReceiveHandover(token, id, amount);
      setMsg(`Handover ${ref} received.`);
      await load();
    } catch (e) {
      setErr(e instanceof Error ? e.message : "Action failed");
    }
  };

  return (
    <div className="space-y-6">
      <AdminPageHeader
        title="QR & Cash Collections"
        description="Verify staff-recorded cash donations and receive physical cash handovers into the trust ledger."
        error={err}
        message={msg}
      />

      <Card className="p-4 sm:p-5 bg-white space-y-3">
        <h2 className="font-serif text-lg font-bold text-forest">Cash Collections Queue</h2>
        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead>
              <tr className="border-b">
                <th className="py-2 pr-2">Receipt Ref</th>
                <th className="pr-2">Staff</th>
                <th className="pr-2">Project</th>
                <th className="pr-2">Donor</th>
                <th className="pr-2">Amount</th>
                <th className="pr-2">Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {cashList.length === 0 ? (
                <tr><td colSpan={7} className="py-4 text-center text-ink-muted">No cash collections recorded.</td></tr>
              ) : (
                cashList.map((c) => (
                  <tr key={String(c.id)} className="border-b border-border-warm/40">
                    <td className="py-2 pr-2 font-mono">{String(c.receiptReference)}</td>
                    <td className="pr-2">{String(c.staffCode)}</td>
                    <td className="pr-2">{String(c.projectCode)}</td>
                    <td className="pr-2">{String(c.donorName)}</td>
                    <td className="pr-2 font-semibold">₹{Number(c.amount || 0).toLocaleString("en-IN")}</td>
                    <td className="pr-2">{String(c.status)}</td>
                    <td className="flex flex-wrap gap-1 py-1.5">
                      {["RECORDED", "SUBMITTED", "UNDER_VERIFICATION"].includes(String(c.status)) && (
                        <>
                          <Button size="sm" variant="primary" onClick={() => handleVerifyCash(Number(c.id), String(c.receiptReference), true)}>Verify</Button>
                          <Button size="sm" variant="outline" onClick={() => handleVerifyCash(Number(c.id), String(c.receiptReference), false)}>Reject</Button>
                        </>
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </Card>

      <Card className="p-4 sm:p-5 bg-white space-y-3">
        <h2 className="font-serif text-lg font-bold text-forest">Cash Handovers</h2>
        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead>
              <tr className="border-b">
                <th className="py-2 pr-2">Handover Ref</th>
                <th className="pr-2">Staff</th>
                <th className="pr-2">Amount</th>
                <th className="pr-2">Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {handovers.length === 0 ? (
                <tr><td colSpan={5} className="py-4 text-center text-ink-muted">No cash handovers submitted.</td></tr>
              ) : (
                handovers.map((h) => (
                  <tr key={String(h.id)} className="border-b border-border-warm/40">
                    <td className="py-2 pr-2 font-mono">{String(h.handoverReference)}</td>
                    <td className="pr-2">{String(h.staffCode)}</td>
                    <td className="pr-2 font-semibold">₹{Number(h.totalAmount || 0).toLocaleString("en-IN")}</td>
                    <td className="pr-2">{String(h.status)}</td>
                    <td className="flex flex-wrap gap-1 py-1.5">
                      {String(h.status) === "SUBMITTED" && (
                        <Button size="sm" variant="primary" onClick={() => handleHandover(Number(h.id), String(h.handoverReference), Number(h.totalAmount || 0))}>Receive</Button>
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </Card>
    </div>
  );
}
