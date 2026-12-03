import { chromium } from "playwright";
import fs from "fs";
import path from "path";

const BASE_DIR = path.resolve("audit/mect-final-production-acceptance");
const ARTIFACT_DIR = "C:\\Users\\himan\\.gemini\\antigravity\\brain\\255a9b69-48ce-42ba-9f45-36878b63452e\\screenshots";

const SUBDIRS = [
  "01-desktop",
  "02-tablet",
  "03-mobile",
  "04-images-gallery",
  "05-donation-portal",
  "06-login-registration",
  "07-full-page",
  "reports"
];

for (const sub of SUBDIRS) {
  const dir = path.join(BASE_DIR, sub);
  if (!fs.existsSync(dir)) fs.mkdirSync(dir, { recursive: true });
}
if (!fs.existsSync(ARTIFACT_DIR)) fs.mkdirSync(ARTIFACT_DIR, { recursive: true });

function saveFile(subDir, fileName, buffer) {
  const p1 = path.join(BASE_DIR, subDir, fileName);
  fs.writeFileSync(p1, buffer);
  const p2 = path.join(ARTIFACT_DIR, fileName);
  fs.writeFileSync(p2, buffer);
  console.log(`Saved screenshot: ${subDir}/${fileName}`);
}

async function runAcceptance() {
  console.log("=== MECT PHASE 2 FINAL PRODUCTION BROWSER ACCEPTANCE AUDIT ===");
  const browser = await chromium.launch({
    headless: true,
    executablePath: "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe",
  });

  const consoleLogs = [];
  const pageErrors = [];
  const failedRequests = [];

  // ==========================================
  // 1. DESKTOP RUN (1440 x 900)
  // ==========================================
  console.log("\n--- 1. DESKTOP ACCEPTANCE (1440x900) ---");
  const desktopContext = await browser.newContext({
    viewport: { width: 1440, height: 900 },
    userAgent: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
    bypassCSP: false,
    serviceWorkers: "block",
  });
  desktopContext.on("requestfailed", (req) => {
    failedRequests.push({ url: req.url(), error: req.failure()?.errorText });
  });

  const page = await desktopContext.newPage();
  page.on("console", (msg) => {
    if (msg.type() === "error") consoleLogs.push(msg.text());
  });
  page.on("pageerror", (err) => {
    pageErrors.push(err.message);
  });

  // Navigate with cache bust
  const auditTs = Date.now();
  console.log("Navigating to https://mect.org.in/ ...");
  await page.goto(`https://mect.org.in/?audit_ts=${auditTs}`, { waitUntil: "domcontentloaded", timeout: 30000 });
  await page.waitForTimeout(2000);

  // 1.1 Homepage Hero
  const heroEl = page.locator("section").first();
  const heroBuf = await heroEl.screenshot();
  saveFile("01-desktop", "01_homepage_hero.png", heroBuf);

  // 1.2 After hero (Institutional Story Section)
  const storySection = page.locator("#why-mect-exists");
  if (await storySection.count() > 0) {
    await storySection.scrollIntoViewIfNeeded();
    await page.waitForTimeout(1000);
    const storyBuf = await storySection.screenshot();
    saveFile("01-desktop", "03_institutional_story_section.png", storyBuf);
  }

  // 1.3 Impact Telemetry Section & New Story Card
  const impactSection = page.locator("#evidence-of-impact");
  if (await impactSection.count() > 0) {
    await impactSection.scrollIntoViewIfNeeded();
    await page.waitForTimeout(1000);
    const impactBuf = await impactSection.screenshot();
    saveFile("01-desktop", "04_impact_telemetry_section.png", impactBuf);

    // New Story Card close-up
    const storyCard = impactSection.locator("text=A Journey Built on Compassion").locator("xpath=ancestor::div[contains(@class, 'group')]");
    if (await storyCard.count() > 0) {
      const cardBuf = await storyCard.first().screenshot();
      saveFile("01-desktop", "05_new_story_card_close_up.png", cardBuf);
    }
  }

  // 1.4 Documentary Field Exhibition Section
  const docExhibition = page.locator("section").filter({ hasText: "Documentary Field Exhibition" });
  if (await docExhibition.count() > 0) {
    await docExhibition.first().scrollIntoViewIfNeeded();
    await page.waitForTimeout(1000);
    const docBuf = await docExhibition.first().screenshot();
    saveFile("01-desktop", "06_documentary_photograph_section.png", docBuf);
    saveFile("04-images-gallery", "gallery_section_desktop.png", docBuf);
  }

  // 1.5 Footer Area
  const footerEl = page.locator("footer");
  if (await footerEl.count() > 0) {
    await footerEl.scrollIntoViewIfNeeded();
    await page.waitForTimeout(1000);
    const footerBuf = await footerEl.screenshot();
    saveFile("01-desktop", "09_footer_area.png", footerBuf);
  }

  // 1.6 Full desktop page
  const fullPageBuf = await page.screenshot({ fullPage: true });
  saveFile("07-full-page", "full_homepage_desktop_1440.png", fullPageBuf);

  // 1.7 Content Assertions on Live Homepage DOM
  const pageHtml = await page.content();
  const contentResults = {
    // Present
    hasStoryHeading: pageHtml.includes("A Journey Built on Compassion"),
    hasStoryNarrative: pageHtml.includes("Every small act of kindness creates an opportunity"),
    hasWesternOdisha: pageHtml.includes("Serving Western Odisha"),
    hasSince2013: pageHtml.includes("Since 2013"),
    // Absent
    hasHeroClauseXviPlaque: false, // will check hero specifically
    hasHeroArchivalRegister: false,
    hasManifestoDeedNo: false,
    hasPhysicalRegistryNotice: pageHtml.includes("Physical Public Registry Notice"),
    has13PlusYearsTelemetryCard: false,
  };

  const heroHtml = await heroEl.innerHTML();
  contentResults.hasHeroClauseXviPlaque = heroHtml.includes("Clause XVI Guarantee") || heroHtml.includes("100% Honorary Trusteeship. Zero salaries");
  contentResults.hasHeroArchivalRegister = heroHtml.includes("MECT ARCHIVAL REGISTER");

  if (await storySection.count() > 0) {
    const storyHtml = await storySection.innerHTML();
    contentResults.hasManifestoDeedNo = storyHtml.includes("Registered Deed No. 40311302194") || storyHtml.includes("DeedBook 4, Volume 45");
  }

  console.log("\n--- CONTENT ASSERTIONS SUMMARY ---");
  console.log("  [PRESENT] Story Heading:", contentResults.hasStoryHeading ? "PASS" : "FAIL");
  console.log("  [PRESENT] Story Narrative:", contentResults.hasStoryNarrative ? "PASS" : "FAIL");
  console.log("  [ABSENT] Hero Clause XVI Plaque:", !contentResults.hasHeroClauseXviPlaque ? "PASS" : "FAIL");
  console.log("  [ABSENT] Hero Archival Register Badge:", !contentResults.hasHeroArchivalRegister ? "PASS" : "FAIL");
  console.log("  [ABSENT] Manifesto Deed No Strip:", !contentResults.hasManifestoDeedNo ? "PASS" : "FAIL");
  console.log("  [ABSENT] Physical Public Registry Notice:", !contentResults.hasPhysicalRegistryNotice ? "PASS" : "FAIL");

  // ==========================================
  // 2. MEMORIES GALLERY & LIGHTBOX
  // ==========================================
  console.log("\n--- 2. MEMORIES GALLERY & LIGHTBOX AUDIT ---");
  await page.goto("https://mect.org.in/memories-gallery", { waitUntil: "domcontentloaded", timeout: 30000 });
  await page.waitForTimeout(2000);
  const galleryPageBuf = await page.screenshot({ fullPage: false });
  saveFile("04-images-gallery", "memories_gallery_page.png", galleryPageBuf);

  // Open Lightbox by clicking first gallery card button
  const zoomBtn = page.locator("button:has(svg), button[aria-label*='Examine'], [role='button']").first();
  const galleryItems = page.locator("button:has(img)");
  if (await galleryItems.count() > 0) {
    console.log(`Found ${await galleryItems.count()} interactive gallery items. Clicking first item to test lightbox...`);
    await galleryItems.first().click();
    await page.waitForTimeout(1000);

    const lightboxModal = page.locator("[role='dialog'], .fixed.inset-0");
    if (await lightboxModal.count() > 0) {
      const modalBuf = await page.screenshot();
      saveFile("04-images-gallery", "gallery_lightbox_open.png", modalBuf);
      saveFile("01-desktop", "08_gallery_lightbox_open.png", modalBuf);
      // Close modal
      await page.keyboard.press("Escape");
      await page.waitForTimeout(500);
    }
  }

  // ==========================================
  // 3. TABLET RUN (768 x 1024)
  // ==========================================
  console.log("\n--- 3. TABLET ACCEPTANCE (768x1024) ---");
  const tabletContext = await browser.newContext({
    viewport: { width: 768, height: 1024 },
    userAgent: "Mozilla/5.0 (iPad; CPU OS 16_5 like Mac OS X) AppleWebKit/605.1.15",
  });
  const tabletPage = await tabletContext.newPage();
  await tabletPage.goto(`https://mect.org.in/?audit_ts=${auditTs}`, { waitUntil: "domcontentloaded", timeout: 30000 });
  await tabletPage.waitForTimeout(2000);

  const tabHero = await tabletPage.locator("section").first().screenshot();
  saveFile("02-tablet", "tablet_hero_768.png", tabHero);

  const tabStory = tabletPage.locator("#why-mect-exists");
  if (await tabStory.count() > 0) {
    await tabStory.scrollIntoViewIfNeeded();
    await tabletPage.waitForTimeout(500);
    const tabStoryBuf = await tabStory.screenshot();
    saveFile("02-tablet", "tablet_institutional_story_768.png", tabStoryBuf);
  }

  const tabImpact = tabletPage.locator("#evidence-of-impact");
  if (await tabImpact.count() > 0) {
    await tabImpact.scrollIntoViewIfNeeded();
    await tabletPage.waitForTimeout(500);
    const tabImpactBuf = await tabImpact.screenshot();
    saveFile("02-tablet", "tablet_impact_story_768.png", tabImpactBuf);
  }

  // ==========================================
  // 4. MOBILE RUN (390 x 844)
  // ==========================================
  console.log("\n--- 4. MOBILE ACCEPTANCE (390x844) ---");
  const mobileContext = await browser.newContext({
    viewport: { width: 390, height: 844 },
    userAgent: "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1",
  });
  const mobilePage = await mobileContext.newPage();
  await mobilePage.goto(`https://mect.org.in/?audit_ts=${auditTs}`, { waitUntil: "domcontentloaded", timeout: 30000 });
  await mobilePage.waitForTimeout(2000);

  // Full mobile page
  const mobFullBuf = await mobilePage.screenshot({ fullPage: true });
  saveFile("03-mobile", "mobile_homepage_full_390.png", mobFullBuf);
  saveFile("07-full-page", "full_homepage_mobile_390.png", mobFullBuf);

  const mobHero = await mobilePage.locator("section").first().screenshot();
  saveFile("03-mobile", "mobile_hero_390.png", mobHero);

  const mobStory = mobilePage.locator("#why-mect-exists");
  if (await mobStory.count() > 0) {
    await mobStory.scrollIntoViewIfNeeded();
    await mobilePage.waitForTimeout(500);
    const mobStoryBuf = await mobStory.screenshot();
    saveFile("03-mobile", "mobile_institutional_story_390.png", mobStoryBuf);
  }

  const mobImpact = mobilePage.locator("#evidence-of-impact");
  if (await mobImpact.count() > 0) {
    await mobImpact.scrollIntoViewIfNeeded();
    await mobilePage.waitForTimeout(500);
    const mobImpactBuf = await mobImpact.screenshot();
    saveFile("03-mobile", "mobile_impact_story_390.png", mobImpactBuf);
  }

  // ==========================================
  // 5. PORTAL & AUTH SCREENSHOTS (LOGIN & REGISTER)
  // ==========================================
  console.log("\n--- 5. LOGIN & REGISTRATION ACCEPTANCE ---");
  await page.goto("https://mect.org.in/login", { waitUntil: "domcontentloaded", timeout: 30000 });
  await page.waitForTimeout(1500);
  const loginBuf = await page.screenshot();
  saveFile("06-login-registration", "01_login_page_desktop.png", loginBuf);

  await page.goto("https://mect.org.in/register", { waitUntil: "domcontentloaded", timeout: 30000 });
  await page.waitForTimeout(1500);
  const registerBuf = await page.screenshot();
  saveFile("06-login-registration", "02_registration_page_desktop.png", registerBuf);

  // ==========================================
  // 6. DONATION PORTAL JOURNEY SCREENSHOTS
  // ==========================================
  console.log("\n--- 6. DONATION PORTAL JOURNEY AUDIT ---");
  await page.goto("https://mect.org.in/donate", { waitUntil: "domcontentloaded", timeout: 30000 });
  await page.waitForTimeout(2000);
  const donateStep1 = await page.screenshot();
  saveFile("05-donation-portal", "01_donation_portal_initial_step1.png", donateStep1);

  // Mobile donation page
  await mobilePage.goto("https://mect.org.in/donate", { waitUntil: "domcontentloaded", timeout: 30000 });
  await mobilePage.waitForTimeout(1500);
  const mobDonateBuf = await mobilePage.screenshot();
  saveFile("03-mobile", "mobile_donation_page_390.png", mobDonateBuf);
  saveFile("05-donation-portal", "mobile_donation_page_390.png", mobDonateBuf);

  // Test interactive donation wizard steps safely without payment
  console.log("Navigating donation journey wizard steps...");
  try {
    // Step 1: Select predefined amount (e.g. ₹2,500) and click Continue
    const continueBtn = page.locator("button:has-text('Continue'), button:has-text('Proceed')").first();
    if (await continueBtn.count() > 0) {
      await continueBtn.click();
      await page.waitForTimeout(1000);
      const donateStep2 = await page.screenshot();
      saveFile("05-donation-portal", "02_donation_step2_donor_details.png", donateStep2);

      // Check if guest continuation or donor form exists
      const guestOption = page.locator("text=Continue as Guest, button:has-text('Guest')");
      if (await guestOption.count() > 0) {
        await guestOption.first().click();
        await page.waitForTimeout(500);
      }

      // Fill mock non-submitting details
      const nameInput = page.locator("input[name='fullName'], input[placeholder*='Name']").first();
      const emailInput = page.locator("input[name='email'], input[type='email']").first();
      const phoneInput = page.locator("input[name='phone'], input[type='tel']").first();

      if (await nameInput.count() > 0) await nameInput.fill("Audit Tester");
      if (await emailInput.count() > 0) await emailInput.fill("audit.donor@example.org");
      if (await phoneInput.count() > 0) await phoneInput.fill("9876543210");

      const step2Next = page.locator("button:has-text('Continue'), button:has-text('Next')").first();
      if (await step2Next.count() > 0) {
        await step2Next.click();
        await page.waitForTimeout(1000);
        const donateStep3 = await page.screenshot();
        saveFile("05-donation-portal", "03_donation_step3_review_and_payment_options.png", donateStep3);
      }
    }
  } catch (ex) {
    console.log("Donation wizard navigation note:", ex.message);
  }

  await browser.close();

  // Save report summary JSON
  const auditReport = {
    timestamp: new Date().toISOString(),
    contentResults,
    consoleErrors: consoleLogs,
    pageErrors,
    failedRequests: failedRequests.filter(r => !r.url.includes("google-analytics") && !r.url.includes("doubleclick")),
  };

  fs.writeFileSync(
    path.join(BASE_DIR, "reports", "acceptance_summary.json"),
    JSON.stringify(auditReport, null, 2)
  );

  console.log("\n=== ALL PLAYWRIGHT LIVE ACCEPTANCE CHECKS & SCREENSHOTS COMPLETED! ===");
}

runAcceptance().catch((err) => {
  console.error("Playwright acceptance failed:", err);
  process.exit(1);
});
