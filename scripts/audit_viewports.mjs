import { chromium } from "playwright";

const VIEWPORTS = [1920, 1440, 1366, 1024, 768, 430, 390, 360];

(async () => {
  const browser = await chromium.launch({
    headless: true,
    executablePath: "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe",
  });

  console.log("=== RESPONSIVE VIEWPORT HORIZONTAL OVERFLOW AUDIT ===");
  for (const w of VIEWPORTS) {
    const context = await browser.newContext({ viewport: { width: w, height: 900 } });
    const page = await context.newPage();
    await page.goto("https://mect.org.in/", { waitUntil: "domcontentloaded", timeout: 30000 });
    await page.waitForTimeout(1000);

    const overflowInfo = await page.evaluate(() => {
      const doc = document.documentElement;
      return {
        scrollWidth: doc.scrollWidth,
        clientWidth: window.innerWidth,
        overflow: doc.scrollWidth > window.innerWidth,
        diff: doc.scrollWidth - window.innerWidth
      };
    });

    console.log(`Viewport ${w}px -> scrollWidth: ${overflowInfo.scrollWidth}px, innerWidth: ${overflowInfo.clientWidth}px | Overflow: ${overflowInfo.overflow ? `FAIL (+${overflowInfo.diff}px)` : "PASS (0px)"}`);
    await context.close();
  }

  await browser.close();
})();
