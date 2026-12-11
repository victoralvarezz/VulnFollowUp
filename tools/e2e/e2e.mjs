import chromium from '@sparticuz/chromium'; import puppeteer from 'puppeteer-core'; import fs from 'fs';
const axeSrc = fs.readFileSync('node_modules/axe-core/axe.min.js', 'utf8');
const OUT = '/home/claude/vf/docs/di/capturas'; const BASE = 'http://localhost:4300';
const b = await puppeteer.launch({ args: [...chromium.args, '--no-sandbox'], executablePath: await chromium.executablePath(), headless: 'shell' });
const errors = []; const report = [];
async function audit(page, name) {
  await page.evaluate(axeSrc);
  const r = await page.evaluate(async () => { const x = await axe.run(document, { runOnly: { type: 'tag', values: ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'] } }); return x.violations.map(v => ({ id: v.id, impact: v.impact, n: v.nodes.length, help: v.help, sample: v.nodes[0]?.html?.slice(0, 140) })); });
  report.push({ page: name, violations: r }); console.log(name, r.length ? JSON.stringify(r) : 'axe: 0 violaciones');
}
const mk = async (w, h, dark) => { const p = await b.newPage(); await p.setViewport({ width: w, height: h, deviceScaleFactor: 1 });
  await p.emulateMediaFeatures([{ name: 'prefers-color-scheme', value: dark ? 'dark' : 'light' }]);
  p.on('console', m => { if (m.type() === 'error') errors.push(m.text()); }); p.on('pageerror', e => errors.push(String(e))); return p; };
const settle = (p, ms = 600) => new Promise(r => setTimeout(r, ms));
const shot = (p, n) => p.screenshot({ path: `${OUT}/${n}.png` });

for (const dark of [false, true]) {
  const tag = dark ? 'oscuro' : 'claro';
  const p = await mk(1366, 860, dark);
  await p.goto(BASE + '/login', { waitUntil: 'networkidle0' }); await settle(p);
  await shot(p, `01-login-${tag}`); await audit(p, `login-${tag}`);
  // validación reactiva
  await p.click('button[type=submit]'); await settle(p, 300);
  const msgs = await p.$$eval('.field-error', e => e.map(x => x.textContent.trim())); console.log('login vacío →', msgs);
  await shot(p, `02-login-errores-${tag}`);
  // login analista
  await p.type('ion-input[formcontrolname=username] input', 'analyst'); await p.type('ion-input[formcontrolname=password] input', 'Analyst#2026');
  await p.click('button[type=submit]'); await p.waitForSelector('vf-dashboard h1', { timeout: 8000 }); await settle(p, 900);
  await shot(p, `03-panel-${tag}`); await audit(p, `panel-${tag}`);
  await p.goto(BASE + '/assets', { waitUntil: 'networkidle0' }).catch(()=>{}); await settle(p);
  if (!await p.$('vf-assets')) { await p.evaluate(() => document.querySelector('a[href="/assets"]').click()); await settle(p, 800); }
  await shot(p, `04-activos-${tag}`); await audit(p, `activos-${tag}`);
  // Formulario de activo con errores
  await p.evaluate(() => [...document.querySelectorAll('button')].find(x => x.textContent.includes('Nuevo activo')).click()); await settle(p, 700);
  await p.evaluate(() => { const m = document.querySelector('ion-modal.show-modal'); m.querySelector('button[type=submit]').click(); }); await settle(p, 400);
  await shot(p, `05-activo-formulario-${tag}`); await audit(p, `activo-modal-${tag}`);
  await p.keyboard.press('Escape'); await settle(p, 500);
  await p.evaluate(() => document.querySelector('a[href="/vulnerabilities"]').click()); await p.waitForSelector('vf-vulnerabilities table', { timeout: 6000 }); await settle(p, 500);
  await shot(p, `06-vulnerabilidades-${tag}`); await audit(p, `vulnerabilidades-${tag}`);
  // cambio de estado
  await p.evaluate(() => [...document.querySelectorAll('tbody button')].find(x => !x.disabled).click()); await settle(p, 700);
  await p.evaluate(() => { const m = document.querySelector('ion-modal.show-modal'); m.querySelector('input[type=radio]').click(); }); await settle(p, 300);
  await shot(p, `07-cambio-estado-${tag}`); await audit(p, `modal-estado-${tag}`);
  await p.keyboard.press('Escape'); await settle(p, 400);
  if (!dark) {
    await p.evaluate(() => { const b = [...document.querySelectorAll('button')].find(x => x.textContent.includes('Registrar vulnerabilidad')); b.click(); }); await settle(p, 700);
    await shot(p, `08-nueva-vulnerabilidad-${tag}`); await audit(p, `modal-nueva-vuln-${tag}`); await p.keyboard.press('Escape'); await settle(p, 400);
    await p.evaluate(() => document.querySelector('a[href^="/vulnerabilities/"]').click()); await settle(p, 900); await shot(p, `09-detalle-cvss-${tag}`); await audit(p, `detalle-${tag}`);
  }
  await p.evaluate(() => document.querySelector('a[href="/providers"]').click()); await settle(p, 900);
  await shot(p, `10-proveedores-${tag}`); await audit(p, `proveedores-${tag}`);
  await p.close();
}
const m = await mk(390, 844, false);
await m.goto(BASE + '/login', { waitUntil: 'networkidle0' }); await settle(m);
await m.type('ion-input[formcontrolname=username] input', 'viewer'); await m.type('ion-input[formcontrolname=password] input', 'Viewer#2026');
await m.click('button[type=submit]'); await m.waitForSelector('vf-dashboard h1'); await settle(m, 800); await shot(m, '11-movil-panel-claro');
await audit(m, 'movil-panel');
await b.close();
fs.writeFileSync('/home/claude/browser/axe-report.json', JSON.stringify(report, null, 2));
console.log('CONSOLE ERRORS:', errors.length ? errors.slice(0, 8) : 'ninguno');
