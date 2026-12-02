import React from "react";
import { Container } from "@/components/ui/Container";
import { Reveal, StaggerGroup, StaggerItem } from "@/components/ui/MotionPrimitives";

interface StreamNode {
  readonly stream: "ARTS" | "SCIENCE" | "COMMERCE";
  readonly seats: number;
}

interface InstitutionNodeData {
  readonly number: string;
  readonly name: string;
  readonly categoryLabel: string;
  readonly children?: readonly StreamNode[];
}

const ROOT_NODE = {
  monogram: "M",
  title: "MAHAVEER EDUCATIONAL & CHARITABLE TRUST",
  subtitle: "OUR EDUCATIONAL INSTITUTIONS",
  charterTag: "Institutional Network",
} as const;

const FEATURED_SCHOOL: InstitutionNodeData = {
  number: "01",
  name: "MAHAVEER HIGHER SECONDARY SCHOOL",
  categoryLabel: "Higher Secondary Institution",
  children: [
    { stream: "ARTS", seats: 256 },
    { stream: "SCIENCE", seats: 128 },
    { stream: "COMMERCE", seats: 64 },
  ],
};

const SIBLING_INSTITUTIONS: readonly InstitutionNodeData[] = [
  {
    number: "02",
    name: "MAHAVEER COLLEGE OF MEDICAL SCIENCE",
    categoryLabel: "Medical Sciences",
  },
  {
    number: "03",
    name: "MAHAVEER DEGREE COLLEGE",
    categoryLabel: "Undergraduate Studies",
  },
  {
    number: "04",
    name: "WESTERN INSTITUTE FOR INTEGRATED LEARNING IN MANAGEMENT",
    categoryLabel: "Management Studies",
  },
];

function StreamNodeCard({ node }: { node: StreamNode }) {
  return (
    <div className="bg-[#FDFBF7] border border-[#E7E0D5] hover:border-[#C4924A]/60 transition-colors duration-200 rounded-[2px] px-4 py-3.5 flex items-center justify-between gap-3">
      <div className="flex items-center gap-2.5 min-w-0">
        <span className="w-1.5 h-1.5 rounded-full bg-terracotta shrink-0" aria-hidden="true" />
        <span className="text-[11px] font-mono uppercase tracking-[0.14em] text-[#202020] font-semibold">
          {node.stream}
        </span>
      </div>
      <div className="flex items-baseline gap-1.5 shrink-0">
        <span className="font-serif text-2xl sm:text-[1.75rem] font-bold text-[#202020] tabular-nums leading-none">
          {node.seats}
        </span>
        <span className="text-[10px] font-mono uppercase tracking-[0.12em] text-terracotta-dark font-semibold">
          SEATS
        </span>
      </div>
    </div>
  );
}

function SiblingInstitutionCard({
  institution,
  idPrefix,
}: {
  institution: InstitutionNodeData;
  idPrefix: "desktop" | "tablet" | "mobile";
}) {
  const headingId = `tree-${idPrefix}-inst-${institution.number}`;
  return (
    <article
      aria-labelledby={headingId}
      className="h-full bg-white border border-[#E7E0D5] hover:border-[#C4924A]/65 transition-colors duration-200 rounded-[2px] shadow-xs p-6 sm:p-7 flex flex-col justify-between gap-6"
    >
      <div className="flex items-start justify-between gap-3">
        <span className="font-serif text-3xl sm:text-[2.1rem] font-bold text-[#C4924A]/85 leading-none tracking-tight select-none">
          {institution.number}
        </span>
        <span className="text-[10px] font-mono uppercase tracking-[0.14em] text-ink-muted text-right pt-1">
          {institution.categoryLabel}
        </span>
      </div>

      <div className="space-y-3">
        <div className="h-px w-full bg-[#E7E0D5]" aria-hidden="true" />
        <h3
          id={headingId}
          className="font-serif text-lg sm:text-[1.15rem] font-bold text-[#202020] tracking-tight leading-snug break-words"
        >
          {institution.name}
        </h3>
      </div>
    </article>
  );
}

function FeaturedSchoolCard({
  idPrefix,
}: {
  idPrefix: "desktop" | "tablet" | "mobile";
}) {
  const headingId = `tree-${idPrefix}-inst-${FEATURED_SCHOOL.number}`;
  const streams = FEATURED_SCHOOL.children ?? [];

  return (
    <article
      aria-labelledby={headingId}
      className="h-full bg-white border border-[#E7E0D5] border-t-[3px] border-t-terracotta rounded-[2px] shadow-xs p-6 sm:p-7 flex flex-col justify-between gap-5"
    >
      {/* School Identity Header */}
      <div className="space-y-3">
        <div className="flex items-center justify-between gap-3">
          <div className="flex items-baseline gap-2.5">
            <span className="font-serif text-3xl sm:text-[2.2rem] font-bold text-terracotta leading-none tracking-tight">
              {FEATURED_SCHOOL.number}
            </span>
            <span className="text-[10px] font-mono uppercase tracking-[0.14em] text-terracotta-dark font-semibold">
              {FEATURED_SCHOOL.categoryLabel}
            </span>
          </div>
        </div>

        <div className="h-px w-full bg-[#E7E0D5]" aria-hidden="true" />

        <h3
          id={headingId}
          className="font-serif text-xl sm:text-[1.35rem] font-bold text-[#202020] tracking-tight leading-snug break-words"
        >
          {FEATURED_SCHOOL.name}
        </h3>
      </div>

      {/* Connected Academic Stream Child Nodes */}
      <div className="relative pl-5 pt-1">
        {/* Internal Sub-Tree Spine */}
        <div
          className="absolute left-1.5 top-0 bottom-6 w-px bg-terracotta/45"
          aria-hidden="true"
        />
        <p className="text-[10.5px] font-mono uppercase tracking-[0.14em] text-terracotta-dark font-semibold mb-2.5">
          Programme-wise Seat Capacity
        </p>
        <div className="space-y-2.5">
          {streams.map((node) => (
            <div key={node.stream} className="relative">
              <span
                className="absolute -left-3.5 top-1/2 -translate-y-1/2 w-3.5 h-px bg-terracotta/45"
                aria-hidden="true"
              />
              <span
                className="absolute -left-[17px] top-1/2 -translate-y-1/2 w-1.5 h-1.5 rounded-full bg-terracotta"
                aria-hidden="true"
              />
              <StreamNodeCard node={node} />
            </div>
          ))}
        </div>
      </div>
    </article>
  );
}

/**
 * Phase 3 — Premium Institutional Tree Presentation
 *
 * Placement: Immediately after InstitutionalStorySection and before InterconnectedSafetyNetSection.
 * Design Language: Warm Ivory (#FDFBF7), Architectural Charcoal (#202020), Muted Bronze (#C4924A),
 * and MECT Terracotta, with bespoke curved SVG connectors and distinct featured vs. sibling treatment.
 */
export function EducationalInstitutionsSection() {
  const allBranches: readonly InstitutionNodeData[] = [FEATURED_SCHOOL, ...SIBLING_INSTITUTIONS];

  return (
    <section
      id="educational-institutions"
      aria-labelledby="educational-institutions-heading"
      className="py-16 sm:py-20 md:py-24 bg-[#FDFBF7] border-b border-[#E7E0D5] relative overflow-hidden"
    >
      {/* Subtle Architectural Background Rule Grid */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-0 opacity-[0.35] bg-[radial-gradient(#C4924A_0.6px,transparent_0.6px)] [background-size:28px_28px]"
      />

      <Container size="default" className="relative z-10 space-y-6 sm:space-y-8 max-w-[1520px]">
        {/* =====================================================================
            ROOT NODE: ARCHITECTURAL CHARCOAL INSTITUTIONAL MONOLITH
            ===================================================================== */}
        <Reveal direction="up">
          <div className="flex flex-col items-center">
            <div className="relative w-full max-w-3xl bg-[#202020] text-[#FDFBF7] border border-[#C4924A]/45 rounded-[2px] shadow-sm px-6 py-6 sm:px-10 sm:py-8 text-center">
              {/* Subtle Inner Architectural Frame */}
              <div
                aria-hidden="true"
                className="pointer-events-none absolute inset-2 border border-[#C4924A]/20 rounded-[1px]"
              />

              <div className="relative z-10 flex flex-col items-center space-y-3">
                {/* Typographic Monogram Anchor */}
                <div className="inline-flex items-center gap-2.5">
                  <span className="h-px w-8 bg-[#C4924A]/60" aria-hidden="true" />
                  <span className="w-7 h-7 rounded-[2px] border border-[#C4924A]/70 bg-[#2A2A2A] flex items-center justify-center font-serif text-sm font-bold text-[#E5C499]">
                    {ROOT_NODE.monogram}
                  </span>
                  <span className="h-px w-8 bg-[#C4924A]/60" aria-hidden="true" />
                </div>

                <h2
                  id="educational-institutions-heading"
                  className="font-serif text-xl sm:text-2xl lg:text-[1.85rem] font-bold text-[#FDFBF7] tracking-tight leading-snug [text-wrap:balance]"
                >
                  {ROOT_NODE.title}
                </h2>

                <div className="flex items-center justify-center gap-3 pt-0.5">
                  <span className="h-px w-6 bg-[#C4924A]/50 hidden sm:block" aria-hidden="true" />
                  <p className="text-[11px] font-mono uppercase tracking-[0.18em] text-[#E5C499] font-semibold">
                    {ROOT_NODE.subtitle}
                  </p>
                  <span className="h-px w-6 bg-[#C4924A]/50 hidden sm:block" aria-hidden="true" />
                </div>
              </div>

              {/* Bottom Root Junction Marker (Desktop & Tablet) */}
              <span
                className="hidden md:block absolute -bottom-1.5 left-1/2 -translate-x-1/2 w-3 h-3 rounded-full bg-terracotta border-2 border-[#FDFBF7] z-20"
                aria-hidden="true"
              />
            </div>
          </div>
        </Reveal>

        {/* =====================================================================
            DESKTOP (xl+): CURVED SVG FAN-OUT TO 5-COL FEATURED + 7-COL SIBLINGS
            ===================================================================== */}
        <div className="hidden xl:block">
          {/* Precision Curved SVG Tree Connectors (aligned to 12-col centers: 20%, 50%, 69.5%, 89%) */}
          <Reveal direction="up" delay={0.08}>
            <div className="w-full -mt-6" aria-hidden="true">
              <svg
                viewBox="0 0 1200 84"
                fill="none"
                className="w-full h-[84px] overflow-visible"
                preserveAspectRatio="none"
              >
                {/* Central Root Stem */}
                <path d="M 600 0 L 600 26" stroke="#C4924A" strokeWidth="1.5" strokeOpacity="0.85" />
                <circle cx="600" cy="26" r="4" fill="#C4924A" />

                {/* Branch 01 (Featured Left Col Center ~ x=240) */}
                <path
                  d="M 600 26 C 600 56, 240 36, 240 84"
                  stroke="#B45309"
                  strokeWidth="1.75"
                  strokeOpacity="0.85"
                />
                <circle cx="240" cy="84" r="3.5" fill="#B45309" />

                {/* Branch 02 (Right Col Slot 1 Center ~ x=612) */}
                <path
                  d="M 600 26 C 600 54, 612 46, 612 84"
                  stroke="#C4924A"
                  strokeWidth="1.5"
                  strokeOpacity="0.75"
                />
                <circle cx="612" cy="84" r="3.5" fill="#C4924A" />

                {/* Branch 03 (Right Col Slot 2 Center ~ x=852) */}
                <path
                  d="M 600 26 C 600 56, 852 38, 852 84"
                  stroke="#C4924A"
                  strokeWidth="1.5"
                  strokeOpacity="0.75"
                />
                <circle cx="852" cy="84" r="3.5" fill="#C4924A" />

                {/* Branch 04 (Right Col Slot 3 Center ~ x=1092) */}
                <path
                  d="M 600 26 C 600 56, 1092 34, 1092 84"
                  stroke="#C4924A"
                  strokeWidth="1.5"
                  strokeOpacity="0.75"
                />
                <circle cx="1092" cy="84" r="3.5" fill="#C4924A" />
              </svg>
            </div>
          </Reveal>

          {/* 12-Column Institutional Row: Featured School (5 cols) + 3 Sibling Colleges (7 cols) */}
          <div className="grid grid-cols-12 gap-6 items-stretch">
            <div className="col-span-5">
              <Reveal direction="up" delay={0.12} className="h-full">
                <FeaturedSchoolCard idPrefix="desktop" />
              </Reveal>
            </div>

            <StaggerGroup
              className="col-span-7 grid grid-cols-3 gap-5 items-stretch"
              staggerDelay={0.07}
            >
              {SIBLING_INSTITUTIONS.map((inst) => (
                <StaggerItem key={inst.number} className="h-full">
                  <SiblingInstitutionCard institution={inst} idPrefix="desktop" />
                </StaggerItem>
              ))}
            </StaggerGroup>
          </div>
        </div>

        {/* =====================================================================
            TABLET (md to <xl): BALANCED 2x2 ARCHITECTURAL TREE
            ===================================================================== */}
        <div className="hidden md:block xl:hidden">
          {/* Central Spine + Curved Top Split to Row 1 (01 & 02) */}
          <div className="w-full -mt-6" aria-hidden="true">
            <svg
              viewBox="0 0 800 64"
              fill="none"
              className="w-full h-[64px] overflow-visible"
              preserveAspectRatio="none"
            >
              <path d="M 400 0 L 400 22" stroke="#C4924A" strokeWidth="1.5" strokeOpacity="0.85" />
              <circle cx="400" cy="22" r="3.5" fill="#C4924A" />
              <path d="M 400 22 C 400 44, 195 34, 195 64" stroke="#B45309" strokeWidth="1.6" />
              <circle cx="195" cy="64" r="3.5" fill="#B45309" />
              <path d="M 400 22 C 400 44, 605 34, 605 64" stroke="#C4924A" strokeWidth="1.5" />
              <circle cx="605" cy="64" r="3.5" fill="#C4924A" />
            </svg>
          </div>

          <div className="grid grid-cols-2 gap-6 items-stretch">
            <FeaturedSchoolCard idPrefix="tablet" />
            <SiblingInstitutionCard institution={SIBLING_INSTITUTIONS[0]} idPrefix="tablet" />
          </div>

          {/* Lower Spine Continuation to Siblings 03 & 04 */}
          <div className="w-full" aria-hidden="true">
            <svg
              viewBox="0 0 800 56"
              fill="none"
              className="w-full h-[56px] overflow-visible"
              preserveAspectRatio="none"
            >
              <path d="M 400 0 L 400 18" stroke="#C4924A" strokeWidth="1.5" strokeOpacity="0.7" />
              <circle cx="400" cy="18" r="3" fill="#C4924A" />
              <path d="M 400 18 C 400 38, 195 30, 195 56" stroke="#C4924A" strokeWidth="1.5" />
              <circle cx="195" cy="56" r="3.5" fill="#C4924A" />
              <path d="M 400 18 C 400 38, 605 30, 605 56" stroke="#C4924A" strokeWidth="1.5" />
              <circle cx="605" cy="56" r="3.5" fill="#C4924A" />
            </svg>
          </div>

          <div className="grid grid-cols-2 gap-6 items-stretch">
            <SiblingInstitutionCard institution={SIBLING_INSTITUTIONS[1]} idPrefix="tablet" />
            <SiblingInstitutionCard institution={SIBLING_INSTITUTIONS[2]} idPrefix="tablet" />
          </div>
        </div>

        {/* =====================================================================
            MOBILE (<md): INTENTIONAL EDITORIAL VERTICAL TREE
            ===================================================================== */}
        <div className="md:hidden relative pl-6">
          {/* Continuous Root Trunk from Root Node down to Branch 04 */}
          <div
            className="absolute left-2 -top-6 bottom-8 w-px bg-[#C4924A]/70"
            aria-hidden="true"
          />

          <div className="space-y-5">
            {allBranches.map((inst) => (
              <div key={inst.number} className="relative">
                {/* Horizontal T-Connector from Root Trunk to this Sibling Branch */}
                <span
                  className="absolute -left-4 top-8 w-4 h-px bg-[#C4924A]/70"
                  aria-hidden="true"
                />
                <span
                  className="absolute -left-[19px] top-8 -translate-y-1/2 w-2 h-2 rounded-full bg-terracotta border border-[#FDFBF7]"
                  aria-hidden="true"
                />

                {inst.number === "01" ? (
                  <FeaturedSchoolCard idPrefix="mobile" />
                ) : (
                  <SiblingInstitutionCard institution={inst} idPrefix="mobile" />
                )}
              </div>
            ))}
          </div>
        </div>
      </Container>
    </section>
  );
}
