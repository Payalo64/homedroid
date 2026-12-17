// Ukrainian README screenshots: the same dashboard pages as docs/screenshots/, in Ukrainian.
//   node tests/dashboard-mock/server.cjs &                      # password "demo"
//   PLAYWRIGHT_MODULE=/path/to/node_modules/playwright node tools/marketing/capture-readme-uk.cjs [name,...]
// Writes docs/screenshots/uk/dashboard-<name>.png at 1440×900 (demo data from the mock, not a real phone).
'use strict';
const {chromium} = require(process.env.PLAYWRIGHT_MODULE || 'playwright');
const path = require('node:path');
const fs = require('node:fs');
const base = process.env.MOCK_URL || 'http://127.0.0.1:8787';
const out = path.resolve(__dirname, '../../docs/screenshots/uk');
const DB = 'databases/alpine/srv/my-blog/data/app.sqlite';
const dark = {layout: {shell: 'sidebar'}, theme: {mode: 'fixed', skin: 'forest'}};
const jobs = [
  {name: 'overview-dark', hash: 'overview', prefs: dark},
  {name: 'overview-light', hash: 'overview', prefs: {layout: {shell: 'topbar'}, theme: {mode: 'fixed', skin: 'homedroid-light'}}},
  {name: 'customize', hash: 'overview', prefs: dark, steps: [`openCustomize()`]},
  {name: 'modules-dark', hash: 'modules', prefs: dark},
  {name: 'files-dark', hash: 'files', prefs: dark},
  {name: 'ai-dark', hash: 'ai', prefs: dark},
  {name: 'domains-dark', hash: 'domains', prefs: dark},
  {name: 'desktop-dark', hash: 'desktop', prefs: dark, steps: [`ACT.dkPair()`, `ACT.mpSelect({dataset:{id:'b-4'}})`,
    `(() => { const t = [...document.querySelectorAll('h2, h3, h4, b, strong')].find(e => /^(MacroPads deck|Колода MacroPads)$/.test(e.textContent.trim())); if (t) { t.scrollIntoView({block: 'start'}); scrollBy(0, -40); } })()`]},
  {name: 'deploys-dark', hash: 'deploys/my-blog/pipelines', prefs: dark},
  {name: 'databases-dark', hash: DB, prefs: dark},
  {name: 'mcp-dark', hash: 'mcp', prefs: dark},
  {name: 'mail-dark', hash: 'mail', prefs: dark, pre: [['mail/_mock', {phase: 'ready'}]], steps: [`ACT.mailTab({dataset: {t: 'dns'}})`]},
];
(async () => {
  fs.mkdirSync(out, {recursive: true});
  const only = process.argv[2] ? process.argv[2].split(',') : null;
  const browser = await chromium.launch({executablePath: process.env.CHROME_PATH || '/usr/bin/google-chrome', headless: true, args: ['--no-sandbox']});
  const issues = [];
  try {
    for (const job of jobs.filter(j => !only || only.includes(j.name))) {
      const context = await browser.newContext({viewport: {width: 1440, height: 900}, colorScheme: 'dark', reducedMotion: 'reduce', locale: 'uk-UA', timezoneId: 'Europe/Kyiv'});
      const page = await context.newPage();
      page.on('pageerror', e => issues.push(`${job.name}: ${e.message}`));
      await context.request.post(base + '/api/login', {data: {password: 'demo'}});
      for (const [route, data] of job.pre || []) await context.request.post(base + '/api/' + route, {data, headers: {'X-Homedroid-Request': '1'}});
      const prefs = {v: 1, updated: 1, ...job.prefs};
      await page.addInitScript(p => { try { localStorage.setItem('hd.lang', 'uk'); if (!localStorage.getItem('hd.seeded')) { localStorage.setItem('hd.prefs', JSON.stringify(p)); localStorage.setItem('hd.seeded', '1'); } } catch (e) {} }, prefs);
      await page.route('**/api/ui/prefs', r => r.request().method() === 'GET' ? r.fulfill({status: 200, contentType: 'application/json', body: '{}'}) : r.fulfill({status: 200, contentType: 'application/json', body: JSON.stringify({updated: 2})}));
      await page.goto(base + '/#' + job.hash);
      await page.locator('#appView:not(.hidden)').waitFor({timeout: 8000});
      await page.waitForTimeout(1500);
      for (const step of job.steps || []) { await page.evaluate(step).catch(e => issues.push(`${job.name}: ${e.message}`)); await page.waitForTimeout(900); }
      await page.screenshot({path: path.join(out, `dashboard-${job.name}.png`)});
      await context.close();
    }
  } finally { await browser.close(); }
  console.log(JSON.stringify({issues}, null, 2));
})().catch(e => { console.error(e); process.exitCode = 1; });
