import fs from 'fs';
import path from 'path';
import { spawn } from 'child_process';
import http from 'http';
import { chromium } from 'playwright';

const PORT = 3005;
const BASE_URL = process.env.BASE_URL || `http://127.0.0.1:${PORT}`;
const AUDIT_BASE = path.resolve('audit/mect-phase-3-7-corrective');
const ARTIFACT_DIR = path.resolve('C:/Users/himan/.gemini/antigravity/brain/255a9b69-48ce-42ba-9f45-36878b63452e/screenshots');

const DIRS = [
  '01-desktop',
  '02-tablet',
  '03-mobile',
  '04-content-corrections',
  '05-image-contact-sheets',
  '06-gallery',
  '07-donation-portal',
  '08-reports'
];

DIRS.forEach(d => {
  fs.mkdirSync(path.join(AUDIT_BASE, d), { recursive: true });
});

function copyToArtifact(srcPath, filename) {
  if (fs.existsSync(ARTIFACT_DIR)) {
    fs.copyFileSync(srcPath, path.join(ARTIFACT_DIR, filename));
  }
}

function waitForServer(url, timeoutMs = 30000) {
  return new Promise((resolve, reject) => {
    const startTime = Date.now();
    const interval = setInterval(() => {
      http.get(url, (res) => {
        if (res.statusCode && res.statusCode < 500) {
          clearInterval(interval);
          resolve(true);
        }
      }).on('error', () => {
        if (Date.now() - startTime > timeoutMs) {
          clearInterval(interval);
          reject(new Error(`Server at ${url} did not become ready within ${timeoutMs}ms`));
        }
      });
    }, 500);
  });
}

async function runAcceptance() {
  let serverProcess = null;

  // Check if server is already running, if not start Next.js production server
  const isUp = await new Promise((resolve) => {
    http.get(BASE_URL, (res) => resolve(res.statusCode < 500)).on('error', () => resolve(false));
  });

  if (!isUp) {
    console.log(`Starting Next.js standalone server on port ${PORT}...`);
    const serverScript = path.resolve('.next/standalone/server.js');
    serverProcess = spawn(process.execPath, [serverScript], {
      cwd: path.resolve('.next/standalone'),
      env: { ...process.env, PORT: String(PORT), HOSTNAME: '127.0.0.1', NODE_ENV: 'production' },
      stdio: ['ignore', 'inherit', 'inherit'],
      detached: false
    });

    await waitForServer(BASE_URL, 45000);
    console.log(`Next.js server is ready at ${BASE_URL}`);
  } else {
    console.log(`Using existing server at ${BASE_URL}`);
  }

  try {
    console.log(`Starting Phase 3.7 Acceptance Audit against ${BASE_URL}...`);
    const browser = await chromium.launch({
      executablePath: 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',
      headless: true
    });

  const testResults = {
    checks: [],
    overflows: [],
    screenshots: []
  };

  const context = await browser.newContext();
  const page = await context.newPage();

  // 1. Homepage Desktop Audit (1440px)
  await page.setViewportSize({ width: 1440, height: 900 });
  await page.goto(`${BASE_URL}/`, { waitUntil: 'networkidle' });

  // A. Check Absences
  const bodyText = await page.innerText('body');
  
  const check1 = !bodyText.includes('13+ Years of Continuous Grassroots Tenure');
  testResults.checks.push({
    name: 'Absence of duplicate card "13+ Years of Continuous Grassroots Tenure"',
    pass: check1
  });

  const check2 = !bodyText.includes('Since 2013');
  testResults.checks.push({
    name: 'Absence of "Since 2013" in short story card footer',
    pass: check2
  });

  const check3 = !bodyText.includes('Clause XVI Floating') && 
                 !bodyText.includes('Clause XVI Permanent Honorary Plaque') && 
                 (await page.locator('.floating-plaque, [data-plaque]').count()) === 0;
  testResults.checks.push({
    name: 'Absence of Clause XVI floating plaque on homepage',
    pass: check3
  });

  const check4 = !bodyText.includes('Archival Register: MECT-TR-2013-001');
  testResults.checks.push({
    name: 'Absence of Archival Register badge on homepage',
    pass: check4
  });

  // B. Check Presences
  const check5 = bodyText.includes('A Journey Built on Compassion');
  testResults.checks.push({
    name: 'Presence of single short story card "A Journey Built on Compassion"',
    pass: check5
  });

  // Capture Desktop Homepage
  const hpDesktop = path.join(AUDIT_BASE, '01-desktop/01_homepage_full_desktop_1440.png');
  await page.screenshot({ path: hpDesktop, fullPage: true });
  copyToArtifact(hpDesktop, 'phase37_01_homepage_full_desktop_1440.png');

  // Capture Content Corrections Focus Areas
  const institutionalSec = page.locator('section').filter({ hasText: 'Foundational Covenants' }).first();
  if (await institutionalSec.count() > 0) {
    const secShot = path.join(AUDIT_BASE, '04-content-corrections/01_institutional_story_covenants_desktop.png');
    await institutionalSec.screenshot({ path: secShot });
    copyToArtifact(secShot, 'phase37_04_institutional_story_covenants_desktop.png');
  }

  const telemetrySec = page.locator('section').filter({ hasText: 'A Journey Built on Compassion' }).first();
  if (await telemetrySec.count() > 0) {
    const secShot = path.join(AUDIT_BASE, '04-content-corrections/02_impact_telemetry_short_story_desktop.png');
    await telemetrySec.screenshot({ path: secShot });
    copyToArtifact(secShot, 'phase37_04_impact_telemetry_short_story_desktop.png');
  }

  // 2. Multi-viewport overflow checks
  const viewports = [
    { name: 'desktop_wide_1920', width: 1920, height: 1080, dir: '01-desktop' },
    { name: 'desktop_std_1440', width: 1440, height: 900, dir: '01-desktop' },
    { name: 'laptop_1366', width: 1366, height: 768, dir: '01-desktop' },
    { name: 'tablet_landscape_1024', width: 1024, height: 768, dir: '02-tablet' },
    { name: 'tablet_portrait_768', width: 768, height: 1024, dir: '02-tablet' },
    { name: 'mobile_iphone_max_430', width: 430, height: 932, dir: '03-mobile' },
    { name: 'mobile_iphone_390', width: 390, height: 844, dir: '03-mobile' },
    { name: 'mobile_android_360', width: 360, height: 800, dir: '03-mobile' },
  ];

  for (const vp of viewports) {
    await page.setViewportSize({ width: vp.width, height: vp.height });
    await page.goto(`${BASE_URL}/`, { waitUntil: 'networkidle' });

    const scrollWidth = await page.evaluate(() => document.documentElement.scrollWidth);
    const innerWidth = await page.evaluate(() => window.innerWidth);
    const overflowPx = Math.max(0, scrollWidth - innerWidth);

    testResults.overflows.push({
      viewport: vp.name,
      width: vp.width,
      scrollWidth,
      overflowPx,
      pass: overflowPx === 0
    });

    if (['tablet_portrait_768', 'mobile_iphone_390'].includes(vp.name)) {
      const shot = path.join(AUDIT_BASE, `${vp.dir}/homepage_${vp.name}.png`);
      await page.screenshot({ path: shot, fullPage: true });
      copyToArtifact(shot, `phase37_homepage_${vp.name}.png`);
    }
  }

  // 3. Programmes Page Audit
  await page.setViewportSize({ width: 1440, height: 900 });
  await page.goto(`${BASE_URL}/programmes`, { waitUntil: 'networkidle' });
  // Scroll through page to trigger lazy loaded images
  await page.evaluate(async () => {
    for (let i = 0; i < document.body.scrollHeight; i += 500) {
      window.scrollTo(0, i);
      await new Promise(r => setTimeout(r, 100));
    }
    window.scrollTo(0, 0);
  });
  await page.waitForTimeout(1000);

  // Check all images in programmes
  const progImages = await page.evaluate(() => {
    return Array.from(document.querySelectorAll('main img')).map(img => ({
      src: img.currentSrc || img.src,
      alt: img.alt,
      naturalWidth: img.naturalWidth,
      naturalHeight: img.naturalHeight,
      complete: img.complete
    }));
  });

  const brokenProgImages = progImages.filter(img => !img.complete || img.naturalWidth === 0);
  testResults.checks.push({
    name: 'All images on /programmes loaded without broken links',
    pass: brokenProgImages.length === 0,
    details: `Total images: ${progImages.length}, Broken: ${brokenProgImages.length}`
  });

  const progShot = path.join(AUDIT_BASE, '01-desktop/02_programmes_page_desktop.png');
  await page.screenshot({ path: progShot, fullPage: true });
  copyToArtifact(progShot, 'phase37_02_programmes_page_desktop.png');

  // 4. Gallery Audit (/memories-gallery)
  await page.goto(`${BASE_URL}/memories-gallery`, { waitUntil: 'networkidle' });
  const galleryShot = path.join(AUDIT_BASE, '06-gallery/01_memories_gallery_full.png');
  await page.screenshot({ path: galleryShot, fullPage: true });
  copyToArtifact(galleryShot, 'phase37_01_memories_gallery_full.png');

  // Test Food & Nutrition tab
  const foodTab = page.locator('button').filter({ hasText: 'Food & Nutrition' }).first();
  if (await foodTab.count() > 0) {
    await foodTab.click();
    await page.waitForTimeout(500);
    const foodItems = await page.locator('article, .group').count();
    testResults.checks.push({
      name: 'Food & Nutrition category contains active photo items (no longer empty)',
      pass: foodItems > 0,
      details: `Count: ${foodItems}`
    });
    const foodShot = path.join(AUDIT_BASE, '06-gallery/02_gallery_food_nutrition_category.png');
    await page.screenshot({ path: foodShot });
    copyToArtifact(foodShot, 'phase37_02_gallery_food_nutrition_category.png');
  }

  // Test Lightbox
  const firstPhoto = page.locator('button[aria-label*="View"]').first();
  if (await firstPhoto.count() > 0) {
    await firstPhoto.click();
    await page.waitForTimeout(500);
    const lightboxModal = page.locator('[role="dialog"], [aria-label*="modal"], .fixed.inset-0').first();
    const isModalVisible = await lightboxModal.isVisible();
    testResults.checks.push({
      name: 'Gallery lightbox modal opens and renders cleanly',
      pass: isModalVisible
    });
    const modalShot = path.join(AUDIT_BASE, '06-gallery/03_gallery_lightbox_open.png');
    await page.screenshot({ path: modalShot });
    copyToArtifact(modalShot, 'phase37_03_gallery_lightbox_open.png');
  }

  // 5. Donation Portal Check (/donate)
  await page.goto(`${BASE_URL}/donate`, { waitUntil: 'networkidle' });
  const step1Title = page.locator('text=Select Charitable Programme');
  await step1Title.waitFor({ timeout: 15000 });

  const donateShot1 = path.join(AUDIT_BASE, '07-donation-portal/01_donate_page_step1_programme.png');
  await page.screenshot({ path: donateShot1 });
  copyToArtifact(donateShot1, 'phase37_01_donate_page_step1_programme.png');

  testResults.checks.push({
    name: 'Donation portal renders Step 1 (Select Charitable Programme)',
    pass: (await step1Title.count()) > 0
  });

  // Advance to Step 2 (Amount Selection)
  const continueBtn = page.locator('button').filter({ hasText: 'Continue to Amount' }).first();
  await continueBtn.click();
  await page.waitForTimeout(600);

  const presetButtons = page.locator('button').filter({ hasText: '₹' });
  const presetCount = await presetButtons.count();

  const donateShot2 = path.join(AUDIT_BASE, '07-donation-portal/02_donate_page_step2_amount.png');
  await page.screenshot({ path: donateShot2 });
  copyToArtifact(donateShot2, 'phase37_02_donate_page_step2_amount.png');

  testResults.checks.push({
    name: 'Donation portal advances to Step 2 with active ₹ preset controls',
    pass: presetCount >= 4,
    details: `Found ${presetCount} preset buttons`
  });

  console.log('\n--- ACCEPTANCE RESULTS SUMMARY ---');
  console.log(JSON.stringify(testResults, null, 2));

  // Write results JSON
  fs.writeFileSync(
    path.join(AUDIT_BASE, '08-reports/acceptance_results.json'),
    JSON.stringify(testResults, null, 2),
    'utf8'
  );

  await browser.close();
  return testResults;
  } finally {
    if (serverProcess) {
      console.log('Shutting down local Next.js server...');
      serverProcess.kill('SIGTERM');
    }
  }
}

runAcceptance().catch(err => {
  console.error(err);
  process.exit(1);
});
