"use client";

import React, { useEffect, useState, useCallback } from "react";
import { useAdminAuth } from "@/context/AdminAuthContext";
import { AdminPageHeader } from "@/components/admin/AdminPageHeader";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { Input } from "@/components/ui/Input";
import {
  adminListDeposits,
  adminRecordDeposit,
  adminReconcileDeposit,
  downloadLedgerCsv,
  downloadPaymentIntelligenceCsv,
} from "@/lib/collection-api";
import { Download } from "lucide-react";

export default function AdminFinanceReportsPage() {
  const { token } = useAdminAuth();
  const [deposits, setDeposits] = useState<Array<Record<string, unknown>>>([]);
  const [depForm, setDepForm] = useState({ amount: "", bankAccountLabel: "SBI Balangir Main", bankReference: "" });
  const [msg, setMsg] = useState<string | null>(null);
  const [err, setErr] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!token) return;
    try {
      setDeposits(await adminListDeposits(token));
    } catch (e) {
      setErr(e instanceof Error ? e.message : "Failed to load deposits");
    }
  }, [token]);

  useEffect(() => {
    if (!token) return;
    let active = true;
    adminListDeposits(token)
      .then((v) => { if (active) setDeposits(v); })
      .catch((e) => { if (active) setErr(e instanceof Error ? e.message : "Failed to load deposits"); });
    return () => { active = false; };
  }, [token]);

  const exportCsv = async (fn: () => Promise<string>, filename: string) => {
    setErr(null);
    try {
      const csv = await fn();
      const blob = new Blob([csv], { type: "text/csv" });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = filename;
      a.click();
    } catch (e) {
      setErr(e instanceof Error ? e.message : "Export failed");
    }
  };

  return (
    <div className="space-y-6">
      <AdminPageHeader
        title="Financial Reports & Bank Deposits"
        description="Export authoritative CSV reports and record or reconcile physical cash bank deposits."
        error={err}
        message={msg}
        actions={
          token ? (
            <>
              <Button size="sm" variant="outline" onClick={() => exportCsv(() => downloadLedgerCsv(token), "mect-financial-ledger.csv")}>
                <Download className="w-4 h-4" /> Ledger CSV
              </Button>
              <Button size="sm" variant="outline" onClick={() => exportCsv(() => downloadPaymentIntelligenceCsv(token), "mect-payment-intelligence.csv")}>
                <Download className="w-4 h-4" /> Payment Intelligence CSV
              </Button>
            </>
          ) : null
        }
      />

      <Card className="p-4 sm:p-5 bg-white space-y-4">
        <h2 className="font-serif text-lg font-bold text-forest">Record Bank Deposit</h2>
        <form
          className="grid grid-cols-1 sm:grid-cols-4 gap-3"
          onSubmit={async (e) => {
            e.preventDefault();
            if (!token) return;
            setErr(null);
            setMsg(null);
            try {
              await adminRecordDeposit(token, {
                amount: Number(depForm.amount),
                bankAccountLabel: depForm.bankAccountLabel,
                bankReference: depForm.bankReference,
              });
              setDepForm({ amount: "", bankAccountLabel: "SBI Balangir Main", bankReference: "" });
              setMsg("Bank deposit recorded.");
              await load();
            } catch (ex) {
              setErr(ex instanceof Error ? ex.message : "Unable to record deposit");
            }
          }}
        >
          <Input placeholder="Amount (INR)" type="number" min="1" step="0.01" required value={depForm.amount} onChange={(e) => setDepForm({ ...depForm, amount: e.target.value })} />
          <Input placeholder="Bank Account" required value={depForm.bankAccountLabel} onChange={(e) => setDepForm({ ...depForm, bankAccountLabel: e.target.value })} />
          <Input placeholder="Bank Reference / Slip" required value={depForm.bankReference} onChange={(e) => setDepForm({ ...depForm, bankReference: e.target.value })} />
          <Button type="submit" variant="primary" size="sm">Record Deposit</Button>
        </form>
      </Card>

      <Card className="p-4 sm:p-5 bg-white space-y-3">
        <h2 className="font-serif text-lg font-bold text-forest">Bank Deposits</h2>
        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead>
              <tr className="border-b">
                <th className="py-2 pr-2">Deposit Ref</th>
                <th className="pr-2">Bank Account</th>
                <th className="pr-2">Bank Reference</th>
                <th className="pr-2">Amount</th>
                <th className="pr-2">Status</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {deposits.length === 0 ? (
                <tr><td colSpan={6} className="py-4 text-center text-ink-muted">No bank deposits recorded yet.</td></tr>
              ) : (
                deposits.map((d) => (
                  <tr key={String(d.id)} className="border-b border-border-warm/40">
                    <td className="py-2 pr-2 font-mono">{String(d.depositReference)}</td>
                    <td className="pr-2">{String(d.bankAccountLabel)}</td>
                    <td className="pr-2 font-mono">{String(d.bankReference)}</td>
                    <td className="pr-2 font-semibold">₹{Number(d.amount || 0).toLocaleString("en-IN")}</td>
                    <td className="pr-2">{d.reconciled ? "RECONCILED" : "PENDING"}</td>
                    <td>
                      {!d.reconciled && token && (
                        <Button
                          size="sm"
                          variant="outline"
                          onClick={async () => {
                            if (!window.confirm(`Mark deposit ${String(d.depositReference)} reconciled?`)) return;
                            await adminReconcileDeposit(token, Number(d.id));
                            setMsg("Deposit reconciled.");
                            await load();
                          }}
                        >
                          Reconcile
                        </Button>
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
