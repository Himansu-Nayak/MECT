"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import { useAdminAuth } from "@/context/AdminAuthContext";
import { AdminPageHeader } from "@/components/admin/AdminPageHeader";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { adminCollectionSummary } from "@/lib/collection-api";
import { SearchCheck, BookOpenCheck, QrCode, FileSpreadsheet, History, HandHeart } from "lucide-react";

export default function AdminFinanceDashboardPage() {
  const { token } = useAdminAuth();
  const [summary, setSummary] = useState<Record<string, number>>({});
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!token) return;
    adminCollectionSummary(token).then(setSummary).catch((e) => setError(e instanceof Error ? e.message : "Failed to load finance summary"));
  }, [token]);

  const cards = [
    ["Total Verified Donations", summary.totalVerifiedDonations, "text-forest"],
    ["Online Verified", summary.onlineVerifiedTotal, "text-forest"],
    ["Cash Verified", summary.cashVerifiedTotal, "text-forest"],
    ["Pending Online Claims", summary.pendingOnlineClaimsTotal, "text-amber-700"],
    ["Pending Cash / Handover", summary.cashRecordedPendingTotal, "text-amber-700"],
    ["Bank Deposits", summary.cashBankDepositedTotal, "text-forest"],
    ["Reconciled Deposits", summary.cashBankReconciledTotal, "text-forest"],
    ["Approved Expenses", summary.approvedExpensesTotal, "text-ink"],
    ["Refunds", summary.refundsTotal, "text-red-700"],
    ["Available Net Balance", summary.availableNetBalance, "text-terracotta-dark"],
  ] as const;

  const links = [
    { href: "/admin/donors", label: "Donations & UTR Queue", desc: "Verify SBI direct transfers & receipts", icon: HandHeart },
    { href: "/admin/finance/payment-intelligence", label: "Payment Intelligence", desc: "Search payer UPI IDs, UTRs & full audit details", icon: SearchCheck },
    { href: "/admin/finance/ledger", label: "Financial Ledger", desc: "Immutable double-verified ledger & filters", icon: BookOpenCheck },
    { href: "/admin/finance/qr-collections", label: "QR & Cash Collections", desc: "Verify staff cash collections & handovers", icon: QrCode },
    { href: "/admin/finance/reports", label: "Reports & Bank Deposits", desc: "Record bank deposits & export CSV reports", icon: FileSpreadsheet },
    { href: "/admin/finance/reconciliation", label: "Historical Reconciliation", desc: "Dry-run audit & evidence-backed attribution", icon: History },
  ];

  return (
    <div className="space-y-6">
      <AdminPageHeader
        title="Finance & Donations Overview"
        description="Authoritative trust financial balances, verified donation totals, and reconciliation modules."
        error={error}
        actions={
          <Link href="/admin/finance/payment-intelligence">
            <Button size="sm" variant="primary">Open Payment Intelligence</Button>
          </Link>
        }
      />

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
        {cards.map(([label, val, cls]) => (
          <Card key={label} className="p-4 bg-white">
            <span className="text-xs text-ink-muted block">{label}</span>
            <strong className={`text-lg font-serif ${cls}`}>₹{Number(val || 0).toLocaleString("en-IN")}</strong>
          </Card>
        ))}
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
        {links.map((item) => {
          const Icon = item.icon;
          return (
            <Link key={item.href} href={item.href}>
              <Card className="p-5 bg-white hover:border-forest transition-colors h-full space-y-2">
                <div className="flex items-center gap-2 text-forest font-serif font-bold text-base">
                  <Icon className="w-4 h-4 text-terracotta shrink-0" />
                  <span>{item.label}</span>
                </div>
                <p className="text-xs text-ink-muted">{item.desc}</p>
              </Card>
            </Link>
          );
        })}
      </div>
    </div>
  );
}
