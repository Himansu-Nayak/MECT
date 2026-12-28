"use client";

import React, { useEffect, useState } from "react";
import { useAdminAuth } from "@/context/AdminAuthContext";
import { AdminPageHeader } from "@/components/admin/AdminPageHeader";
import { Card } from "@/components/ui/Card";
import { adminListProjects } from "@/lib/collection-api";

export default function AdminProgrammesAndTargetsPage() {
  const { token } = useAdminAuth();
  const [projects, setProjects] = useState<Array<Record<string, unknown>>>([]);
  const [err, setErr] = useState<string | null>(null);

  useEffect(() => {
    if (!token) return;
    adminListProjects(token).then(setProjects).catch((e) => setErr(e instanceof Error ? e.message : "Failed to load targets"));
  }, [token]);

  return (
    <div className="space-y-6">
      <AdminPageHeader title="Programmes & Collection Targets" description="Track funding targets across active MECT initiatives and charitable programmes." error={err} />
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {projects.map((p) => (
          <Card key={String(p.id)} className="p-4 bg-white space-y-2">
            <div className="flex items-center justify-between gap-2 text-xs">
              <span className="font-mono text-ink-muted">{String(p.projectCode)}</span>
              <span className="font-semibold text-forest">{String(p.status)}</span>
            </div>
            <h3 className="font-serif font-bold text-forest text-base">{String(p.name)}</h3>
            <p className="text-xs text-ink-muted">{String(p.objective || "Institutional trust initiative")}</p>
            <div className="pt-2 border-t border-border-warm text-xs flex justify-between">
              <span className="text-ink-muted">Target:</span>
              <strong className="font-mono text-forest">₹{Number(p.fundingTarget || 0).toLocaleString("en-IN")}</strong>
            </div>
          </Card>
        ))}
        {projects.length === 0 && (
          <Card className="p-6 bg-white text-xs text-ink-muted md:col-span-2 lg:col-span-3 text-center">
            No collection projects configured yet.
          </Card>
        )}
      </div>
    </div>
  );
}
