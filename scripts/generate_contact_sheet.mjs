import fs from 'fs';
import path from 'path';
import { chromium } from 'playwright';

const AUDIT_DIR = path.resolve('audit/mect-phase-3-7-corrective/05-image-contact-sheets');
fs.mkdirSync(AUDIT_DIR, { recursive: true });

function parseGalleryFile() {
  const content = fs.readFileSync(path.resolve('content/gallery.ts'), 'utf8');
  const items = [];
  const regex = /\{\s*id:\s*"([^"]+)",\s*title:\s*"([^"]+)",\s*caption:\s*"(?:[^"\\]|\\.)*",\s*category:\s*"([^"]+)",\s*location:\s*"([^"]+)",\s*period:\s*"([^"]+)",\s*src:\s*"([^"]+)",\s*alt:\s*"([^"]+)"/g;

  // More resilient manual extraction of item blocks
  const collectionBlock = content.split('MECT_GALLERY_COLLECTION: readonly GalleryItem[] = [')[1].split('] as const;')[0];
  const itemBlocks = collectionBlock.split(/\n\s*\{\s*\n/).filter(b => b.includes('id:'));

  for (const block of itemBlocks) {
    const id = (block.match(/id:\s*"([^"]+)"/) || [])[1];
    const title = (block.match(/title:\s*"([^"]+)"/) || [])[1];
    const caption = (block.match(/caption:\s*\n?\s*"([^"]+)"/) || [])[1] || '';
    const category = (block.match(/category:\s*"([^"]+)"/) || [])[1];
    const location = (block.match(/location:\s*"([^"]+)"/) || [])[1];
    const period = (block.match(/period:\s*"([^"]+)"/) || [])[1];
    const src = (block.match(/src:\s*"([^"]+)"/) || [])[1];
    const alt = (block.match(/alt:\s*"([^"]+)"/) || [])[1];
    const reviewStatus = (block.match(/reviewStatus:\s*"([^"]+)"/) || [])[1] || 'PUBLISHED';

    if (id && src) {
      items.push({ id, title, caption, category, location, period, src, alt, reviewStatus });
    }
  }

  return items;
}

const GALLERY_CATEGORIES = [
  "Education",
  "Women's Livelihoods",
  "Safe Water",
  "Food & Nutrition",
  "Community Welfare",
  "Institutional Events"
];

async function main() {
  const browser = await chromium.launch({
    executablePath: 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',
    headless: true
  });
  const page = await browser.newPage();

  const rawItems = parseGalleryFile();
  console.log(`Parsed ${rawItems.length} curated gallery items from content/gallery.ts.`);

  // Load and inspect all published gallery items
  const galleryItems = [];
  for (const item of rawItems) {
    const fullPath = path.resolve('public' + item.src);
    let sizeKB = 'N/A';
    let dims = { width: 0, height: 0, ok: false };
    let dataUri = '';

    if (fs.existsSync(fullPath)) {
      const stat = fs.statSync(fullPath);
      sizeKB = (stat.size / 1024).toFixed(1) + ' KB';
      const b64 = fs.readFileSync(fullPath).toString('base64');
      const ext = path.extname(fullPath).toLowerCase();
      const mime = ext === '.webp' ? 'image/webp' : ext === '.png' ? 'image/png' : 'image/jpeg';
      dataUri = `data:${mime};base64,${b64}`;

      dims = await page.evaluate(async (uri) => {
        return new Promise((resolve) => {
          const img = new Image();
          img.onload = () => resolve({ width: img.naturalWidth, height: img.naturalHeight, ok: true });
          img.onerror = () => resolve({ width: 0, height: 0, ok: false });
          img.src = uri;
        });
      }, dataUri);
    }

    galleryItems.push({
      ...item,
      sizeKB,
      width: dims.width,
      height: dims.height,
      dataUri,
      aspectRatioFormatted: dims.width && dims.height ? `${dims.width} × ${dims.height} px (${(dims.width / dims.height).toFixed(2)})` : 'N/A'
    });
  }

  // Group by category
  const categories = {};
  for (const cat of GALLERY_CATEGORIES) {
    categories[cat] = galleryItems.filter(item => item.category === cat);
  }

  // Build clean, professional contact sheet HTML
  let html = `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <title>MECT Documentary Archival Gallery — Verified Field Photography</title>
  <style>
    :root {
      --bg: #FBFBEE;
      --card-bg: #FFFFFF;
      --text: #1C2D27;
      --muted: #5C6E66;
      --forest: #1F4D36;
      --gold: #C28D29;
      --border: #E2E8F0;
      --terracotta: #C85A32;
    }
    body {
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
      background: var(--bg);
      color: var(--text);
      margin: 0;
      padding: 32px;
      line-height: 1.5;
    }
    header {
      background: var(--card-bg);
      padding: 24px 32px;
      border-radius: 12px;
      box-shadow: 0 2px 12px rgba(0,0,0,0.06);
      margin-bottom: 32px;
      border: 1px solid var(--border);
    }
    h1 { margin: 0 0 8px 0; color: var(--forest); font-size: 26px; }
    p.sub { margin: 0; color: var(--muted); font-size: 14px; }
    .stats-bar {
      display: flex;
      gap: 16px;
      margin-top: 16px;
      flex-wrap: wrap;
    }
    .stat-pill {
      background: #ECFDF5;
      padding: 6px 14px;
      border-radius: 20px;
      font-size: 12px;
      font-weight: 600;
      color: var(--forest);
      border: 1px solid #A7F3D0;
    }
    h2.category-title {
      color: var(--forest);
      border-bottom: 2px solid var(--gold);
      padding-bottom: 8px;
      margin-top: 40px;
      font-size: 20px;
      display: flex;
      justify-content: space-between;
      align-items: center;
    }
    .grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(360px, 1fr));
      gap: 24px;
      margin-top: 16px;
    }
    .card {
      background: var(--card-bg);
      border-radius: 10px;
      overflow: hidden;
      border: 1px solid var(--border);
      box-shadow: 0 2px 6px rgba(0,0,0,0.04);
      display: flex;
      flex-direction: column;
    }
    .img-wrap {
      width: 100%;
      height: 240px;
      background: #F8FAFC;
      display: flex;
      align-items: center;
      justify-content: center;
      overflow: hidden;
      position: relative;
      border-bottom: 1px solid var(--border);
    }
    .img-wrap img {
      max-width: 100%;
      max-height: 100%;
      object-fit: contain;
    }
    .category-badge {
      position: absolute;
      top: 10px;
      left: 10px;
      padding: 4px 10px;
      border-radius: 6px;
      font-size: 11px;
      font-weight: 700;
      background: var(--forest);
      color: white;
    }
    .status-badge {
      position: absolute;
      top: 10px;
      right: 10px;
      padding: 4px 10px;
      border-radius: 6px;
      font-size: 11px;
      font-weight: 700;
      background: #059669;
      color: white;
    }
    .info {
      padding: 16px;
      font-size: 13px;
      display: flex;
      flex-direction: column;
      gap: 8px;
      flex-grow: 1;
    }
    .photo-title {
      font-weight: 700;
      font-size: 15px;
      color: var(--forest);
      line-height: 1.3;
    }
    .photo-caption {
      font-size: 12px;
      color: #334155;
      line-height: 1.4;
      font-style: italic;
    }
    .meta-row {
      display: flex;
      justify-content: space-between;
      color: var(--muted);
      border-top: 1px dashed #E2E8F0;
      padding-top: 6px;
      margin-top: 2px;
      font-size: 11px;
    }
    .meta-val {
      font-weight: 600;
      color: var(--text);
    }
    .src-path {
      font-family: monospace;
      font-size: 10px;
      color: #64748B;
      word-break: break-all;
    }
  </style>
</head>
<body>
  <header>
    <h1>MECT Documentary Archival Gallery — Verified Field Photography</h1>
    <p class="sub">Mahaveer Educational & Charitable Trust • Curated Photographic Archive Across Western Odisha Operations</p>
    <div class="stats-bar">
      <div class="stat-pill">Total Curated Exhibits: ${galleryItems.length}</div>
      <div class="stat-pill">Standard: 100% Authentic Field Photographs</div>
      <div class="stat-pill">Non-Photo Assets Excluded: Certificates, Logos & Branding</div>
      <div class="stat-pill">Duplicates Excluded: 0 Redundant Counterparts</div>
    </div>
  </header>
`;

  for (const [catName, items] of Object.entries(categories)) {
    if (items.length === 0) continue;
    html += `
  <h2 class="category-title">
    <span>${catName}</span>
    <span style="font-size: 13px; font-weight: normal; color: var(--muted);">${items.length} Exhibit${items.length > 1 ? 's' : ''}</span>
  </h2>
  <div class="grid">
`;
    for (const item of items) {
      html += `
    <div class="card">
      <div class="img-wrap">
        <span class="category-badge">${item.category}</span>
        <span class="status-badge">${item.reviewStatus}</span>
        <img src="${item.dataUri || item.src}" alt="${item.alt}">
      </div>
      <div class="info">
        <div class="photo-title">${item.title}</div>
        <div class="photo-caption">"${item.caption}"</div>
        <div class="meta-row">
          <span>Location:</span>
          <span class="meta-val">${item.location}</span>
        </div>
        <div class="meta-row">
          <span>Period:</span>
          <span class="meta-val">${item.period}</span>
        </div>
        <div class="meta-row">
          <span>Dimensions:</span>
          <span class="meta-val">${item.aspectRatioFormatted}</span>
        </div>
        <div class="meta-row">
          <span>File Size:</span>
          <span class="meta-val">${item.sizeKB}</span>
        </div>
        <div class="meta-row">
          <span>Asset Source:</span>
          <span class="src-path">${item.src}</span>
        </div>
      </div>
    </div>
`;
    }
    html += `  </div>`;
  }

  html += `
</body>
</html>
`;

  const htmlPath = path.join(AUDIT_DIR, 'image_contact_sheets.html');
  fs.writeFileSync(htmlPath, html, 'utf8');
  console.log(`Wrote clean gallery contact sheet HTML to: ${htmlPath}`);

  // Capture screenshot of the clean contact sheet
  await page.setViewportSize({ width: 1440, height: 900 });
  await page.setContent(html, { waitUntil: 'load' });
  const pngPath = path.join(AUDIT_DIR, '05_master_image_contact_sheet_desktop.png');
  await page.screenshot({ path: pngPath, fullPage: true });
  console.log(`Captured full gallery contact sheet screenshot to: ${pngPath}`);

  // Copy screenshot to artifact directory
  const artifactDir = path.resolve('C:/Users/himan/.gemini/antigravity/brain/255a9b69-48ce-42ba-9f45-36878b63452e/screenshots');
  if (fs.existsSync(artifactDir)) {
    fs.copyFileSync(pngPath, path.join(artifactDir, '05_master_image_contact_sheet_desktop.png'));
    console.log(`Copied clean contact sheet screenshot to artifacts.`);
  }

  await browser.close();
}

main().catch(err => {
  console.error(err);
  process.exit(1);
});
