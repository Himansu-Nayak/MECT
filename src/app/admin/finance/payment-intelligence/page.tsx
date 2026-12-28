"use client";

import React, { useState } from "react";
import { useAdminAuth } from "@/context/AdminAuthContext";
import { AdminPageHeader } from "@/components/admin/AdminPageHeader";
import { PaymentIntelligenceView } from "@/components/admin/PaymentIntelligenceView";

export default function AdminPaymentIntelligencePage() {
  const { token } = useAdminAuth();
  const [error, setError] = useState<string | null>(null);

  if (!token) return null;

  return (
    <div className="space-y-6">
      <AdminPageHeader
        title="Payment Intelligence"
        description="Authorized administrator view of payer UPI IDs, UTR/bank references, Cashfree IDs, and staff/project attribution."
        error={error}
      />
      <PaymentIntelligenceView token={token} onError={setError} />
    </div>
  );
}
