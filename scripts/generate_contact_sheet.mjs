import fs from 'fs';
import path from 'path';
import { chromium } from 'playwright';

const PUBLIC_DIR = path.resolve('public');
const AUDIT_DIR = path.resolve('audit/mect-phase-3-7-corrective/05-image-contact-sheets');
fs.mkdirSync(AUDIT_DIR, { recursive: true });

// Collect all files in public
function getFiles(dir, base = '') {
  let results = [];
  const list = fs.readdirSync(dir);
  list.forEach(file => {
    const fullPath = path.join(dir, file);
    const relPath = path.join(base, file).replace(/\\/g, '/');
    const stat = fs.statSync(fullPath);
    if (stat && stat.isDirectory()) {
      results = results.concat(getFiles(fullPath, relPath));
    } else {
      results.push({
        fullPath,
        relPath: '/' + relPath,
        fileName: file,
        sizeBytes: stat.size,
        sizeKB: (stat.size / 1024).toFixed(1) + ' KB',
        ext: path.extname(file).toLowerCase(),
      });
    }
  });
  return results;
}

const allFiles = getFiles(PUBLIC_DIR);

// Scan source code for references to each file
const srcFiles = [];
function scanSrc(dir) {
  fs.readdirSync(dir).forEach(f => {
    const p = path.join(dir, f);
    if (fs.statSync(p).isDirectory()) {
      if (f !== 'node_modules' && f !== '.next' && f !== '.git') scanSrc(p);
    } else if (/\.(tsx|ts|jsx|js|json|md)$/.test(f)) {
      srcFiles.push({ path: p, content: fs.readFileSync(p, 'utf8') });
    }
  });
}
scanSrc(path.resolve('src'));
scanSrc(path.resolve('content'));

// Assign categories and usage
allFiles.forEach(item => {
  const references = [];
  const term1 = item.fileName;
  const term2 = item.relPath;
  srcFiles.forEach(sf => {
    if (sf.content.includes(term1) || sf.content.includes(term2)) {
      references.push(path.relative(process.cwd(), sf.path).replace(/\\/g, '/'));
    }
  });
  item.references = [...new Set(references)];
  item.isUsed = item.references.length > 0;

  // Category
  const p = item.relPath;
  if (p.includes('/trustees/') || p.includes('Kampa') || p.includes('Nayak')) {
    item.category = 'Governance & Leadership Portraits';
  } else if (p.includes('field_photo_1') || p.includes('field_photo_4') || p.includes('library')) {
    item.category = 'Education & Peer Mentorship';
  } else if (p.includes('field_photo_6') || p.includes('field_photo_8') || p.includes('women')) {
    item.category = "Women's Vocational Livelihood";
  } else if (p.includes('field_photo_3') || p.includes('water')) {
    item.category = 'Safe Drinking Water (Jal Seva)';
  } else if (p.includes('field_photo_7') || p.includes('food') || p.includes('public-health')) {
    item.category = 'Food Relief & Community Nutrition';
  } else if (p.includes('field_photo_2') || p.includes('sports')) {
    item.category = 'Youth Sports & Extracurricular';
  } else if (p.includes('field_photo_5') || p.includes('field_photo_9') || p.includes('campus') || p.includes('trustees-campus')) {
    item.category = 'Campus & Field Operations';
  } else if (p.includes('logo') || p.includes('seal') || p.includes('banner') || p.includes('certificate') || p.includes('favicon')) {
    item.category = 'Official Seals, Certificates & Branding';
  } else if (item.ext === '.jpeg' || item.ext === '.jpg') {
    item.category = 'Archival Counterpart Fallback (JPEG)';
  } else {
    item.category = 'General Community Assets';
  }
});

async function main() {
  const browser = await chromium.launch({
    executablePath: 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',
    headless: true
  });
  const page = await browser.newPage();

  // Get image dimensions via browser
  for (const item of allFiles) {
    if (['.webp', '.png', '.jpeg', '.jpg', '.ico'].includes(item.ext)) {
      const b64 = fs.readFileSync(item.fullPath).toString('base64');
      const mime = item.ext === '.webp' ? 'image/webp' : item.ext === '.png' ? 'image/png' : item.ext === '.ico' ? 'image/x-icon' : 'image/jpeg';
      const dataUri = `data:${mime};base64,${b64}`;
      const dims = await page.evaluate(async (uri) => {
        return new Promise((resolve) => {
          const img = new Image();
          img.onload = () => resolve({ width: img.naturalWidth, height: img.naturalHeight, ok: true });
          img.onerror = () => resolve({ width: 0, height: 0, ok: false });
          img.src = uri;
        });
      }, dataUri);
      item.width = dims.width;
      item.height = dims.height;
      item.aspectRatio = dims.width && dims.height ? (dims.width / dims.height).toFixed(2) : 'N/A';
      item.dataUri = dataUri;
    }
  }

  // Group by category
  const categories = {};
  allFiles.forEach(item => {
    if (!categories[item.category]) categories[item.category] = [];
    categories[item.category].push(item);
  });

  // Build HTML
  let html = `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <title>MECT Phase 3.7 — Master Physical Asset Contact Sheet & Deep Inventory</title>
  <style>
    :root {
      --bg: #FBFBEE;
      --card-bg: #FFFFFF;
      --text: #1C2D27;
      --muted: #5C6E66;
      --forest: #1F4D36;
      --gold: #C28D29;
      --border: #E2E8F0;
      --accent: #2A6B4B;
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
      background: #F1F5F9;
      padding: 6px 14px;
      border-radius: 20px;
      font-size: 12px;
      font-weight: 600;
      color: var(--forest);
      border: 1px solid #CBD5E1;
    }
    .stat-pill.success { background: #ECFDF5; color: #065F46; border-color: #A7F3D0; }
    .stat-pill.warning { background: #FFFBEB; color: #92400E; border-color: #FDE68A; }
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
      grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
      gap: 20px;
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
      height: 220px;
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
    .status-badge {
      position: absolute;
      top: 8px;
      right: 8px;
      padding: 4px 8px;
      border-radius: 6px;
      font-size: 10px;
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.5px;
    }
    .badge-used { background: #059669; color: white; }
    .badge-fallback { background: #64748B; color: white; }
    .info {
      padding: 14px;
      font-size: 12px;
      display: flex;
      flex-direction: column;
      gap: 6px;
      flex-grow: 1;
    }
    .file-name {
      font-weight: 700;
      font-size: 13px;
      color: var(--text);
      word-break: break-all;
    }
    .rel-path {
      font-family: monospace;
      color: var(--muted);
      font-size: 11px;
    }
    .meta-row {
      display: flex;
      justify-content: space-between;
      color: var(--muted);
      border-top: 1px dashed #E2E8F0;
      padding-top: 4px;
      margin-top: 2px;
    }
    .meta-val {
      font-weight: 600;
      color: var(--text);
    }
    .refs-title {
      font-weight: 600;
      color: var(--forest);
      margin-top: 4px;
      font-size: 11px;
    }
    .refs-list {
      margin: 0;
      padding-left: 14px;
      font-family: monospace;
      font-size: 10px;
      color: #334155;
      max-height: 60px;
      overflow-y: auto;
    }
  </style>
</head>
<body>
  <header>
    <h1>MECT Phase 3.7 — Master Physical Asset Contact Sheet & Deep Inventory</h1>
    <p class="sub">Mahaveer Educational & Charitable Trust • Complete Physical Asset Verification across public/ folder</p>
    <div class="stats-bar">
      <div class="stat-pill">Total Assets: ${allFiles.length}</div>
      <div class="stat-pill success">Actively Referenced: ${allFiles.filter(f => f.isUsed).length}</div>
      <div class="stat-pill warning">Archival / Fallbacks: ${allFiles.filter(f => !f.isUsed).length}</div>
      <div class="stat-pill">WebP Modern: ${allFiles.filter(f => f.ext === '.webp').length}</div>
      <div class="stat-pill">PNG / Certificates: ${allFiles.filter(f => f.ext === '.png').length}</div>
      <div class="stat-pill">JPEG Counterparts: ${allFiles.filter(f => f.ext === '.jpeg' || f.ext === '.jpg').length}</div>
    </div>
  </header>
`;

  for (const [catName, items] of Object.entries(categories)) {
    html += `
  <h2 class="category-title">
    <span>${catName}</span>
    <span style="font-size: 13px; font-weight: normal; color: var(--muted);">${items.length} file${items.length > 1 ? 's' : ''}</span>
  </h2>
  <div class="grid">
`;
    for (const item of items) {
      const badgeClass = item.isUsed ? 'badge-used' : 'badge-fallback';
      const badgeText = item.isUsed ? 'Referenced' : 'Counterpart / Fallback';
      html += `
    <div class="card">
      <div class="img-wrap">
        <span class="status-badge ${badgeClass}">${badgeText}</span>
        <img src="${item.dataUri || item.relPath}" alt="${item.fileName}">
      </div>
      <div class="info">
        <div class="file-name">${item.fileName}</div>
        <div class="rel-path">${item.relPath}</div>
        <div class="meta-row">
          <span>Dimensions:</span>
          <span class="meta-val">${item.width ? `${item.width} × ${item.height} px (${item.aspectRatio})` : 'N/A'}</span>
        </div>
        <div class="meta-row">
          <span>File Size:</span>
          <span class="meta-val">${item.sizeKB}</span>
        </div>
        <div class="meta-row">
          <span>Format:</span>
          <span class="meta-val">${item.ext.toUpperCase().replace('.', '')}</span>
        </div>
        ${item.isUsed ? `
        <div class="refs-title">Referenced in (${item.references.length} targets):</div>
        <ul class="refs-list">
          ${item.references.map(r => `<li>${r}</li>`).join('')}
        </ul>
        ` : `
        <div class="refs-title" style="color: #64748B;">Role: Archived high-res JPEG counterpart for backwards compatibility</div>
        `}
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
  console.log(`Wrote contact sheet HTML to: ${htmlPath}`);

  // Now capture screenshot of contact sheet
  await page.setViewportSize({ width: 1440, height: 900 });
  await page.setContent(html, { waitUntil: 'load' });
  const pngPath = path.join(AUDIT_DIR, '05_master_image_contact_sheet_desktop.png');
  await page.screenshot({ path: pngPath, fullPage: true });
  console.log(`Captured full contact sheet screenshot to: ${pngPath}`);

  // Copy screenshot to artifact directory
  const artifactDir = path.resolve('C:/Users/himan/.gemini/antigravity/brain/255a9b69-48ce-42ba-9f45-36878b63452e/screenshots');
  if (fs.existsSync(artifactDir)) {
    fs.copyFileSync(pngPath, path.join(artifactDir, '05_master_image_contact_sheet_desktop.png'));
    console.log(`Copied contact sheet screenshot to artifacts.`);
  }

  await browser.close();
}

main().catch(err => {
  console.error(err);
  process.exit(1);
});
