"use client";

import React, { useEffect, useState } from "react";
import { AdminPageHeader } from "@/components/admin/AdminPageHeader";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";

const API_BASE = process.env.NEXT_PUBLIC_API_BASE_URL || "/api/v1";

export default function AdminSystemHealthPage() {
  const [health, setHealth] = useState<Record<string, unknown> | null>(null);
  const [gateway, setGateway] = useState<Record<string, unknown> | null>(null);
  const [err, setErr] = useState<string | null>(null);

  const check = async () => {
    setErr(null);
    try {
      const [hRes, gRes] = await Promise.all([
        fetch(`${API_BASE}/health`),
        fetch(`${API_BASE}/public/payment-config`),
      ]);
      setHealth(hRes.ok ? await hRes.json() : { status: `HTTP ${hRes.status}` });
      setGateway(gRes.ok ? await gRes.json() : { status: `HTTP ${gRes.status}` });
    } catch (e) {
      setErr(e instanceof Error ? e.message : "Health check failed");
    }
  };

  useEffect(() => {
    let active = true;
    Promise.all([fetch(`${API_BASE}/health`), fetch(`${API_BASE}/public/payment-config`)])
      .then(async ([hRes, gRes]) => {
        if (!active) return;
        setHealth(hRes.ok ? await hRes.json() : { status: `HTTP ${hRes.status}` });
        setGateway(gRes.ok ? await gRes.json() : { status: `HTTP ${gRes.status}` });
      })
      .catch((e) => { if (active) setErr(e instanceof Error ? e.message : "Health check failed"); });
    return () => { active = false; };
  }, []);

  return (
    <div className="space-y-6">
      <AdminPageHeader
        title="System Health & Integration Status"
        description="Live backend API health and public payment gateway configuration status."
        error={err}
        actions={<Button size="sm" variant="outline" onClick={check}>Refresh Status</Button>}
      />
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        <Card className="p-5 bg-white space-y-2 text-xs">
          <h2 className="font-serif text-lg font-bold text-forest">Backend Service</h2>
          <pre className="p-3 bg-cream rounded-xs overflow-x-auto font-mono text-[11px]">
            {health ? JSON.stringify(health, null, 2) : "Checking..."}
          </pre>
        </Card>
        <Card className="p-5 bg-white space-y-2 text-xs">
          <h2 className="font-serif text-lg font-bold text-forest">Payment Gateway Status</h2>
          <pre className="p-3 bg-cream rounded-xs overflow-x-auto font-mono text-[11px]">
            {gateway ? JSON.stringify(gateway, null, 2) : "Checking..."}
          </pre>
        </Card>
      </div>
    </div>
  );
}
