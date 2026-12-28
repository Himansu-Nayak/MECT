"use client";

import React, { useEffect, useState, useCallback } from "react";
import { useAdminAuth } from "@/context/AdminAuthContext";
import { AdminPageHeader } from "@/components/admin/AdminPageHeader";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { adminReconciliationDryRun } from "@/lib/collection-api";

export default function AdminHistoricalReconciliationPage() {
  const { token } = useAdminAuth();
  const [data, setData] = useState<Record<string, unknown> | null>(null);
  const [err, setErr] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!token) return;
    try {
      setData(await adminReconciliationDryRun(token));
    } catch (e) {
      setErr(e instanceof Error ? e.message : "Unable to run historical reconciliation dry-run");
    }
  }, [token]);

  useEffect(() => {
    if (!token) return;
    let active = true;
    adminReconciliationDryRun(token)
      .then((v) => { if (active) setData(v); })
      .catch((e) => { if (active) setErr(e instanceof Error ? e.message : "Unable to run historical reconciliation dry-run"); });
    return () => { active = false; };
  }, [token]);

  const candidates = (data?.candidates as Array<Record<string, unknown>> | undefined) || [];

  return (
    <div className="space-y-6">
      <AdminPageHeader
        title="Historical Attribution Reconciliation"
        description="Read-only dry-run audit of historical donations lacking staff, project, or ledger links. No attribution is ever guessed."
        error={err}
        actions={<Button size="sm" variant="outline" onClick={load}>Refresh Dry-Run</Button>}
      />

      {data && (
        <div className="grid grid-cols-2 lg:grid-cols-5 gap-3">
          <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Total Successful</span><strong className="text-lg font-serif text-forest">{String(data.totalSuccessfulDonations ?? 0)}</strong></Card>
          <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Unattributed</span><strong className="text-lg font-serif text-amber-700">{String(data.unattributedCount ?? 0)}</strong></Card>
          <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Missing Ledger</span><strong className="text-lg font-serif text-amber-700">{String(data.missingLedgerCount ?? 0)}</strong></Card>
          <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Verified Evidence</span><strong className="text-lg font-serif text-forest">{String(data.eligibleCount ?? 0)}</strong></Card>
          <Card className="p-4 bg-white"><span className="text-xs text-ink-muted block">Unverifiable</span><strong className="text-lg font-serif text-ink-muted">{String(data.unverifiableCount ?? 0)}</strong></Card>
        </div>
      )}

      <Card className="p-4 sm:p-5 bg-white space-y-3">
        <h2 className="font-serif text-lg font-bold text-forest">Dry-Run Candidates</h2>
        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead>
              <tr className="border-b">
                <th className="py-2 pr-2">Donation Ref</th>
                <th className="pr-2">Amount</th>
                <th className="pr-2">Method</th>
                <th className="pr-2">Classification</th>
                <th className="pr-2">Evidence</th>
              </tr>
            </thead>
            <tbody>
              {candidates.length === 0 ? (
                <tr><td colSpan={5} className="py-4 text-center text-ink-muted">All successful donations are fully attributed and ledgered.</td></tr>
              ) : (
                candidates.map((c) => (
                  <tr key={String(c.donationReference)} className="border-b border-border-warm/40">
                    <td className="py-2 pr-2 font-mono">{String(c.donationReference)}</td>
                    <td className="pr-2">₹{Number(c.amount || 0).toLocaleString("en-IN")}</td>
                    <td className="pr-2">{String(c.paymentMethod)}</td>
                    <td className="pr-2 font-mono text-[11px]">{String(c.classification)}</td>
                    <td className="pr-2 text-ink-muted">{c.evidenceSource ? `${String(c.evidenceSource)} (${String(c.evidenceReference)})` : "None (cannot infer)"}</td>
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
