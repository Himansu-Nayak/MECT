"use client";

import React, { useEffect, useState, useCallback } from "react";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { Input } from "@/components/ui/Input";
import {
  adminListPaymentIntelligence,
  adminGetPaymentDetail,
  downloadPaymentIntelligenceCsv,
  type PaymentIntelligenceFilterParams,
} from "@/lib/collection-api";
import { Download, Eye, X } from "lucide-react";

export function PaymentIntelligenceView({
  token,
  onError,
}: {
  token: string;
  onError?: (msg: string) => void;
}) {
  const [rows, setRows] = useState<Array<Record<string, unknown>>>([]);
  const [filters, setFilters] = useState<PaymentIntelligenceFilterParams>({});
  const [loading, setLoading] = useState(true);
  const [detail, setDetail] = useState<Record<string, unknown> | null>(null);

  const load = useCallback(
    async (f: PaymentIntelligenceFilterParams = filters) => {
      setLoading(true);
      try {
        setRows(await adminListPaymentIntelligence(token, f));
      } catch (e) {
        onError?.(e instanceof Error ? e.message : "Unable to load payment intelligence");
      } finally {
        setLoading(false);
      }
    },
    [token, filters, onError]
  );

  useEffect(() => {
    let active = true;
    adminListPaymentIntelligence(token, {})
      .then((v) => {
        if (active) setRows(v);
      })
      .catch((e) => {
        if (active) onError?.(e instanceof Error ? e.message : "Unable to load payment intelligence");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [token]);

  const openDetail = async (ref: string) => {
    try {
      setDetail(await adminGetPaymentDetail(token, ref));
    } catch (e) {
      onError?.(e instanceof Error ? e.message : "Unable to load payment details");
    }
  };

  return (
    <Card className="p-4 sm:p-5 bg-white space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="min-w-0">
          <h2 className="font-serif text-lg font-bold text-forest">Donation Payment Intelligence</h2>
          <p className="text-xs text-ink-muted">
            Provider-verified payer UPI IDs, UTR references, staff attribution, and full payment audit details.
          </p>
        </div>
        <Button
          size="sm"
          variant="outline"
          onClick={async () => {
            try {
              const csv = await downloadPaymentIntelligenceCsv(token, filters);
              const blob = new Blob([csv], { type: "text/csv" });
              const url = URL.createObjectURL(blob);
              const a = document.createElement("a");
              a.href = url;
              a.download = "mect-payment-intelligence.csv";
              a.click();
            } catch (e) {
              onError?.(e instanceof Error ? e.message : "CSV export failed");
            }
          }}
        >
          <Download className="w-4 h-4" /> Export CSV
        </Button>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-2">
        <Input
          placeholder="Donation Ref (MECT-DON-...)"
          value={filters.donationReference || ""}
          onChange={(e) => setFilters({ ...filters, donationReference: e.target.value })}
          className="h-8 text-xs"
        />
        <Input
          placeholder="Search Payer UPI ID"
          value={filters.payerUpiId || ""}
          onChange={(e) => setFilters({ ...filters, payerUpiId: e.target.value })}
          className="h-8 text-xs"
        />
        <Input
          placeholder="Staff Code"
          value={filters.staffCode || ""}
          onChange={(e) => setFilters({ ...filters, staffCode: e.target.value })}
          className="h-8 text-xs"
        />
        <Input
          placeholder="Project Code"
          value={filters.projectCode || ""}
          onChange={(e) => setFilters({ ...filters, projectCode: e.target.value })}
          className="h-8 text-xs"
        />
        <select
          aria-label="Filter by payment status"
          value={filters.status || ""}
          onChange={(e) => setFilters({ ...filters, status: e.target.value })}
          className="h-8 text-xs border border-border-warm rounded-xs px-2 bg-white"
        >
          <option value="">All Statuses</option>
          <option value="SUCCESSFUL">SUCCESSFUL</option>
          <option value="PENDING">PENDING</option>
          <option value="PENDING_VERIFICATION">PENDING_VERIFICATION</option>
          <option value="FAILED">FAILED</option>
          <option value="EXPIRED">EXPIRED</option>
          <option value="REFUNDED">REFUNDED</option>
        </select>
        <Input
          type="date"
          aria-label="From date"
          value={filters.dateFrom || ""}
          onChange={(e) => setFilters({ ...filters, dateFrom: e.target.value })}
          className="h-8 text-xs"
        />
        <Input
          type="date"
          aria-label="To date"
          value={filters.dateTo || ""}
          onChange={(e) => setFilters({ ...filters, dateTo: e.target.value })}
          className="h-8 text-xs"
        />
        <Button size="sm" variant="primary" onClick={() => load(filters)}>
          Search / Apply
        </Button>
      </div>

      {loading ? (
        <p className="py-6 text-center text-xs text-ink-muted">Loading payment records...</p>
      ) : (
        <>
          <div className="hidden md:block overflow-x-auto">
            <table className="w-full text-xs text-left">
              <thead>
                <tr className="border-b">
                  <th className="py-2 pr-2">Donation Ref</th>
                  <th className="pr-2">Donor</th>
                  <th className="pr-2">Payer UPI ID</th>
                  <th className="pr-2">Method / UTR</th>
                  <th className="pr-2">Amount</th>
                  <th className="pr-2">Status</th>
                  <th className="pr-2">Staff / Project</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {rows.length === 0 ? (
                  <tr>
                    <td colSpan={8} className="py-4 text-center text-ink-muted">
                      No donations match the current filters.
                    </td>
                  </tr>
                ) : (
                  rows.map((r) => (
                    <tr key={String(r.donationReference)} className="border-b border-border-warm/40">
                      <td className="py-2 pr-2 font-mono break-all">{String(r.donationReference)}</td>
                      <td className="pr-2 min-w-0">
                        <div className="font-medium break-words">{String(r.donorName || "—")}</div>
                        <div className="text-[10px] text-ink-muted break-all">
                          {String(r.donorPhone || "Not provided by payment provider")}
                        </div>
                      </td>
                      <td className="pr-2 font-mono break-all">
                        {r.payerUpiId ? (
                          <span className="text-forest font-semibold">{String(r.payerUpiId)}</span>
                        ) : (
                          <span className="text-ink-muted">Not provided by payment provider</span>
                        )}
                      </td>
                      <td className="pr-2">
                        <div>{String(r.paymentMethodType || r.paymentMethod || "—")}</div>
                        <div className="text-[10px] font-mono text-ink-muted break-all">
                          {String(r.bankReference || "Not provided by payment provider")}
                        </div>
                      </td>
                      <td className="pr-2 font-semibold whitespace-nowrap">
                        ₹{Number(r.amount || 0).toLocaleString("en-IN")}
                      </td>
                      <td className="pr-2">{String(r.status)}</td>
                      <td className="pr-2 min-w-0">
                        <div className="break-words">{String(r.staffName || r.staffCode || "Direct")}</div>
                        <div className="text-[10px] text-ink-muted break-words">
                          {String(r.projectName || r.projectCode || "General")}
                        </div>
                      </td>
                      <td>
                        <Button size="sm" variant="outline" onClick={() => openDetail(String(r.donationReference))}>
                          <Eye className="w-3.5 h-3.5" /> Details
                        </Button>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>

          <div className="md:hidden space-y-3">
            {rows.length === 0 ? (
              <p className="py-4 text-center text-xs text-ink-muted">No donations match the current filters.</p>
            ) : (
              rows.map((r) => (
                <div key={String(r.donationReference)} className="p-3 rounded-xs border border-border-warm space-y-1.5 text-xs">
                  <div className="flex items-start justify-between gap-2">
                    <span className="font-mono font-semibold text-forest break-all">{String(r.donationReference)}</span>
                    <span className="font-semibold shrink-0">₹{Number(r.amount || 0).toLocaleString("en-IN")}</span>
                  </div>
                  <div className="text-ink-muted break-words">
                    {String(r.donorName || "—")} · {String(r.status)}
                  </div>
                  <div className="break-all">
                    <span className="text-ink-muted">Payer UPI:</span>{" "}
                    {r.payerUpiId ? <strong className="text-forest">{String(r.payerUpiId)}</strong> : "Not provided by payment provider"}
                  </div>
                  <div className="break-words">
                    <span className="text-ink-muted">Staff / Project:</span>{" "}
                    {String(r.staffName || r.staffCode || "Direct")} · {String(r.projectName || r.projectCode || "General")}
                  </div>
                  <Button size="sm" variant="outline" onClick={() => openDetail(String(r.donationReference))}>
                    <Eye className="w-3.5 h-3.5" /> View Full Details
                  </Button>
                </div>
              ))
            )}
          </div>
        </>
      )}

      {detail && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <div className="bg-white rounded-sm max-w-2xl w-full max-h-[85vh] overflow-y-auto p-5 sm:p-6 space-y-4">
            <div className="flex items-start justify-between gap-2">
              <div className="min-w-0">
                <h3 className="font-serif text-lg font-bold text-forest break-all">{String(detail.donationReference)}</h3>
                <p className="text-xs text-ink-muted">Complete Payment Intelligence Record</p>
              </div>
              <Button size="sm" variant="outline" onClick={() => setDetail(null)}>
                <X className="w-4 h-4" />
              </Button>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
              {[
                ["Donor Name", detail.donorName],
                ["Donor Phone", detail.donorPhone],
                ["Donor Email", detail.donorEmail],
                ["Actual Payer UPI ID", detail.payerUpiId],
                ["Payment Method", detail.paymentMethodType || detail.paymentMethod],
                ["UPI Channel", detail.upiChannel],
                ["Amount", `₹${Number(detail.amount || 0).toLocaleString("en-IN")} ${String(detail.currency || "INR")}`],
                ["Payment Status", detail.status],
                ["Cashfree Order ID", detail.cfOrderId || detail.providerOrderId],
                ["Cashfree Payment ID", detail.providerPaymentId],
                ["UTR / Bank Reference", detail.bankReference],
                ["Payment Timestamp", detail.paymentTimestamp ? new Date(String(detail.paymentTimestamp)).toLocaleString("en-IN") : null],
                ["Associated Staff", detail.staffName],
                ["Staff Code", detail.staffCode],
                ["Collection Project", detail.projectName],
                ["Collection Project Code", detail.projectCode],
                ["Programme", detail.programmeName],
                ["Donation Purpose", detail.purpose],
              ].map(([label, val]) => (
                <div key={String(label)} className="p-2.5 bg-cream/60 rounded-xs border border-border-warm/50 min-w-0">
                  <span className="text-[11px] text-ink-muted block">{String(label)}</span>
                  <strong className="text-forest break-words break-all">
                    {val !== null && val !== undefined && String(val).trim() !== "" ? String(val) : "Not provided by payment provider"}
                  </strong>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </Card>
  );
}
