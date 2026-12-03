# Phase 1 — Complete Forensic Discovery Report

**Project:** Mahaveer Educational & Charitable Trust (MECT)  
**Branch:** `feat/complete-website-redefinition-and-deduplication` (`7a9c2f2`)  

---

## Forensic Audit Table

| Area | Findings | Priority |
|---|---|---|
| **Header** | `StatutoryTicker` is stacked above `<nav>` inside `<header>`, creating a 2-tier sticky header on mobile (~96px+ tall). On mobile (`<xl`), `<LanguageToggle />`, `Donate`, and `Menu` are crowded together and the brand title wraps across 2 lines beside the 40×40 logo. | **P1** |
| **Navigation** | Desktop nav uses `TRUST_CONFIG.navigation` with hover flyouts + `Menu` button opening the same links in a fullscreen overlay (redundant navigation entry points). Mobile labels differ from the 7 streamlined categories (`ABOUT US`, `OUR WORK`, `CAMPAIGNS`, `GET INVOLVED`, `IMPACT & TRANSPARENCY`, `MEDIA & RESOURCES`, `CONTACT US`). | **P1** |
| **Mobile Menu** | Fullscreen overlay (`bg-forest-deep text-cream`) is heavy dark forest with 2-column charter/transparency boxes, helpline card, and verbose descriptions under every sub-link. Default expanded `About` and `Our Work` groups cause excessive vertical scrolling. | **P1** |
| **Floating Elements** | On mobile (`<xl`), TWO separate circular floating buttons (`QuickActionDock` `Layers` button at `right-[62px]` and `HImChatbot` robot button at `right-3`) sit side-by-side at the bottom-right, overlapping card content (visible in Phase 8/10 mobile screenshots) instead of a clean single contact shortcut system (WhatsApp, Call, Email). | **P1** |
| **Homepage** | Renders 10 sequential sections (`CinematicHero`, `InstitutionalStory`, `EducationalInstitutions`, `InterconnectedSafetyNet`, `AuditedImpactTelemetry`, `DocumentaryFieldExhibition`, `DifferentiatedCampaigns`, `TailoredParticipationPathways`, `ClosingTrustPledge`, `StatutoryStrip`), making mobile scroll excessively long. | **P2** |
| **Cards & Visual Density** | Multiple nested borders, uppercase monospace kickers, badges, and long descriptions inside mobile cards increase visual clutter. | **P2** |
| **Typography** | Excessive micro-uppercase `text-[10px]` / `text-[11px]` `font-mono` tracking-widest labels on mobile; inconsistent hierarchy between editorial serif and dense mono kickers. | **P2** |
| **Footer** | 5-column grid + large statutory notice box + `StatutoryStrip` creates a very tall mobile footer with repeated links. | **P2** |
| **Responsive Design** | Zero horizontal overflow (`360px–1920px`), but mobile header crowding at `320px–390px` and floating button overlap at bottom-right hurt mobile usability. | **P1** |
| **Performance & 3D** | `HanumanMurti3DExperience` initializes a continuous `requestAnimationFrame` canvas loop (`isRotating=true` by default) immediately on mount; deferring behind a static preview + explicit interactive load button improves mobile rendering performance. | **P2** |
