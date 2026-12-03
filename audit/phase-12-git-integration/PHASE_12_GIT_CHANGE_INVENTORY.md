# Phase 12 Git Change Inventory

**Branch:** `feat/complete-website-redefinition-and-deduplication`  
**Local HEAD:** `7a9c2f2669882d2e10150a988c54b1b63b89dfcc`  
**Remote `origin` HEAD:** `7a9c2f2669882d2e10150a988c54b1b63b89dfcc`  
**Staged Changes:** None  

---

## Modified Tracked Source Files (`4` files, `+298 / -130` lines, `git diff --check` clean)

1. **`src/components/Header.tsx`**
   - *Original:* 2-tier mobile header (`StatutoryTicker` + wrapping title) and dark fullscreen overlay hiding menu links under charter boxes.
   - *Implemented:* Single-row white mobile header (`MECT` / `Mahaveer Trust`, `Donate Now`, `44×44` hamburger); clean white mobile navigation panel with 7 uppercase accordion categories (`MOBILE_NAV_CATEGORIES`), `Escape` close + focus restoration, `LanguageToggle` & Donor Portal links in bottom utility bar; desktop (`xl+`) nav and `StatutoryTicker` preserved.
   - *Risk:* Low — desktop (`xl+`) DOM path untouched.

2. **`src/components/QuickActionDock.tsx`**
   - *Original:* Mobile `Layers` floating button opening a 5-link modal sheet at `right-[62px]` beside `HImChatbot`.
   - *Implemented:* Single compact mobile contact pill bar (`WhatsApp`, `Call`, `Email`, `44×44` touch targets) on bottom-left using `MECT_ORG.contact.whatsappHref`, `ORG.helpline.href`, and `ORG.emails.official`, auto-hiding near footer; desktop right ribbon (`xl+`) untouched.
   - *Risk:* Low — zero collision with `HImChatbot` (`right-3`).

3. **`src/components/Footer.tsx`**
   - *Original:* `pt-16 pb-12` footer padding.
   - *Implemented:* `pt-12 pb-20 sm:pt-16 sm:pb-12` so mobile floating controls never overlap footer links.
   - *Risk:* None.

4. **`src/components/campaigns/HanumanMurti3DExperience.tsx`**
   - *Original:* Continuous `requestAnimationFrame` canvas loop started immediately on mobile mount.
   - *Implemented:* `is3DActivated` state (`true` on `>=768px`, `false` on mobile `<768px`) showing static SVG preview + `"Load Interactive 3D View"` (`min-h-[44px]`) button on mobile, with clean `IntersectionObserver` & `cancelAnimationFrame` cleanup.
   - *Risk:* Low — desktop auto-initializes as before; mobile loads full 3D on tap.
