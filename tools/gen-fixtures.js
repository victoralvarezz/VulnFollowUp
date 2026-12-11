// Genera datos sintéticos coherentes (CVSS v3.1 calculado con la fórmula oficial de FIRST).
const roundUp = x => { const i = Math.round(x * 100000); return i % 10000 === 0 ? i / 100000 : (Math.floor(i / 10000) + 1) / 10; };
function cvss31(vec) {
  const m = Object.fromEntries(vec.split('/').slice(1).map(p => p.split(':')));
  const AV = {N:.85,A:.62,L:.55,P:.2}[m.AV], AC = {L:.77,H:.44}[m.AC], UI = {N:.85,R:.62}[m.UI];
  const changed = m.S === 'C';
  const PR = changed ? {N:.85,L:.68,H:.5}[m.PR] : {N:.85,L:.62,H:.27}[m.PR];
  const cia = {H:.56,L:.22,N:0};
  const iss = 1 - (1 - cia[m.C]) * (1 - cia[m.I]) * (1 - cia[m.A]);
  const impact = changed ? 7.52 * (iss - .029) - 3.25 * Math.pow(iss - .02, 15) : 6.42 * iss;
  const expl = 8.22 * AV * AC * PR * UI;
  if (impact <= 0) return 0;
  return changed ? roundUp(Math.min(1.08 * (impact + expl), 10)) : roundUp(Math.min(impact + expl, 10));
}
const sev = s => s === 0 ? 'NONE' : s < 4 ? 'LOW' : s < 7 ? 'MEDIUM' : s < 9 ? 'HIGH' : 'CRITICAL';
const V = [
 ['AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H','Ejecución remota de código en API de pagos','Un endpoint sin autenticar permite ejecutar comandos en el servidor.',[1],'OPEN','ana.ruiz','2026-12-20'],
 ['AV:N/AC:L/PR:N/UI:N/S:C/C:H/I:H/A:H','Inyección en motor de plantillas del portal','Entrada no saneada en plantillas del portal de clientes.',[1,2],'PENDING','luis.vega','2026-12-15'],
 ['AV:N/AC:L/PR:L/UI:N/S:U/C:H/I:H/A:N','Inyección SQL en consulta de movimientos','Parámetro de filtro concatenado en una consulta SQL.',[3],'PENDING','marta.lopez','2026-12-30'],
 ['AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:N/A:N','Fuga de memoria con datos sensibles en TLS','Lectura fuera de límites expone fragmentos de memoria.',[2],'RESOLVED','ana.ruiz','2026-11-30'],
 ['AV:N/AC:L/PR:N/UI:R/S:C/C:L/I:L/A:N','XSS almacenado en comentarios internos','El campo de comentarios no codifica la salida HTML.',[4],'OPEN','luis.vega','2026-12-04'],
 ['AV:N/AC:H/PR:N/UI:N/S:U/C:H/I:H/A:H','Deserialización insegura en cola de mensajes','Objetos no confiables se deserializan sin lista blanca.',[5],'OPEN','marta.lopez','2027-01-10'],
 ['AV:L/AC:L/PR:L/UI:N/S:U/C:H/I:H/A:H','Escalada de privilegios local en el servidor de aplicaciones','Permisos excesivos en un binario con setuid.',[2],'PENDING','ana.ruiz','2026-12-22'],
 ['AV:N/AC:L/PR:L/UI:N/S:U/C:L/I:L/A:N','Control de acceso roto en listado de clientes','Falta comprobar la propiedad del recurso (IDOR).',[1,4],'OPEN','luis.vega','2026-12-08'],
 ['AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H','Denegación de servicio por petición malformada','Una cabecera sobredimensionada agota los hilos.',[5],'CLOSED','marta.lopez','2026-10-31'],
 ['AV:N/AC:L/PR:H/UI:N/S:U/C:H/I:H/A:H','Credenciales por defecto en consola de administración','La consola mantiene un usuario de fábrica.',[3],'PENDING','ana.ruiz','2026-12-18'],
 ['AV:A/AC:L/PR:N/UI:N/S:U/C:L/I:L/A:L','Protocolo de descubrimiento expuesto en la red interna','Servicio de descubrimiento sin autenticación en VLAN de gestión.',[6],'OPEN','luis.vega','2027-02-15'],
 ['AV:N/AC:L/PR:L/UI:R/S:U/C:L/I:N/A:N','Divulgación de versión en cabeceras HTTP','Las cabeceras revelan versiones exactas del servidor.',[1,4],'CLOSED','marta.lopez','2026-09-30'],
 ['AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H','Ejecución remota por componente de logging desactualizado','Biblioteca de logs vulnerable a evaluación de expresiones remotas.',[1],'PENDING','ana.ruiz','2026-12-12'],
 ['AV:P/AC:L/PR:N/UI:N/S:U/C:L/I:L/A:N','Acceso físico al puerto de diagnóstico del terminal','Puerto de servicio sin protección en el terminal.',[6],'OPEN','luis.vega','2027-03-01'],
 ['AV:N/AC:L/PR:L/UI:N/S:U/C:N/I:L/A:N','Falta de límite de intentos en el inicio de sesión','Sin control de fuerza bruta en la API de autenticación.',[1,4],'OPEN','marta.lopez','2027-01-20'],
 ['AV:N/AC:H/PR:L/UI:N/S:U/C:L/I:L/A:L','Certificado TLS con cadena incompleta','El servidor no envía el certificado intermedio.',[3],'RESOLVED','ana.ruiz','2026-11-15'],
 ['AV:N/AC:L/PR:N/UI:R/S:U/C:H/I:L/A:N','Redirección abierta tras el inicio de sesión','El parámetro de retorno no se valida.',[4],'OPEN','luis.vega','2027-02-10'],
 ['AV:L/AC:H/PR:L/UI:N/S:U/C:H/I:N/A:N','Secretos legibles en copia de seguridad local','Las copias contienen variables de entorno sin cifrar.',[3,5],'PENDING','marta.lopez','2027-01-05'],
 ['AV:N/AC:L/PR:N/UI:N/S:U/C:L/I:N/A:N','Listado de directorios habilitado en servidor estático','Autoindex activo en la ruta de recursos.',[4],'CLOSED','ana.ruiz','2026-10-15'],
 ['AV:N/AC:L/PR:L/UI:N/S:C/C:H/I:H/A:H','Salto de contenedor por montaje del socket de Docker','El contenedor monta el socket del demonio.',[5,2],'OPEN','luis.vega','2026-12-28'],
 ['AV:N/AC:H/PR:N/UI:R/S:U/C:L/I:L/A:N','Cabecera de seguridad ausente (CSP) en el portal','Sin política CSP, se facilita la inyección de scripts.',[4],'OPEN','marta.lopez','2027-02-25'],
 ['AV:L/AC:L/PR:N/UI:R/S:U/C:N/I:N/A:L','Cierre inesperado de la app de escritorio con fichero largo','La importación de un fichero muy largo bloquea el proceso.',[6],'RESOLVED','ana.ruiz','2026-11-20'],
 ['AV:N/AC:L/PR:H/UI:N/S:U/C:L/I:L/A:L','Exposición de métricas internas sin autenticación','El endpoint de métricas es accesible desde la red de gestión.',[2],'PENDING','luis.vega','2027-01-30'],
 ['AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:H/A:N','Modificación de pedidos sin firma de integridad','Los mensajes entre servicios no se firman.',[5],'OPEN','marta.lopez','2026-12-19'],
];
const assets = [
 {id:1,name:'API de pagos',type:'API',owner:'ana.ruiz',environment:'PRODUCTION',status:'ACTIVE',providerId:1},
 {id:2,name:'Servidor de aplicaciones',type:'SERVER',owner:'luis.vega',environment:'PRODUCTION',status:'ACTIVE',providerId:1},
 {id:3,name:'Base de datos de clientes',type:'DATABASE',owner:'marta.lopez',environment:'PRODUCTION',status:'ACTIVE',providerId:2},
 {id:4,name:'Portal web de clientes',type:'WEB_APP',owner:'luis.vega',environment:'PRODUCTION',status:'ACTIVE',providerId:1},
 {id:5,name:'Cola de mensajes interna',type:'MIDDLEWARE',owner:'marta.lopez',environment:'STAGING',status:'ACTIVE',providerId:3},
 {id:6,name:'Terminal de oficina',type:'ENDPOINT',owner:'ana.ruiz',environment:'DEVELOPMENT',status:'INACTIVE',providerId:null},
];
const providers = [
 {id:1,name:'HostingSur S.L.',service:'Alojamiento cloud y red',criticality:'HIGH',contract:'CT-2025-014',reviewDate:'2027-03-15',contact:'soporte@hostingsur.example'},
 {id:2,name:'DatosSegura S.A.',service:'Copias de seguridad gestionadas',criticality:'MEDIUM',contract:'CT-2024-087',reviewDate:'2026-10-01',contact:'cuentas@datossegura.example'},
 {id:3,name:'ColasPro Ltd.',service:'Mensajería gestionada',criticality:'CRITICAL',contract:'CT-2026-003',reviewDate:'2027-06-30',contact:'help@colaspro.example'},
];
const vulns = V.map((v, i) => {
  const score = cvss31('CVSS:3.1/' + v[0]);
  return { id:i+1, cveId:`VFU-${String(i+1).padStart(4,'0')}`, title:v[1], description:v[2],
    publishedAt:`2026-0${1+(i%9)}-${String(5+i).padStart(2,'0')}`, cvssVersion:'3.1',
    vector:'CVSS:3.1/'+v[0], score, severity:sev(score), status:v[4], assetIds:v[3],
    owner:v[5], dueDate:v[6], evidence:v[4]==='RESOLVED'||v[4]==='CLOSED'?'Parche aplicado y verificado en preproducción.':'' };
});
// Dos registros CVSS v4.0 (vectores de referencia documentados por FIRST; verificar con la calculadora oficial).
vulns.push({id:25,cveId:'VFU-0025',title:'Compromiso total de pasarela por fallo de validación',description:'Entrada manipulada permite control total del servicio.',publishedAt:'2026-10-02',cvssVersion:'4.0',vector:'CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:H/VI:H/VA:H/SC:N/SI:N/SA:N',score:9.3,severity:'CRITICAL',status:'OPEN',assetIds:[1],owner:'ana.ruiz',dueDate:'2026-12-14',evidence:''});
vulns.push({id:26,cveId:'VFU-0026',title:'Lectura no autorizada de expedientes',description:'Un parámetro permite leer registros ajenos.',publishedAt:'2026-10-09',cvssVersion:'4.0',vector:'CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:H/VI:N/VA:N/SC:N/SI:N/SA:N',score:8.7,severity:'HIGH',status:'PENDING',assetIds:[3],owner:'marta.lopez',dueDate:'2027-01-08',evidence:''});
const users = [
 {username:'admin',password:'Admin#2026',role:'ADMIN',name:'Administración'},
 {username:'analyst',password:'Analyst#2026',role:'ANALYST',name:'Analista de seguridad'},
 {username:'viewer',password:'Viewer#2026',role:'VIEWER',name:'Cliente (solo lectura)'},
];
const fs = require('fs'); const out = process.argv[2];
fs.mkdirSync(out,{recursive:true});
fs.writeFileSync(out+'/fixtures.json', JSON.stringify({users,assets,providers,vulnerabilities:vulns},null,2));
console.log(vulns.length,'vulnerabilidades;', vulns.map(v=>v.score).join(' '));
