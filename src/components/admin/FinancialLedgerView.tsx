"use client";

import React, { useEffect, useState, useCallback } from "react";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { Input } from "@/components/ui/Input";
import { adminListLedger, downloadLedgerCsv, type LedgerFilterParams } from "@/lib/collection-api";
import { Download } from "lucide-react";

export function FinancialLedgerView({
  token,
  onError,
}: {
  token: string;
  onError?: (msg: string) => void;
}) {
  const [ledger, setLedger] = useState<Array<Record<string, unknown>>>([]);
  const [filters, setFilters] = useState<LedgerFilterParams>({});
  const [loading, setLoading] = useState(true);

  const load = useCallback(
    async (f: LedgerFilterParams = filters) => {
      setLoading(true);
      try {
        setLedger(await adminListLedger(token, f));
      } catch (e) {
        onError?.(e instanceof Error ? e.message : "Unable to load financial ledger");
      } finally {
        setLoading(false);
      }
    },
    [token, filters, onError]
  );

  useEffect(() => {
    let active = true;
    adminListLedger(token, {})
      .then((v) => {
        if (active) setLedger(v);
      })
      .catch((e) => {
        if (active) onError?.(e instanceof Error ? e.message : "Unable to load financial ledger");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [token]);

  return (
    <Card className="p-4 sm:p-5 bg-white space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="font-serif text-lg font-bold text-forest">Immutable Financial Ledger</h2>
        <Button
          size="sm"
          variant="outline"
          onClick={async () => {
            try {
              const csv = await downloadLedgerCsv(token, filters);
              const blob = new Blob([csv], { type: "text/csv" });
              const url = URL.createObjectURL(blob);
              const a = document.createElement("a");
              a.href = url;
              a.download = "mect-financial-ledger.csv";
              a.click();
            } catch (e) {
              onError?.(e instanceof Error ? e.message : "CSV export failed");
            }
          }}
        >
          <Download className="w-4 h-4" /> Export Ledger CSV
        </Button>
      </div>

      <div className="flex flex-wrap gap-2 items-center">
        <Input
          placeholder="Project Code"
          value={filters.projectCode || ""}
          onChange={(e) => setFilters({ ...filters, projectCode: e.target.value })}
          className="w-full sm:w-36 h-8 text-xs"
        />
        <Input
          placeholder="Staff Code"
          value={filters.staffCode || ""}
          onChange={(e) => setFilters({ ...filters, staffCode: e.target.value })}
          className="w-full sm:w-32 h-8 text-xs"
        />
        <Input
          placeholder="Event Type"
          value={filters.eventType || ""}
          onChange={(e) => setFilters({ ...filters, eventType: e.target.value })}
          className="w-full sm:w-40 h-8 text-xs"
        />
        <Input
          placeholder="Donation Ref"
          value={filters.donationReference || ""}
          onChange={(e) => setFilters({ ...filters, donationReference: e.target.value })}
          className="w-full sm:w-40 h-8 text-xs"
        />
        <Input
          type="date"
          value={filters.dateFrom || ""}
          onChange={(e) => setFilters({ ...filters, dateFrom: e.target.value })}
          className="w-full sm:w-36 h-8 text-xs"
        />
        <Input
          type="date"
          value={filters.dateTo || ""}
          onChange={(e) => setFilters({ ...filters, dateTo: e.target.value })}
          className="w-full sm:w-36 h-8 text-xs"
        />
        <Button size="sm" variant="primary" onClick={() => load(filters)}>
          Apply
        </Button>
      </div>

      {loading ? (
        <p className="py-6 text-center text-xs text-ink-muted">Loading ledger entries...</p>
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead>
              <tr className="border-b">
                <th className="py-2 pr-2">Ref / Donation</th>
                <th className="pr-2">Event</th>
                <th className="pr-2">Amount</th>
                <th className="pr-2">Project</th>
                <th className="pr-2">Staff</th>
                <th className="pr-2">Actor</th>
                <th>Date</th>
              </tr>
            </thead>
            <tbody>
              {ledger.length === 0 ? (
                <tr>
                  <td colSpan={7} className="py-4 text-center text-ink-muted">
                    No ledger entries match the current filters.
                  </td>
                </tr>
              ) : (
                ledger.map((l, i) => (
                  <tr key={i} className="border-b border-border-warm/40">
                    <td className="py-2 pr-2 font-mono">
                      <div>{String(l.entryReference)}</div>
                      {l.donationReference ? (
                        <div className="text-[10px] text-ink-muted">{String(l.donationReference)}</div>
                      ) : null}
                      {l.payerUpiId ? (
                        <div className="text-[10px] text-forest break-all">UPI: {String(l.payerUpiId)}</div>
                      ) : null}
                    </td>
                    <td className="pr-2">{String(l.eventType)}</td>
                    <td className="pr-2 font-semibold whitespace-nowrap">
                      ₹{Number(l.amount || 0).toLocaleString("en-IN")}
                    </td>
                    <td className="pr-2">
                      <div className="font-medium">{String(l.projectName || l.projectCode || "—")}</div>
                      {l.projectName && l.projectCode ? (
                        <div className="font-mono text-[10px] text-ink-muted">{String(l.projectCode)}</div>
                      ) : null}
                    </td>
                    <td className="pr-2">
                      <div className="font-medium">{String(l.staffName || "—")}</div>
                      {l.staffCode ? (
                        <div className="font-mono text-[10px] text-ink-muted">
                          {String(l.staffCode)}
                          {l.staffId ? ` · ID #${String(l.staffId)}` : ""}
                        </div>
                      ) : null}
                    </td>
                    <td className="pr-2">{String(l.actorUsername)}</td>
                    <td>{l.createdAt ? new Date(String(l.createdAt)).toLocaleDateString("en-IN") : "—"}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      )}
    </Card>
  );
}
