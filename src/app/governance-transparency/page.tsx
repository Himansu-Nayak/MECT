import React from "react";
import Link from "next/link";
import { createPageMetadata } from "@/lib/seo";
import { PageHero } from "@/components/PageHero";
import { Container } from "@/components/ui/Container";
import { SectionHeader } from "@/components/ui/SectionHeader";
import { Card } from "@/components/ui/Card";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { GovernanceTransparencyDocuments } from "@/components/governance/GovernanceTransparencyDocuments";
import { INSTITUTIONAL_DISCLOSURES } from "@/config/institutionalDisclosures";
import {
  Landmark,
  ShieldCheck,
  MapPin,
  Scale,
  ArrowRight,
  Building2,
  FileText,
} from "lucide-react";

export const metadata = createPageMetadata({
  title: "Governance & Transparency",
  description:
    "Authoritative institutional disclosures, Trust Deed identity, MCA CSR-1, NGO Darpan registration, official public documents, and governance standards for Mahaveer Educational & Charitable Trust.",
  path: "/governance-transparency",
  ogImage: "/images/og-disclosures.png",
});

export default function GovernanceTransparencyPage() {
  const { identity, offices, registrations, governanceDisclosures } = INSTITUTIONAL_DISCLOSURES;

  return (
    <div className="flex flex-col w-full bg-cream text-ink">
      <PageHero
        badge="Authoritative Institutional Register"
        title={INSTITUTIONAL_DISCLOSURES.pageTitle}
        description={INSTITUTIONAL_DISCLOSURES.pageSubtitle}
        breadcrumbs={[
          { label: "Home", href: "/" },
          { label: "Governance & Transparency" },
        ]}
      />

      {/* 1. Institutional Identity & Verified Offices */}
      <section
        id="institutional-identity"
        aria-labelledby="identity-heading"
        className="py-14 sm:py-18 bg-white border-b border-border-warm"
      >
        <Container size="default" className="space-y-8">
          <SectionHeader
            badge="01 • Institutional Identity"
            title="Legal Constitution &amp; Verified Offices"
            subtitle="Core entity details as recorded in the founding Trust Deed and official correspondence."
          />

          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
            <Card variant="elevated" className="lg:col-span-6 p-6 sm:p-8 bg-cream/60 border-border-warm space-y-4">
              <div className="flex items-center gap-2 text-xs font-mono uppercase tracking-wider text-terracotta-dark font-bold">
                <Landmark className="w-4 h-4" aria-hidden="true" />
                <span>Foundational Trust Registration</span>
              </div>
              <h2 id="identity-heading" className="font-serif text-xl sm:text-2xl font-bold text-forest">
                {identity.legalName} ({identity.shortName})
              </h2>
              <dl className="space-y-2.5 text-xs sm:text-sm font-sans pt-2 border-t border-border-warm">
                <div className="flex flex-col sm:flex-row sm:justify-between gap-1">
                  <dt className="text-ink-muted font-medium">Legal Structure</dt>
                  <dd className="text-forest font-semibold">{identity.legalStructure}</dd>
                </div>
                <div className="flex flex-col sm:flex-row sm:justify-between gap-1">
                  <dt className="text-ink-muted font-medium">Registered Trust Deed</dt>
                  <dd className="text-forest font-mono font-semibold">
                    Doc No. {identity.trustDeedNumber} ({identity.trustDeedBookVolume})
                  </dd>
                </div>
                <div className="flex flex-col sm:flex-row sm:justify-between gap-1">
                  <dt className="text-ink-muted font-medium">Execution &amp; Registration</dt>
                  <dd className="text-forest font-semibold">
                    {identity.executedDate} / {identity.registeredDate}
                  </dd>
                </div>
                <div className="flex flex-col sm:flex-row sm:justify-between gap-1">
                  <dt className="text-ink-muted font-medium">Registering Authority</dt>
                  <dd className="text-forest font-semibold">{identity.subRegistrar}</dd>
                </div>
                <div className="flex flex-col sm:flex-row sm:justify-between gap-1">
                  <dt className="text-ink-muted font-medium">Managing Trustee</dt>
                  <dd className="text-forest font-semibold">
                    {identity.managingTrustee} ({identity.managingTrusteeRole})
                  </dd>
                </div>
              </dl>
            </Card>

            <div className="lg:col-span-6 space-y-4">
              {[offices.registered, offices.administrative, offices.operational].map((office) => (
                <Card key={office.label} variant="elevated" className="p-5 bg-white border-border-warm space-y-1.5">
                  <div className="flex items-center gap-2 text-xs font-bold text-forest">
                    <MapPin className="w-4 h-4 text-terracotta shrink-0" aria-hidden="true" />
                    <span>{office.label}</span>
                  </div>
                  <p className="text-xs sm:text-sm font-semibold text-ink pl-6">{office.address}</p>
                  <p className="text-[11px] text-ink-muted pl-6 leading-relaxed">{office.verificationNote}</p>
                </Card>
              ))}
            </div>
          </div>
        </Container>
      </section>

      {/* 2. Statutory Registrations */}
      <section
        id="statutory-registrations"
        aria-labelledby="registrations-heading"
        className="py-14 sm:py-18 bg-cream border-b border-border-warm"
      >
        <Container size="default" className="space-y-8">
          <SectionHeader
            badge="02 • Statutory Registrations"
            title="Verified Public Sector &amp; CSR Registrations"
            subtitle="Active public registrations supported by inspected government enrollment records."
          />

          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            {registrations.map((reg) => (
              <Card key={reg.id} variant="elevated" className="p-6 bg-white border-border-warm flex flex-col justify-between space-y-4">
                <div className="space-y-3">
                  <div className="flex items-center justify-between gap-2 pb-2.5 border-b border-border-warm">
                    <Badge variant="forest" size="sm">
                      {reg.status}
                    </Badge>
                    <ShieldCheck className="w-4 h-4 text-terracotta shrink-0" aria-hidden="true" />
                  </div>
                  <h3 id={reg.id === "mca-csr1" ? "registrations-heading" : undefined} className="font-serif text-lg font-bold text-forest">
                    {reg.title}
                  </h3>
                  <div className="p-3 rounded-xs bg-sand-light/70 border border-border-warm">
                    <span className="text-[10px] font-mono uppercase tracking-wider text-ink-muted block">
                      Registration Number
                    </span>
                    <span className="font-mono text-sm font-bold text-forest">
                      {reg.registrationNumber}
                    </span>
                  </div>
                  <p className="text-xs text-ink-secondary leading-relaxed">{reg.summary}</p>
                </div>

                <div className="pt-3 border-t border-border-warm text-[11px] text-ink-muted space-y-1">
                  <div><strong>Authority:</strong> {reg.authority}</div>
                  <div><strong>Record:</strong> {reg.dateOrValidity}</div>
                </div>
              </Card>
            ))}
          </div>
        </Container>
      </section>

      {/* 3. Official Documents */}
      <section
        id="official-documents"
        aria-labelledby="documents-heading"
        className="py-14 sm:py-18 bg-white border-b border-border-warm"
      >
        <Container size="default" className="space-y-8">
          <SectionHeader
            badge="03 • Official Documents"
            title="Public Document Previews &amp; Archival Records"
            subtitle="Approved public copies with sensitive identifiers redacted prior to public release."
          />
          <GovernanceTransparencyDocuments />
        </Container>
      </section>

      {/* 4. Governance Disclosures */}
      <section
        id="governance-disclosures"
        aria-labelledby="disclosures-heading"
        className="py-14 sm:py-18 bg-cream border-b border-border-warm"
      >
        <Container size="default" className="space-y-8">
          <SectionHeader
            badge="04 • Governance Disclosures"
            title="Fiduciary Covenants &amp; Statutory Notices"
            subtitle="Documented governance rules, tax eligibility caveats, and financial accountability practices."
          />

          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            {governanceDisclosures.map((item) => (
              <Card key={item.title} variant="elevated" className="p-6 bg-white border-border-warm space-y-2.5">
                <div className="flex items-center gap-2 text-forest font-serif font-bold text-base sm:text-lg">
                  <Scale className="w-4 h-4 text-terracotta shrink-0" aria-hidden="true" />
                  <h3>{item.title}</h3>
                </div>
                <p className="text-xs sm:text-sm text-ink-secondary leading-relaxed font-sans">
                  {item.detail}
                </p>
              </Card>
            ))}
          </div>

          <div className="pt-4 flex flex-wrap items-center justify-between gap-4 p-6 rounded-xs bg-forest text-cream">
            <div className="space-y-1">
              <div className="flex items-center gap-2 text-xs font-mono uppercase tracking-wider text-sand">
                <Building2 className="w-4 h-4" aria-hidden="true" />
                <span>Need Official Verification or Annual Reports?</span>
              </div>
              <p className="text-xs sm:text-sm text-cream/90">
                Contact the Secretariat for formal inspection or browse our Annual Reports &amp; CSR Partnership tracks.
              </p>
            </div>
            <div className="flex flex-wrap gap-3">
              <Link href="/reports">
                <Button variant="gold" size="sm" className="font-bold">
                  <FileText className="w-4 h-4 mr-1.5" aria-hidden="true" />
                  <span>Annual Reports</span>
                </Button>
              </Link>
              <Link href="/contact">
                <Button variant="dark-outline" size="sm" className="!border-sand/50 !text-cream">
                  <span>Contact Secretariat</span>
                  <ArrowRight className="w-3.5 h-3.5 ml-1.5" aria-hidden="true" />
                </Button>
              </Link>
            </div>
          </div>
        </Container>
      </section>
    </div>
  );
}
