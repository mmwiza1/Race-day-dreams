// Development-only: screenshots the HTML pages written by render_muscle_map_poc.py.
const { chromium } = require('playwright');
const fs = require('fs');
(async () => {
  const jobs = JSON.parse(fs.readFileSync(process.argv[2], 'utf8'));
  const browser = await chromium.launch();
  for (const j of jobs) {
    const page = await browser.newPage({ viewport: { width: j.width, height: 600 }, deviceScaleFactor: j.scale });
    await page.setContent(fs.readFileSync(j.html, 'utf8'));
    await page.screenshot({ path: j.png, fullPage: true });
    await page.close();
  }
  await browser.close();
})();
