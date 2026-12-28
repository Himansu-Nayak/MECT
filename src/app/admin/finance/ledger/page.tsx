"use client";

import React, { useState } from "react";
import { useAdminAuth } from "@/context/AdminAuthContext";
import { AdminPageHeader } from "@/components/admin/AdminPageHeader";
import { FinancialLedgerView } from "@/components/admin/FinancialLedgerView";

export default function AdminFinancialLedgerPage() {
  const { token } = useAdminAuth();
  const [error, setError] = useState<string | null>(null);

  if (!token) return null;

  return (
    <div className="space-y-6">
      <AdminPageHeader
        title="Immutable Financial Ledger"
        description="Single authoritative ledger linking verified donations, cash handovers, bank deposits, and approved expenses."
        error={error}
      />
      <FinancialLedgerView token={token} onError={setError} />
    </div>
  );
}
