// Mediciones reproducibles de DI (Sostenibilidad). Uso: node measure-di.mjs <dist-baseline> <dist-optimizada> <salida.json>
// Requiere: npm i puppeteer-core @sparticuz/chromium   (Chromium headless; sirve los builds con gzip como haría Nginx)
import chromium from '@sparticuz/chromium'; import puppeteer from 'puppeteer-core';
import http from 'http'; import fs from 'fs'; import path from 'path'; import zlib from 'zlib';
const [, , BASE_DIR, OPT_DIR, OUT] = process.argv;
const types = { '.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css', '.json': 'application/json', '.svg': 'image/svg+xml', '.woff2': 'font/woff2', '.woff': 'font/woff' };
const serve = (root, port) => new Promise(res => { const s = http.createServer((q, r) => {
  let p = path.join(root, decodeURIComponent(q.url.split('?')[0])); if (!fs.existsSync(p) || fs.statSync(p).isDirectory()) p = path.join(root, 'index.html');
  const ext = path.extname(p); let body = fs.readFileSync(p); const h = { 'content-type': types[ext] || 'application/octet-stream' };
  if (['.html', '.js', '.css', '.json', '.svg'].includes(ext)) { body = zlib.gzipSync(body, { level: 6 }); h['content-encoding'] = 'gzip'; }
  h['content-length'] = body.length; r.writeHead(200, h); r.end(body); }).listen(port, () => res(s)); });
const wait = ms => new Promise(r => setTimeout(r, ms));
const browser = await puppeteer.launch({ args: [...chromium.args, '--no-sandbox'], executablePath: await chromium.executablePath(), headless: 'shell' });

async function firstLoad(dir, port) {
  const srv = await serve(dir, port); const page = await browser.newPage(); const cdp = await page.createCDPSession(); await cdp.send('Network.enable');
  const reqs = new Map(); let total = 0;
  cdp.on('Network.responseReceived', e => reqs.set(e.requestId, { type: e.type, url: e.response.url }));
  cdp.on('Network.loadingFinished', e => { const r = reqs.get(e.requestId); if (r) { r.bytes = e.encodedDataLength; total += e.encodedDataLength; } });
  await page.goto(`http://localhost:${port}/login`, { waitUntil: 'networkidle0' }); await wait(500);
  const by = {}; for (const r of reqs.values()) { by[r.type] ??= { n: 0, bytes: 0 }; by[r.type].n++; by[r.type].bytes += r.bytes || 0; }
  await page.close(); srv.close(); return { requests: reqs.size, totalBytes: total, byType: by };
}

async function session(dir, port, nocache) {
  const srv = await serve(dir, port); const page = await browser.newPage();
  await page.evaluateOnNewDocument(nc => { if (nc) localStorage.setItem('vfu.nocache', '1'); }, nocache);
  await page.goto(`http://localhost:${port}/login`, { waitUntil: 'networkidle0' });
  await page.type('ion-input[formcontrolname=username] input', 'analyst'); await page.type('ion-input[formcontrolname=password] input', 'Analyst#2026');
  await page.click('button[type=submit]'); await page.waitForSelector('vf-dashboard h1'); await wait(500);
  const go = async href => { await page.evaluate(h => document.querySelector(`a[href="${h}"]`).click(), href); await wait(700); };
  for (const href of ['/vulnerabilities', '/assets', '/providers', '/dashboard', '/vulnerabilities', '/assets', '/dashboard', '/providers', '/vulnerabilities']) await go(href);
  const r = await page.evaluate(() => ({ network: __vf.network(), cached: __vf.cached(), bytes: __vf.bytes() }));
  await page.close(); srv.close(); return r;
}

const out = {
  generated: new Date().toISOString(),
  firstLoad: { baseline: await firstLoad(BASE_DIR, 4401), optimized: await firstLoad(OPT_DIR, 4402) },
  session: { noCache: await session(OPT_DIR, 4403, true), withCache: await session(OPT_DIR, 4404, false) },
};
fs.writeFileSync(OUT, JSON.stringify(out, null, 2)); console.log(JSON.stringify(out, null, 2)); await browser.close();
