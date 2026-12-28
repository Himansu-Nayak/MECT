"use client";

import React from "react";
import Link from "next/link";
import { AdminPageHeader } from "@/components/admin/AdminPageHeader";
import { Card } from "@/components/ui/Card";
import { GraduationCap, HeartHandshake, FileText, FileEdit, Image as ImageIcon, MessageSquare } from "lucide-react";

export default function AdminOrganizationPage() {
  const modules = [
    { href: "/admin/scholarships", label: "Beneficiary Scholarships", desc: "Review student scholarship applications and disbursements.", icon: GraduationCap },
    { href: "/admin/volunteers", label: "Volunteer Management", desc: "Approve and coordinate field volunteers in Odisha.", icon: HeartHandshake },
    { href: "/admin/inquiries", label: "Public Inquiries", desc: "Respond to supporter and institutional inquiries.", icon: MessageSquare },
    { href: "/admin/documents", label: "Statutory & Public Documents", desc: "Manage 12A, 80G, CSR-1, and annual audit PDFs.", icon: FileText },
    { href: "/admin/cms", label: "CMS Pages", desc: "Maintain institutional narrative and programme copy.", icon: FileEdit },
    { href: "/admin/media", label: "Media Library", desc: "Manage verified institutional photographs and assets.", icon: ImageIcon },
  ];

  return (
    <div className="space-y-6">
      <AdminPageHeader
        title="Organization & Compliance"
        description="Mahaveer Educational & Charitable Trust (MECT) institutional governance, beneficiaries, and statutory records."
      />
      <Card className="p-5 bg-white space-y-2 text-xs">
        <h2 className="font-serif text-lg font-bold text-forest">Trust Registration & Statutory Status</h2>
        <p className="text-ink-muted">
          Mahaveer Educational &amp; Charitable Trust operates educational and community welfare initiatives in Western Odisha with 12A/80G tax-exemption receipts and public statutory disclosures.
        </p>
      </Card>
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
        {modules.map((m) => {
          const Icon = m.icon;
          return (
            <Link key={m.href} href={m.href}>
              <Card className="p-5 bg-white hover:border-forest transition-colors h-full space-y-2">
                <div className="flex items-center gap-2 font-serif font-bold text-forest text-base">
                  <Icon className="w-4 h-4 text-terracotta shrink-0" />
                  <span>{m.label}</span>
                </div>
                <p className="text-xs text-ink-muted">{m.desc}</p>
              </Card>
            </Link>
          );
        })}
      </div>
    </div>
  );
}
