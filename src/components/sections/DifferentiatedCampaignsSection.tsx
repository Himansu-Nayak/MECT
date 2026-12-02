"use client";

import React from "react";
import Link from "next/link";
import Image from "next/image";
import dynamic from "next/dynamic";
import { Container } from "@/components/ui/Container";
import { Button } from "@/components/ui/Button";
import { Badge } from "@/components/ui/Badge";
import { Reveal } from "@/components/ui/MotionPrimitives";

const HanumanMurti3DExperience = dynamic(
  () =>
    import("@/components/campaigns/HanumanMurti3DExperience").then(
      (mod) => mod.HanumanMurti3DExperience
    ),
  {
    ssr: false,
    loading: () => (
      <div className="h-[210px] w-full bg-[#16221D] rounded-xs border border-sand/20 flex items-center justify-center text-xs text-sand/70 font-mono">
        Loading 3D Landmark Viewport...
      </div>
    ),
  }
);
import {
  GraduationCap,
  Sparkles,
  ArrowRight,
  ShieldAlert,
  ShieldCheck,
  Landmark,
  Heart,
  FileCheck2,
  Lock,
  RotateCw,
  MapPin,
} from "lucide-react";

/**
 * MECT Phase 27 — Section 07: Differentiated Campaigns & Cultural Heritage
 *
 * Upgraded with:
 * - Animated educational target telemetry meter
 * - Enhanced interactive Hanuman Murti 3D WebGL orbital viewport
 * - Strict ring-fenced sub-ledger accounting disclosure (HANUMAN_MURTI)
 */
export function DifferentiatedCampaignsSection() {
  return (
    <section
      id="campaigns-and-initiatives"
      aria-labelledby="campaigns-heading"
      className="py-16 sm:py-20 md:py-24 bg-[#FAF7F2] border-b border-[#E7E0D5] scroll-mt-16 relative overflow-hidden"
    >
      <Container size="default" className="space-y-12 sm:space-y-16 max-w-[1520px]">
        {/* Section Header */}
        <div className="max-w-3xl space-y-4">
          <Reveal direction="up">
            <div className="inline-flex items-center gap-2 rounded-xs border border-terracotta/30 bg-terracotta/10 px-3 py-1 text-[11px] font-mono uppercase tracking-[0.14em] text-terracotta-dark shadow-xs">
              <Sparkles className="w-3.5 h-3.5 text-terracotta-dark shrink-0" aria-hidden="true" />
              <span>Section 07 • Differentiated Campaigns &amp; Initiatives</span>
            </div>
          </Reveal>

          <Reveal direction="up" delay={0.06}>
            <h2
              id="campaigns-heading"
              className="font-serif text-[clamp(1.9rem,3.2vw,3rem)] font-bold text-ink tracking-tight leading-[1.14] [text-wrap:balance]"
            >
              Differentiated Priorities: Educational Opportunity vs. Cultural Landmark
            </h2>
          </Reveal>

          <Reveal direction="up" delay={0.12}>
            <p className="text-sm sm:text-base text-ink-secondary leading-relaxed font-sans">
              MECT enforces strict statutory and accounting segregation between grassroots youth tuition sponsorships and cultural initiatives. Each campaign operates under separate project dockets, distinct bank sub-ledgers, and dedicated utilization records.
            </p>
          </Reveal>
        </div>

        {/* Dual Architectural Split Grid */}
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-8 items-stretch">
          {/* =========================================================================
              CAMPAIGN 01: HIGHER EDUCATION SPONSORSHIP (Humanitarian Ivory Ledger)
              ========================================================================= */}
          <Reveal direction="up" delay={0.05} className="h-full">
            <div className="p-7 sm:p-9 bg-white rounded-[2px] border border-[#E7E0D5] hover:border-terracotta/40 transition-all shadow-xs flex flex-col justify-between space-y-6 h-full">
              <div className="space-y-5">
                {/* Header Badge */}
                <div className="flex items-center justify-between gap-2 flex-wrap pb-3.5 border-b border-[#E7E0D5]">
                  <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-[2px] text-[10px] font-mono uppercase tracking-wider bg-terracotta/10 text-terracotta-dark font-bold">
                    Educational Sponsorship
                  </span>
                  <span className="text-[11px] font-mono text-terracotta font-semibold">
                    Target Awaiting Sponsorship
                  </span>
                </div>

                <div className="flex items-start gap-4">
                  <div className="w-12 h-12 rounded-full bg-terracotta/10 text-terracotta flex items-center justify-center shrink-0">
                    <GraduationCap className="w-6 h-6 text-terracotta" aria-hidden="true" />
                  </div>
                  <div>
                    <h3 className="font-serif text-xl sm:text-2xl font-bold text-ink">
                      Higher Education Target: Up to 200 Students
                    </h3>
                    <p className="text-xs text-terracotta-dark font-mono font-semibold mt-0.5">
                      Status: Proposed Target (Confirmed Funded: 0 / 200)
                    </p>
                  </div>
                </div>

                {/* Authentic Educational Cohort Visual */}
                <div className="relative h-[210px] w-full rounded-[2px] overflow-hidden border border-[#E7E0D5] bg-[#16221D] shadow-xs">
                  <Image
                    src="/images/programmes/field_photo_1.webp"
                    alt="MECT remedial rural education learning center and scholarship cohort in Balangir district"
                    fill
                    sizes="(max-width: 1024px) 100vw, 50vw"
                    className="object-cover object-center"
                  />
                  <div className="absolute inset-0 bg-gradient-to-t from-black/60 via-transparent to-transparent pointer-events-none" />
                  <div className="absolute bottom-2 left-2 right-2 flex items-center justify-between text-[10px] font-mono text-white/90">
                    <span className="bg-black/60 px-2 py-0.5 rounded-[2px] backdrop-blur-xs">Balangir Field Centre</span>
                    <span className="bg-black/60 px-2 py-0.5 rounded-[2px] backdrop-blur-xs">Target Intake Window</span>
                  </div>
                </div>

                {/* Target Intake Progress Bar */}
                <div className="p-3.5 bg-[#FAF7F2] rounded-[2px] border border-[#E7E0D5] space-y-2">
                  <div className="flex items-center justify-between text-xs font-mono">
                    <span className="text-ink font-bold">Sponsorship Window Telemetry:</span>
                    <span className="text-terracotta font-semibold">0 / 200 Funded</span>
                  </div>
                  <div className="h-2 w-full bg-white rounded-full overflow-hidden border border-[#E7E0D5]">
                    <div className="h-full bg-terracotta/30 w-[2%]" />
                  </div>
                  <div className="text-[10.5px] text-ink-muted font-sans leading-snug">
                    Awaiting formal Board intake window and dedicated corporate/individual sponsorship pledges.
                  </div>
                </div>

                <p className="text-xs sm:text-sm text-ink-secondary leading-relaxed font-sans">
                  Targeting need-cum-merit college fee sponsorships for eligible 10th and 12th pass students across Western Odisha. Confirmed funded places currently stand at zero based on active registers, awaiting formal Trust intake sanction.
                </p>

                {/* Direct Disbursal Guarantee Box */}
                <div className="p-4 bg-[#FAF7F2] rounded-[2px] border border-[#E7E0D5] text-xs text-ink space-y-2 font-sans">
                  <div className="flex items-start gap-2.5">
                    <ShieldAlert className="w-4 h-4 text-terracotta shrink-0 mt-0.5" aria-hidden="true" />
                    <span className="text-[11.5px] text-ink-secondary leading-snug">
                      <strong className="text-ink font-semibold">Direct Disbursal Guarantee:</strong> Grants remit directly from the Trust account to accredited universities, colleges, and polytechnics via RTGS/NEFT against official fee vouchers. Zero intermediary cash disbursements.
                    </span>
                  </div>
                </div>
              </div>

              <div className="pt-2 flex flex-wrap items-center gap-3">
                <Link href="/scholarships">
                  <Button variant="primary" size="sm" className="font-bold bg-terracotta hover:bg-terracotta-dark text-white">
                    <span>View Scholarship Criteria</span>
                    <ArrowRight className="w-3.5 h-3.5 ml-1.5" aria-hidden="true" />
                  </Button>
                </Link>
                <Link href="/donate?programme=HIGHER_EDUCATION">
                  <Button variant="outline" size="sm" className="border-[#E7E0D5] text-ink hover:bg-[#FAF7F2]">
                    <Heart className="w-3.5 h-3.5 mr-1.5 text-terracotta" />
                    <span>Sponsor a Student Grant</span>
                  </Button>
                </Link>
              </div>
            </div>
          </Reveal>

          {/* =========================================================================
              CAMPAIGN 02: HANUMAN MURTI PROJECT (Architectural Dark Green Monument)
              ========================================================================= */}
          <Reveal direction="up" delay={0.1} className="h-full">
            <article
              aria-labelledby="hanuman-murti-card-heading"
              className="p-6 sm:p-8 lg:p-9 bg-[#0F1A15] text-[#F7F3EA] rounded-[4px] border border-[#C4924A]/25 hover:border-[#C4924A]/50 transition-colors duration-300 shadow-md flex flex-col justify-between gap-6 h-full"
            >
              <div className="space-y-5">
                {/* A. Project Identity */}
                <header className="space-y-4">
                  <div className="flex items-center justify-between gap-2 pb-3 border-b border-white/10">
                    <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-[2px] text-[10px] font-mono uppercase tracking-[0.14em] bg-[#16261F] text-[#E5C499] border border-[#C4924A]/40 font-semibold">
                      HANUMAN MURTI PROJECT
                    </span>
                    <span className="text-[10px] font-mono uppercase tracking-wider text-[#C4924A]/90">
                      Cultural Landmark
                    </span>
                  </div>

                  <div className="flex items-start gap-3.5">
                    <div className="w-11 h-11 rounded-full bg-[#16261F] border border-[#C4924A]/45 text-[#C4924A] flex items-center justify-center shrink-0 mt-0.5">
                      <Landmark className="w-5 h-5" aria-hidden="true" />
                    </div>
                    <h3
                      id="hanuman-murti-card-heading"
                      className="font-serif text-[1.35rem] sm:text-2xl lg:text-[1.6rem] font-bold text-[#F7F3EA] leading-[1.22] tracking-tight break-words min-w-0"
                    >
                      Odisha’s Tallest Statue of Bajrangbali
                    </h3>
                  </div>
                </header>

                {/* B. Dedicated Location & Landmark Panel */}
                <div className="px-3.5 py-3 bg-[#15241D] rounded-[3px] border border-white/10 border-l-2 border-l-[#C4924A] flex items-start gap-3">
                  <MapPin className="w-4 h-4 text-[#C4924A] shrink-0 mt-0.5" aria-hidden="true" />
                  <div className="grid grid-cols-1 gap-1 min-w-0 text-xs">
                    <div className="leading-snug break-words">
                      <span className="text-[10px] font-mono uppercase tracking-wider text-[#C4924A] mr-1.5">
                        Location:
                      </span>
                      <span className="text-[#F7F3EA] font-medium">
                        Anilasari, Phitila, Balangir, Odisha
                      </span>
                    </div>
                    <div className="leading-snug break-words">
                      <span className="text-[10px] font-mono uppercase tracking-wider text-[#C4924A] mr-1.5">
                        Landmark:
                      </span>
                      <span className="text-[#E5C499] font-sans">
                        In Front of Mahaveer Vihar
                      </span>
                    </div>
                  </div>
                </div>

                {/* C. Interactive 3D Hanuman Murti Experience */}
                <div className="rounded-[3px] overflow-hidden border border-[#C4924A]/25 bg-[#0A110E] shadow-inner">
                  <div className="px-3 py-1.5 bg-[#131F1A] border-b border-white/10 flex items-center justify-between gap-2 text-[10px] font-mono">
                    <span className="uppercase tracking-wider text-[#E5C499]/90 truncate">
                      3D Architectural Vision
                    </span>
                    <span className="inline-flex items-center gap-1 text-[#C4924A] shrink-0">
                      <RotateCw className="w-3 h-3" aria-hidden="true" />
                      <span>Interactive 3D Viewport</span>
                    </span>
                  </div>
                  <HanumanMurti3DExperience
                    className="h-[215px] sm:h-[225px] w-full !border-0 !rounded-none !shadow-none"
                    variant="card"
                  />
                </div>

                {/* D. Dedicated Financial Information & Sub-Ledger Segregation */}
                <div className="pt-1">
                  <div className="p-3.5 sm:p-4 bg-[#14221C] rounded-[3px] border border-white/10 space-y-2.5">
                    <div className="flex flex-wrap items-center justify-between gap-2 pb-2 border-b border-white/10">
                      <div className="inline-flex items-center gap-1.5 font-mono text-[10.5px] uppercase tracking-wider text-[#C4924A] font-semibold">
                        <Lock className="w-3.5 h-3.5 shrink-0" aria-hidden="true" />
                        <span>RING-FENCED SUB-LEDGER ACCOUNTING</span>
                      </div>
                      <span className="px-2 py-0.5 rounded-[2px] bg-[#0F1A15] border border-[#C4924A]/35 text-[10px] font-mono text-[#E5C499] font-semibold">
                        HANUMAN_MURTI
                      </span>
                    </div>
                    <p className="text-[11px] font-mono text-[#E5C499] leading-snug break-words">
                      Sub-Ledger: HANUMAN_MURTI • Separate Dedicated Bank Account
                    </p>
                    <p className="text-[#F7F3EA]/80 text-[11.5px] leading-relaxed font-sans">
                      All contributions designated for the monument are isolated under Sub-Ledger{" "}
                      <code className="text-[#E5C499] font-mono">HANUMAN_MURTI</code> and cannot
                      cross-mingle with secular educational funds.
                    </p>
                  </div>
                </div>
              </div>

              {/* E. Call-to-Action Area */}
              <div className="pt-4 border-t border-white/10 flex flex-col sm:flex-row items-stretch sm:items-center gap-3">
                <Link href="/campaigns/hanuman-murti" className="w-full sm:w-auto">
                  <Button
                    variant="primary"
                    size="sm"
                    className="w-full sm:w-auto justify-center min-h-[42px] px-4 font-semibold !bg-[#C4924A] hover:!bg-[#B0803C] !text-[#0D1512] !border-0 focus-visible:ring-2 focus-visible:ring-[#E5C499]"
                  >
                    <span>Explore 3D Monument Vision</span>
                    <ArrowRight className="w-3.5 h-3.5 ml-1.5 shrink-0" aria-hidden="true" />
                  </Button>
                </Link>
                <Link href="/donate?programme=HANUMAN_MURTI" className="w-full sm:w-auto">
                  <Button
                    variant="dark-outline"
                    size="sm"
                    className="w-full sm:w-auto justify-center min-h-[42px] px-4 !border-[#C4924A]/40 !text-[#F7F3EA] hover:!border-[#C4924A] hover:!bg-[#16261F] focus-visible:ring-2 focus-visible:ring-[#E5C499]"
                  >
                    <Sparkles className="w-3.5 h-3.5 mr-1.5 text-[#C4924A] shrink-0" aria-hidden="true" />
                    <span>Support Murti Project</span>
                  </Button>
                </Link>
              </div>
            </article>
          </Reveal>
        </div>
      </Container>
    </section>
  );
}
