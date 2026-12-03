import fs from 'fs';
import path from 'path';
import { spawn } from 'child_process';
import http from 'http';
import { chromium } from 'playwright';

const PORT = 3009;
const BASE_URL = `http://127.0.0.1:${PORT}`;
const AUDIT_DIR = path.resolve('audit/mect-header-mobile-fix');
const ARTIFACT_DIR = path.resolve('C:/Users/himan/.gemini/antigravity/brain/255a9b69-48ce-42ba-9f45-36878b63452e/screenshots');

fs.mkdirSync(AUDIT_DIR, { recursive: true });
fs.mkdirSync(ARTIFACT_DIR, { recursive: true });

function saveShot(fileName, targetPage) {
  const dest = path.join(AUDIT_DIR, fileName);
  return targetPage.screenshot({ path: dest }).then(() => {
    fs.copyFileSync(dest, path.join(ARTIFACT_DIR, fileName));
    console.log(`Saved screenshot: ${fileName}`);
  });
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
          reject(new Error(`Server at ${url} did not become ready`));
        }
      });
    }, 500);
  });
}

async function verify() {
  const serverScript = path.resolve('.next/standalone/server.js');
  const serverProcess = spawn(process.execPath, [serverScript], {
    cwd: path.resolve('.next/standalone'),
    env: { ...process.env, PORT: String(PORT), HOSTNAME: '127.0.0.1', NODE_ENV: 'production' },
    stdio: 'ignore',
    detached: false
  });

  const results = { checks: [], viewports: [] };

  try {
    await waitForServer(BASE_URL);
    const browser = await chromium.launch({
      executablePath: 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',
      headless: true
    });

    // 1. Mobile Viewports (390px and 360px)
    for (const vp of [
      { name: 'mobile_390', width: 390, height: 844 },
      { name: 'mobile_360', width: 360, height: 800 },
      { name: 'desktop_1440', width: 1440, height: 900 },
      { name: 'desktop_1366', width: 1366, height: 768 },
    ]) {
      const page = await browser.newPage({ viewport: { width: vp.width, height: vp.height } });
      await page.goto(`${BASE_URL}/`, { waitUntil: 'networkidle' });

      // Initial overflow check
      const overflowPx = await page.evaluate(() => Math.max(0, document.documentElement.scrollWidth - window.innerWidth));

      // Capture top initial screenshot for 390 and 1440
      if (vp.name === 'mobile_390') {
        await saveShot('header_fix_01_mobile_top_390.png', page);
      } else if (vp.name === 'desktop_1440') {
        await saveShot('header_fix_04_desktop_top_1440.png', page);
      }

      // Scroll down 1200px and verify sticky header stays pinned at top = 0
      await page.evaluate(() => window.scrollTo(0, 1200));
      await page.waitForTimeout(450);

      const stickyCheck = await page.evaluate(() => {
        const h = document.querySelector('header');
        const rect = h?.getBoundingClientRect();
        const cs = h ? getComputedStyle(h) : null;
        return {
          scrollY: window.scrollY,
          position: cs?.position,
          top: rect?.top,
          height: rect?.height,
          visible: rect ? rect.top === 0 && rect.height > 60 : false,
        };
      });

      results.viewports.push({
        viewport: vp.name,
        overflowPx,
        stickyTop: stickyCheck.top,
        stickyVisible: stickyCheck.visible,
        scrollY: stickyCheck.scrollY,
      });

      results.checks.push({
        name: `[${vp.name}] Sticky header pinned at top=0 after 1200px scroll`,
        pass: stickyCheck.visible && stickyCheck.top === 0 && overflowPx === 0,
        details: `top=${stickyCheck.top}, height=${stickyCheck.height}, overflow=${overflowPx}px`,
      });

      if (vp.name === 'mobile_390') {
        await saveShot('header_fix_02_mobile_scrolled_sticky_390.png', page);

        // Click mobile hamburger button while scrolled!
        const btn = page.locator('button[aria-label="Open navigation menu"]');
        const btnVisible = await btn.isVisible();
        await btn.click();
        await page.waitForTimeout(450);

        const overlayCheck = await page.evaluate(() => {
          const el = document.getElementById('fullscreen-editorial-overlay');
          const rect = el?.getBoundingClientRect();
          const links = el ? el.querySelectorAll('a').length : 0;
          return {
            exists: !!el,
            width: rect?.width || 0,
            height: rect?.height || 0,
            top: rect?.top ?? -1,
            links,
          };
        });

        results.checks.push({
          name: '[mobile_390] Hamburger button visible while scrolled & opens full-viewport menu overlay',
          pass: btnVisible && overlayCheck.exists && overlayCheck.height >= 800 && overlayCheck.links > 15,
          details: JSON.stringify(overlayCheck),
        });

        await saveShot('header_fix_03_mobile_menu_open_390.png', page);

        // Close menu
        await page.locator('button[aria-label="Close institutional menu"]').click();
        await page.waitForTimeout(300);
      } else if (vp.name === 'desktop_1440') {
        await saveShot('header_fix_05_desktop_scrolled_sticky_1440.png', page);

        // Test desktop Menu trigger while scrolled
        const menuBtn = page.locator('button[aria-label="Open comprehensive institutional menu"]');
        await menuBtn.click();
        await page.waitForTimeout(450);

        const overlayCheck = await page.evaluate(() => {
          const el = document.getElementById('fullscreen-editorial-overlay');
          const rect = el?.getBoundingClientRect();
          return {
            exists: !!el,
            width: rect?.width || 0,
            height: rect?.height || 0,
          };
        });

        results.checks.push({
          name: '[desktop_1440] Menu button opens full-viewport overlay while scrolled',
          pass: overlayCheck.exists && overlayCheck.height >= 850,
          details: JSON.stringify(overlayCheck),
        });

        await saveShot('header_fix_06_desktop_menu_open_1440.png', page);
      }

      await page.close();
    }

    fs.writeFileSync(path.join(AUDIT_DIR, 'verification_results.json'), JSON.stringify(results, null, 2), 'utf8');
    console.log('\n=== VERIFICATION RESULTS ===');
    console.log(JSON.stringify(results, null, 2));

    const allPassed = results.checks.every(c => c.pass);
    if (!allPassed) {
      process.exitCode = 1;
    }

    await browser.close();
  } finally {
    serverProcess.kill('SIGTERM');
  }
}

verify().catch(err => {
  console.error(err);
  process.exit(1);
});
