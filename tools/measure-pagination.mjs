// Tamaño de la respuesta de GET /api/vulnerabilities: sin paginar (500 registros) frente a página de 25. Datos: fixtures replicados.
import fs from 'fs'; import zlib from 'zlib';
const fx = JSON.parse(fs.readFileSync(process.argv[2], 'utf8')).vulnerabilities;
const all = Array.from({ length: 500 }, (_, i) => ({ ...fx[i % fx.length], id: i + 1, cveId: `VFU-${String(i + 1).padStart(4, '0')}` }));
const size = items => { const b = Buffer.from(JSON.stringify({ items, total: all.length, page: 0, size: items.length })); return { raw: b.length, gzip: zlib.gzipSync(b).length }; };
const r = { sinPaginar_500: size(all), pagina_25: size(all.slice(0, 25)), pagina_10: size(all.slice(0, 10)) };
r.ahorroRawPct25 = +(100 * (1 - r.pagina_25.raw / r.sinPaginar_500.raw)).toFixed(1);
r.ahorroGzipPct25 = +(100 * (1 - r.pagina_25.gzip / r.sinPaginar_500.gzip)).toFixed(1);
console.log(JSON.stringify(r, null, 2)); fs.writeFileSync(process.argv[3], JSON.stringify(r, null, 2));
