import fs from "fs";
import path from "path";
import https from "https";
import { chromium } from "playwright";

const PUBLIC_DIR = "public";

// 1. Inventory all physical files in public/
function getFiles(dir, baseDir = dir) {
  let results = [];
  const list = fs.readdirSync(dir);
  for (const file of list) {
    const fullPath = path.join(dir, file);
    const stat = fs.statSync(fullPath);
    if (stat.isDirectory()) {
      results = results.concat(getFiles(fullPath, baseDir));
    } else {
      const ext = path.extname(file).toLowerCase();
      if ([".png", ".jpg", ".jpeg", ".webp", ".avif", ".svg", ".ico"].includes(ext)) {
        const relPath = path.relative(baseDir, fullPath).replace(/\\/g, "/");
        results.push({
          filename: file,
          relPath: relPath,
          urlPath: `/${relPath}`,
          size: stat.size,
          ext: ext
        });
      }
    }
  }
  return results;
}

const allPhysicalFiles = getFiles(PUBLIC_DIR);
console.log(`Total physical image files in public/: ${allPhysicalFiles.length}`);

// 2. Scan references in src/ and content/
const pattern = /['"`](\/images\/[a-zA-Z0-9_\-\./]+?\.(?:png|jpg|jpeg|webp|avif|svg|ico))['"`]/g;
const references = new Map(); // url -> set of source files

function scanDir(dir) {
  const list = fs.readdirSync(dir);
  for (const file of list) {
    const fullPath = path.join(dir, file);
    const stat = fs.statSync(fullPath);
    if (stat.isDirectory()) {
      scanDir(fullPath);
    } else if (/\.(tsx?|jsx?|json|mjs)$/.test(file)) {
      const content = fs.readFileSync(fullPath, "utf-8");
      let match;
      while ((match = pattern.exec(content)) !== null) {
        const url = match[1];
        if (!references.has(url)) references.set(url, new Set());
        references.get(url).add(path.relative(".", fullPath).replace(/\\/g, "/"));
      }
    }
  }
}

scanDir("src");
scanDir("content");

console.log(`Total unique referenced image URLs: ${references.size}`);

// 3. Classify health of references
const healthy = [];
const broken = [];

for (const [url, srcFiles] of references.entries()) {
  const diskPath = path.join(PUBLIC_DIR, url.replace(/^\//, ""));
  if (fs.existsSync(diskPath)) {
    healthy.push({ url, srcFiles: Array.from(srcFiles) });
  } else {
    broken.push({ url, srcFiles: Array.from(srcFiles) });
  }
}

console.log(`Healthy references: ${healthy.length}`);
console.log(`Broken references: ${broken.length}`);
if (broken.length > 0) {
  console.log("BROKEN REFERENCES FOUND:");
  broken.forEach(b => console.log(`  ${b.url} in ${b.srcFiles.join(", ")}`));
} else {
  console.log("✅ Zero broken image references across the entire repository!");
}

// 4. Browser-based Image Decoding & Network Verification with Playwright
console.log("\n=== Testing Live Image Decoding and HTTP Status via Chrome ===");
(async () => {
  const browser = await chromium.launch({
    headless: true,
    executablePath: "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe",
  });
  const page = await browser.newPage();

  const results = [];
  for (const [url] of references.entries()) {
    const liveUrl = `https://mect.org.in${url}`;
    const res = await page.goto(liveUrl);
    const status = res ? res.status() : 0;
    const contentType = res ? res.headers()["content-type"] : "";
    
    // Evaluate natural width/height in browser
    let naturalWidth = 0;
    let naturalHeight = 0;
    let decoded = false;

    if (status === 200) {
      const imgInfo = await page.evaluate(async (src) => {
        return new Promise((resolve) => {
          const img = new Image();
          img.onload = () => resolve({ w: img.naturalWidth, h: img.naturalHeight, ok: true });
          img.onerror = () => resolve({ w: 0, h: 0, ok: false });
          img.src = src;
        });
      }, liveUrl);
      naturalWidth = imgInfo.w;
      naturalHeight = imgInfo.h;
      decoded = imgInfo.ok;
    }

    results.push({
      url,
      status,
      contentType,
      naturalWidth,
      naturalHeight,
      decoded
    });
  }

  await browser.close();

  const failedLive = results.filter(r => r.status !== 200 || !r.decoded);
  console.log(`Live Verified: ${results.length - failedLive.length} / ${results.length} images successfully decoded in browser`);
  if (failedLive.length > 0) {
    console.log("FAILED IMAGES:");
    failedLive.forEach(f => console.log(`  ${f.url} -> status:${f.status} decoded:${f.decoded}`));
  } else {
    console.log("✅ All referenced images successfully return HTTP 200 and decode in Chrome!");
  }

  // Print authentic field photos table
  console.log("\n=== Authentic Field Photos Verification (/images/programmes/field_photo_*) ===");
  const fieldPhotos = results.filter(r => r.url.includes("field_photo"));
  for (const fp of fieldPhotos) {
    console.log(`  ${fp.url} | ${fp.naturalWidth}x${fp.naturalHeight} | ${fp.contentType} | decoded: ${fp.decoded}`);
  }

  // Save report data
  fs.writeFileSync(
    "audit/image_forensic_results.json",
    JSON.stringify({ totalFiles: allPhysicalFiles.length, references: results, broken }, null, 2)
  );
  console.log("\nSaved image forensic results to audit/image_forensic_results.json");
})();
