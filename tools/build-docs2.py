import json, os, sys
def flat(x):
    o=[]
    for i in x: o.extend(flat(i) if isinstance(i,list) else [i])
    return o
sys.path.insert(0, os.path.dirname(__file__))
from pdfkit import *
R = os.path.join(os.path.dirname(__file__), '..'); D = lambda *p: os.path.join(R, *p)
CAP = D('docs/di/capturas'); mdi = json.load(open(D('docs/sostenibilidad/mediciones-di.json'))); ja = json.load(open(D('docs/sostenibilidad/mediciones-android.json')))

# ───────────── MEMORIA TÉCNICA (decisiones DI y PMDM) ─────────────
S = [H1('1. Introducción y alcance'),
 P('Este documento recoge las decisiones técnicas de los módulos <b>Desarrollo de Interfaces (DI)</b> y <b>Programación Multimedia y de Dispositivos Móviles (PMDM)</b> del proyecto intermodular VulnFollowUp. Cubre: wireframes y guía de estilo accesibles, el cliente web Ionic + Angular (login, layout, activos, vulnerabilidades, modal de estado, panel, proveedores TIC), la app Android con Room, y la medición de sostenibilidad. <b>El backend Java REST queda fuera de este entregable</b>: el cliente web funciona contra una API simulada en el navegador que replica el contrato del apartado 8 del enunciado, y el Dockerfile permite apuntarlo a un backend real con una sola variable.'),
 H2('Qué está verificado y qué no'),
 TBL([['Elemento', 'Estado', 'Cómo se comprobó'],
  ['Cliente web (compilación, flujos)', 'Verificado', 'ng build (desarrollo, demo, baseline) y recorrido automatizado con Chromium headless'],
  ['Accesibilidad web', 'Verificado (automática)', 'axe-core (WCAG 2.0/2.1 A y AA): 0 violaciones en 9 pantallas/estados × 2 temas + móvil. No sustituye a una prueba manual con lector de pantalla'],
  ['Lógica de caché Android', 'Verificado en JVM', 'El VulnRepository real se compila con kotlinc y se ejecuta contra fuentes falsas'],
  ['App Android completa (Compose, Room, Retrofit)', '<b>Sin compilar con Gradle</b>', 'No había Android SDK en el entorno. Hay que abrir el proyecto en Android Studio y ejecutarlo; pueden aparecer ajustes menores de versiones'],
  ['Imagen Docker', '<b>No construida</b>', 'No había Docker en el entorno; el Dockerfile está escrito siguiendo prácticas estándar y debe probarse con docker build'],
  ['Wireframes en Figma', 'SVG importables', 'No se puede operar Figma desde aquí; los SVG se arrastran al lienzo de Figma y quedan como capas editables'],
  ['Puntuaciones CVSS 4.0 de los datos de prueba', 'A verificar', 'Se fijaron a mano (9,3 y 8,7); contrastarlas con la calculadora oficial de FIRST']], [W * .30, W * .20, W * .50])]
S += [H1('2. Decisiones de Desarrollo de Interfaces (DI)'),
 H2('2.1 Wireframes y proceso de diseño'),
 P('Se diseñaron 11 wireframes de media fidelidad (8 de escritorio y 3 móviles) con anotaciones numeradas que indican el criterio WCAG que cumple cada elemento. Se priorizaron los tres flujos de mayor valor para un analista: <i>filtrar el listado › abrir detalle › cambiar estado con evidencia</i>. Los wireframes viven en <font name="Mono">docs/di/wireframes/</font> (abrir index.html) y se importan a Figma arrastrándolos al lienzo.'),
 H2('2.2 Framework: Ionic 8 + Angular 19'),
 TBL([['Decisión', 'Alternativas', 'Motivo'],
  ['Ionic + Angular standalone', 'React, Vue, Angular Material', 'Es lo que pide el enunciado; Ionic aporta componentes accesibles y la misma base sirve para web y móvil'],
  ['Signals y componentes standalone', 'NgModules + RxJS en todas partes', 'Menos código y estado más predecible; RxJS solo en HTTP'],
  ['Rutas con carga diferida', 'Todo en el paquete inicial', 'Menor peso inicial (-17 % bytes en la primera carga, ver informe)'],
  ['Formularios reactivos con validadores propios', 'Template-driven', 'Validación de coherencia CVSS testeable y reutilizable'],
  ['Chart.js con registro selectivo', 'Registro completo, ngx-charts', 'Solo se incluyen los tipos usados; menos JavaScript'],
  ['Fuentes autoalojadas (@fontsource)', 'Google Fonts', 'Sin terceros (privacidad, rendimiento, CSP estricta)']], [W * .30, W * .26, W * .44]),
 H2('2.3 Validaciones reactivas'),
 P('Los formularios de activos, vulnerabilidades y cambio de estado usan <font name="Mono">FormGroup</font> con validadores síncronos. El más relevante es el <b>validador de coherencia CVSS</b>, que cruza versión, prefijo del vector (<font name="Mono">CVSS:3.1/</font> o <font name="Mono">CVSS:4.0/</font>), estructura de métricas, puntuación Base y severidad según la Tabla 2 del enunciado. Cada error se muestra bajo el campo con texto, icono y <font name="Mono">role="alert"</font>, y el primer campo inválido recibe el foco al enviar.'),
 TBL([['Campo', 'Reglas'], ['Usuario / contraseña', 'Obligatorios; autocomplete; error genérico si las credenciales no valen (no revela cuál falla)'], ['Activo', 'Nombre obligatorio (3–80), tipo, criticidad, propietario, proveedor TIC opcional'], ['Vulnerabilidad', 'Título, activo, versión CVSS, vector con formato válido, puntuación 0–10 con un decimal, severidad coherente, fecha objetivo no pasada'], ['Cambio de estado', 'Solo transiciones permitidas por el ciclo ABIERTA › PENDIENTE › RESUELTA › CERRADA; evidencia obligatoria desde 10 caracteres al resolver']], [W * .26, W * .74]),
 H2('2.4 Accesibilidad como requisito de diseño'),
 P('La accesibilidad no se añadió al final: condiciona los tokens (contrastes calculados), los componentes (foco visible, objetivos de 44 px) y la semántica (landmarks, tablas con cabeceras, <font name="Mono">aria-live</font>). La severidad nunca se comunica solo con color. Se verificó con axe-core en todas las pantallas en claro y oscuro: <b>0 violaciones</b>. Límite: la herramienta automática detecta aproximadamente un tercio de los problemas posibles; falta una pasada manual con teclado y lector de pantalla (NVDA/TalkBack), recomendada antes de la defensa.'),
 IMG(f'{CAP}/06-vulnerabilidades-claro.png', W), Spacer(1, 6), IMG(f'{CAP}/07-cambio-estado-claro.png', W),
 H2('2.5 Seguridad del cliente'),
 B(['El token de sesión se guarda en <font name="Mono">sessionStorage</font> (se borra al cerrar la pestaña) y un interceptor lo añade a cada petición; un 401 limpia la sesión y devuelve al login.', 'Guards de ruta por rol: VIEWER no ve acciones de escritura; ADMIN y ANALYST sí. <b>El servidor debe volver a comprobarlo</b>: el cliente solo oculta.', 'Nginx añade cabeceras de seguridad (CSP, X-Content-Type-Options, X-Frame-Options, Referrer-Policy). Angular escapa las plantillas por defecto; no se usa innerHTML.', 'Todos los datos son sintéticos. Las credenciales de demostración (admin, analyst, viewer) solo existen en la API simulada y no son secretos reales.']),
 H2('2.6 Despliegue con Docker + Nginx'),
 P('El <font name="Mono">Dockerfile</font> es multietapa: compila con <font name="Mono">node:22-alpine</font> y sirve con <font name="Mono">nginxinc/nginx-unprivileged</font> (usuario sin privilegios, puerto 8080). Incluye compresión gzip, caché de un año para ficheros con hash y sin caché para index.html, fallback a index.html para el enrutado del SPA, cabeceras de seguridad, <i>healthcheck</i> y proxy de <font name="Mono">/api/</font> al backend mediante la variable <font name="Mono">BACKEND_URL</font> (plantilla de Nginx). <b>No se ha construido la imagen en este entorno.</b>')]

S += [H1('3. Decisiones de PMDM (Android)'),
 H2('3.1 Arquitectura'),
 TBL([['Capa', 'Tecnología', 'Responsabilidad'], ['UI', 'Jetpack Compose + Material 3, Navigation Compose', 'Pantallas sin lógica de negocio; estado inmutable observado'], ['Presentación', 'ViewModel + StateFlow', 'Filtros, estados de carga/error, orden de las acciones'], ['Dominio', 'Kotlin puro (Domain.kt)', 'Modelos, severidad CVSS, transiciones de estado'], ['Datos', 'Repository + Retrofit/OkHttp + Room + DataStore', 'Única fuente de verdad en Room; sesión en DataStore'], ['Inyección', 'Manual (AppContainer)', 'Sin Hilt: el grafo es pequeño y se evita un procesador de anotaciones']], [W * .16, W * .38, W * .46]),
 P('<b>Compose frente a XML/Views:</b> menos código, accesibilidad por semántica declarativa y coherencia con los tokens de la web. <b>DI manual frente a Hilt:</b> para ~6 dependencias la complejidad extra de Hilt no compensa; migrar sería directo. <b>kotlinx-serialization frente a Gson/Moshi:</b> seguridad de tipos en Kotlin y sin reflexión.'),
 H2('3.2 Funcionalidad entregada'),
 B(['<b>Login</b> con validación, errores accesibles y sesión persistente (DataStore).', '<b>Listado</b> con búsqueda y filtros por severidad, estado y activo; tarjetas con franja de severidad, icono y texto.', '<b>Detalle CVSS</b>: vector desglosado métrica a métrica, puntuación, versión, referencias y evidencias.', '<b>Cambio de estado</b> solo visible para ANALYST y ADMIN; exige evidencia; el servidor valida de nuevo (403/422 con mensajes claros).', '<b>Modo sin conexión</b>: se muestra lo último guardado con un aviso y la fecha de la última sincronización.']),
 H2('3.3 Caché local con Room'),
 P('El patrón es <i>single source of truth</i>: la UI observa siempre Room (<font name="Mono">Flow</font>) y la red solo la actualiza. La política de refresco es: (1) caducidad de 60 s por consulta, (2) si el listado completo ya está en Room los filtros se resuelven localmente, (3) detalle cacheado y reutilizado, (4) en caso de <font name="Mono">IOException</font> se mantienen los datos guardados y se avisa. El cambio de estado <b>no</b> se encola offline: se informa de que necesita red, para no crear conflictos de concurrencia con el control de versiones del servidor (apartado de concurrencia del enunciado).'),
 TBL([['Medición (simulación JVM del repositorio real)', 'Sin caché', 'Con Room', 'Ahorro'], ['Peticiones de red', ja['base']['requests'], ja['cached']['requests'], f'{100*(ja["base"]["requests"]-ja["cached"]["requests"])/ja["base"]["requests"]:.0f} %'], ['Elementos transferidos', ja['base']['items'], ja['cached']['items'], f'{100*(ja["base"]["items"]-ja["cached"]["items"])/ja["base"]["items"]:.0f} %']], [W * .46, W * .18, W * .18, W * .18]),
 WARN('Es una simulación de la lógica, no una medición en dispositivo ni de batería. Repetir en emulador con el guion de pruebas incluido.'),
 H2('3.4 Accesibilidad móvil'),
 B(['Objetivos táctiles de 48 dp; cada tarjeta es un único objetivo con descripción completa para TalkBack ("Crítica, 9,8, CVE…, estado Abierta").', 'Selector de estado como grupo de radio con <font name="Mono">Role.RadioButton</font>.', 'Colores con los mismos contrastes verificados que la web; tema oscuro automático (<font name="Mono">isSystemInDarkTheme</font>).', 'Texto escalable (sp) y sin truncados que oculten la severidad.']),
 H2('3.5 Seguridad Android'),
 B(['Tráfico en claro solo hacia 10.0.2.2 (emulador) mediante <font name="Mono">network_security_config.xml</font>; el resto exige HTTPS.', 'Sin claves ni credenciales en el repositorio; <font name="Mono">BACKEND_URL</font> es un <font name="Mono">buildConfigField</font> configurable.', 'Reglas R8/ProGuard para el modo release; <font name="Mono">allowBackup</font> desactivado para no copiar la caché a la nube.'])]

S += [H1('4. Sostenibilidad: resumen'), P('El detalle y las limitaciones están en el <i>Informe de sostenibilidad</i>. Resumen:'),
 TBL([['Medida', 'Resultado'], ['Room + TTL + filtros locales (Android, simulación)', f'-{100*(ja["base"]["requests"]-ja["cached"]["requests"])/ja["base"]["requests"]:.0f} % peticiones'], ['Carga diferida (web, primera carga)', f'-{100*(mdi["firstLoad"]["baseline"]["totalBytes"]-mdi["firstLoad"]["optimized"]["totalBytes"])/mdi["firstLoad"]["baseline"]["totalBytes"]:.0f} % bytes (+{mdi["firstLoad"]["optimized"]["requests"]-mdi["firstLoad"]["baseline"]["requests"]} peticiones)'], ['Caché HTTP de catálogos (web, sesión tipo)', f'-{100*(mdi["session"]["noCache"]["network"]-mdi["session"]["withCache"]["network"])/mdi["session"]["noCache"]["network"]:.0f} % llamadas a la API'], ['Paginación (500 registros vs. página de 25)', '-95 % bytes sin comprimir'], ['Modo oscuro (indicador de luminancia)', '~ -96 % luminancia media; no es una medición de batería']], [W * .60, W * .40])]
S = [x if not isinstance(x, str) else x for x in S]
S += [H1('5. Alternativas descartadas y trabajo futuro'),
 B(['<b>Cola de cambios offline en Android:</b> descartada por el riesgo de conflictos con la concurrencia optimista; mejora futura con resolución de conflictos.', '<b>Paginación infinita con Paging 3 + RemoteMediator:</b> más robusta para miles de registros; se mantuvo la paginación simple por claridad.', '<b>Pruebas de interfaz (Compose UI test, Playwright):</b> pendiente; hoy hay pruebas de lógica y un recorrido E2E con axe.', '<b>Backend real:</b> sustituir la API simulada por el servicio Java; el contrato ya está implementado en el cliente.', '<b>Informes PDF/gráficos obligatorios</b> (apartado 15 del enunciado): fuera de este alcance.']),
 H1('6. Reflexión y autoevaluación'),
 P('Lo que mejor funcionó fue fijar los contratos pronto (tokens de diseño, modelos y API) y usarlos en web y móvil, lo que redujo discrepancias. Lo más difícil fue mantener la accesibilidad en componentes de terceros (modales, tablas ordenables) y diseñar una política de caché que ahorre peticiones sin mostrar datos obsoletos. Si repitiera el trabajo, probaría antes con lector de pantalla real y automatizaría la compilación de Android en integración continua.'),
 TBL([['Criterio', 'Autoevaluación', 'Evidencia'], ['Accesibilidad WCAG 2.1 AA', 'Alta (pendiente prueba manual)', 'Guía de estilo, axe 0 violaciones'], ['Calidad del cliente web', 'Alta', 'Recorrido E2E sin errores de consola'], ['App Android', 'Media-alta: código completo, sin compilar con Gradle', 'Código + prueba de lógica en JVM'], ['Sostenibilidad', 'Alta, con límites declarados', 'Scripts reproducibles en tools/'], ['Backend / informes', 'No abordado', 'Fuera del alcance solicitado']], [W * .30, W * .36, W * .34])]
build(D('docs/memoria/Memoria_tecnica_DI_PMDM.pdf'), 'Memoria técnica\nDI y PMDM', 'Decisiones de diseño, desarrollo móvil y sostenibilidad\nVulnFollowUp', flat(S))

# ───────────── IPE II ─────────────
def box(title, items): return [H3(title)] + B(items)
LC = TBL([
 ['PROBLEMA', 'SOLUCIÓN', 'PROPUESTA DE VALOR', 'VENTAJA COMPETITIVA', 'SEGMENTOS DE CLIENTE'],
 ['Cientos de vulnerabilidades sin priorizar.<br/>Seguimiento en hojas de cálculo sin trazabilidad.<br/>Presión regulatoria (DORA, NIS2) sobre proveedores TIC.', 'Panel de priorización por CVSS y criticidad del activo.<br/>Ciclo de remediación con evidencias.<br/>Registro de proveedores TIC.<br/>App móvil con modo offline.', 'De "lista infinita de CVE" a "qué corrijo hoy, quién y con qué evidencia", con trazabilidad lista para auditar y a un coste de pyme.', 'Accesibilidad WCAG 2.1 AA de serie.<br/>Enfoque en seguimiento y evidencias, no en escaneo.<br/>Datos en la UE.<br/>Implantación en horas.', 'Pymes y consultoras de ciberseguridad, MSSP pequeños, equipos IT de entidades financieras y sanitarias pequeñas sujetas a DORA/NIS2.'],
 ['MÉTRICAS CLAVE', '', 'CANALES', '', 'ADOPTANTES TEMPRANOS'],
 ['Vulnerabilidades críticas cerradas en plazo.<br/>Tiempo medio de remediación.<br/>Organizaciones activas/mes.<br/>Conversión de prueba gratuita.', '', 'Consultoras (partners).<br/>Contenido técnico y comunidad.<br/>Demostración de 14 días.<br/>Eventos de ciberseguridad locales.', '', 'Responsables de seguridad (CISO/RSI) de pymes reguladas y consultoras que hoy usan Excel.'],
 ['ESTRUCTURA DE COSTES', '', 'FUENTES DE INGRESOS', '', ''],
 ['Desarrollo y mantenimiento.<br/>Infraestructura cloud.<br/>Soporte y alta de clientes.<br/>Marketing y partners.', '', 'Suscripción mensual por organización (tramos por nº de activos).<br/>Plan consultora multi-cliente.<br/>Servicios de implantación (puntuales).', '', '']],
 [W * .2] * 5)
LCS = ParagraphStyle('lc', parent=ST['p'], fontSize=8, leading=10.5)
def lc_cell(t): return Paragraph(t, LCS)
rows = []
for r in [
 ['<b>PROBLEMA</b>', '<b>SOLUCIÓN</b>', '<b>PROPUESTA DE VALOR</b>', '<b>VENTAJA COMPETITIVA</b>', '<b>SEGMENTOS</b>'],
 ['• Cientos de vulnerabilidades sin priorizar<br/>• Seguimiento en hojas de cálculo, sin trazabilidad<br/>• Presión regulatoria (DORA, NIS2) sobre proveedores TIC<br/><br/><i>Alternativas actuales:</i> Excel, herramientas de escáner, tickets sueltos', '• Priorización por CVSS y criticidad del activo<br/>• Ciclo de remediación con evidencias<br/>• Registro de proveedores TIC<br/>• App móvil con modo offline', '<b>De "lista infinita de CVE" a "qué corrijo hoy, quién y con qué evidencia"</b>, con trazabilidad lista para auditar y a un coste asumible para una pyme.<br/><br/><i>Concepto de alto nivel:</i> "el seguimiento de vulnerabilidades que sí se puede auditar".', '• Accesibilidad WCAG 2.1 AA de serie<br/>• Centrado en seguimiento y evidencias, no en escanear<br/>• Datos alojados en la UE<br/>• Puesta en marcha en horas', '• Pymes y consultoras de ciberseguridad<br/>• MSSP pequeños<br/>• Equipos IT de entidades reguladas (DORA/NIS2)<br/><br/><b>Adoptantes tempranos:</b> responsables de seguridad que hoy usan Excel.'],
 ['<b>MÉTRICAS CLAVE</b>', '', '<b>CANALES</b>', '', ''],
 ['• Críticas cerradas dentro de plazo<br/>• Tiempo medio de remediación<br/>• Organizaciones activas al mes<br/>• Conversión de la prueba gratuita', '', '• Consultoras como partners<br/>• Contenido técnico y comunidad<br/>• Demo de 14 días<br/>• Eventos locales de ciberseguridad', '', ''],
 ['<b>ESTRUCTURA DE COSTES</b>', '', '', '<b>FUENTES DE INGRESOS</b>', ''],
 ['• Desarrollo y mantenimiento<br/>• Infraestructura cloud<br/>• Soporte y alta de clientes<br/>• Marketing y partners', '', '', '• Suscripción mensual por organización (tramos por nº de activos)<br/>• Plan consultora multi-cliente<br/>• Implantación (servicio puntual)', '']]:
    rows.append([lc_cell(c) for c in r])
from reportlab.platypus import Table, TableStyle
from reportlab.lib import colors as C
t = Table(rows, colWidths=[W / 5] * 5)
t.setStyle(TableStyle([('GRID', (0, 0), (-1, -1), .6, LINE), ('VALIGN', (0, 0), (-1, -1), 'TOP'), ('BACKGROUND', (0, 0), (-1, 0), C.HexColor('#EEF2F6')), ('BACKGROUND', (0, 2), (-1, 2), C.HexColor('#EEF2F6')), ('BACKGROUND', (0, 4), (-1, 4), C.HexColor('#EEF2F6')),
 ('SPAN', (0, 2), (1, 2)), ('SPAN', (2, 2), (4, 2)), ('SPAN', (0, 3), (1, 3)), ('SPAN', (2, 3), (4, 3)), ('SPAN', (0, 4), (2, 4)), ('SPAN', (3, 4), (4, 4)), ('SPAN', (0, 5), (2, 5)), ('SPAN', (3, 5), (4, 5)),
 ('LEFTPADDING', (0, 0), (-1, -1), 5), ('RIGHTPADDING', (0, 0), (-1, -1), 5), ('TOPPADDING', (0, 0), (-1, -1), 5), ('BOTTOMPADDING', (0, 0), (-1, -1), 5)]))
S = [H1('1. Idea de negocio'), P('<b>VulnFollowUp</b> es una plataforma SaaS que ayuda a organizaciones pequeñas y medianas a <b>priorizar, asignar y cerrar con evidencias</b> las vulnerabilidades de sus activos, y a mantener el registro de sus proveedores TIC exigido por DORA. No sustituye a los escáneres: importa sus resultados y se encarga del seguimiento.'),
 WARN('Documento académico. Los datos de mercado y precios se dejan <b>sin cifras</b> a propósito: hay que completarlos con fuentes oficiales citadas (INE, INCIBE, ENISA, webs de los competidores) antes de la defensa. No se han inventado cifras.'),
 H1('2. Lean Canvas'), t,
 H1('3. Análisis DAFO'),
 TBL([['FORTALEZAS (internas)', 'DEBILIDADES (internas)'],
  [Paragraph('• Producto centrado en un problema concreto y regulado<br/>• Accesibilidad WCAG 2.1 AA y diseño cuidado<br/>• Web y app móvil con modo offline<br/>• Arquitectura ligera y despliegue con Docker<br/>• Equipo con formación completa del ciclo (DAM)', ST['p']), Paragraph('• Equipo pequeño y sin marca conocida<br/>• Sin certificaciones de seguridad (p. ej. ISO 27001) al inicio<br/>• Menos integraciones que los grandes fabricantes<br/>• Recursos limitados de soporte y marketing<br/>• Dependencia de pocas personas clave', ST['p'])],
  ['OPORTUNIDADES (externas)', 'AMENAZAS (externas)'],
  [Paragraph('• Entrada en aplicación de DORA y NIS2: demanda de trazabilidad<br/>• Pymes sin presupuesto para suites empresariales<br/>• Consultoras que buscan una herramienta multi-cliente<br/>• Crecimiento del interés por la ciberseguridad y la accesibilidad<br/>• Ayudas a la digitalización de pymes', ST['p']), Paragraph('• Grandes fabricantes que bajan precios o añaden funciones<br/>• Alternativas de código abierto gratuitas<br/>• Desconfianza al subir datos sensibles a un proveedor nuevo<br/>• Cambios normativos y de las fuentes de datos CVSS/NVD<br/>• Riesgo reputacional ante un incidente propio', ST['p'])]], [W * .5, W * .5]),
 H3('Estrategias derivadas (DAFO cruzado)'), 
 B(['<b>FO:</b> usar la accesibilidad y el enfoque en cumplimiento DORA como mensaje en consultoras y entidades reguladas pequeñas.', '<b>DO:</b> cerrar acuerdos con 2–3 consultoras partner para ganar credibilidad y canal antes de certificarnos.', '<b>FA:</b> diferenciarnos de lo gratuito con soporte en español, trazabilidad auditable y simplicidad.', '<b>DA:</b> publicar prácticas de seguridad y alojar en la UE para reducir la desconfianza; planificar la certificación a medio plazo.']),
 H1('4. Análisis de la competencia'),
 P('Se comparan cuatro alternativas representativas. La valoración es <b>cualitativa</b> y debe contrastarse con las webs oficiales de cada producto (se desaconseja citar precios sin fuente).'),
 TBL([['Competidor', 'Tipo', 'Punto fuerte', 'Punto débil frente a VulnFollowUp'],
  ['Tenable (Nessus / Vulnerability Management)', 'Suite comercial de escaneo y gestión', 'Cobertura y reputación; escáner líder', 'Coste y complejidad para una pyme; el seguimiento de evidencias no es su foco'],
  ['Qualys VMDR', 'Suite comercial cloud', 'Plataforma completa y escalable', 'Orientada a gran empresa; curva de aprendizaje alta'],
  ['Rapid7 InsightVM', 'Suite comercial', 'Priorización por riesgo e integraciones', 'Precio y alcance superiores a lo que necesita una pyme'],
  ['DefectDojo', 'Código abierto / versión comercial', 'Gratuito, muy flexible, buenas integraciones', 'Requiere montar y mantener la infraestructura; sin módulo de proveedores TIC/DORA ni app móvil propia'],
  ['Excel + tickets (alternativa actual)', 'Sustituto informal', 'Coste cero, conocido por todos', 'Sin trazabilidad, sin alertas, errores y versiones cruzadas']], [W * .22, W * .20, W * .26, W * .32]),
 H3('Posicionamiento'),
 P('VulnFollowUp compite en el hueco entre "Excel" y "suite empresarial": <b>más rigor y trazabilidad que una hoja de cálculo, mucha menos complejidad y coste que una suite</b>, con el módulo de proveedores TIC y la app móvil como diferenciales.'),
 H1('5. Validación y siguientes pasos'),
 B(['Entrevistar a 10 responsables de seguridad de pymes y consultoras para validar el problema y la disposición a pagar.', 'Publicar un prototipo (el cliente web con datos de demostración) y medir interés real.', 'Completar este documento con datos de mercado citados y un plan económico-financiero básico (forma jurídica, inversión inicial, previsión de ingresos y costes a 3 años).', 'Preparar el discurso de defensa (<i>elevator pitch</i> de 60 s): problema › solución › por qué ahora › cómo ganamos dinero.']),
 H1('6. Defensa en inglés (ampliación)'),
 P('Esquema sugerido para la exposición de 3 minutos (revisar con el profesor de inglés): <i>"Security teams drown in vulnerabilities. VulnFollowUp turns that list into a clear plan: what to fix first, who owns it, and the evidence that it was fixed. Built for small teams under DORA, with a web app and an offline-ready mobile app."</i>')]
build(D('docs/ipe/IPE_II_Lean_Canvas_DAFO_Competencia.pdf'), 'IPE II\nLean Canvas, DAFO\ny competencia', 'Plan de negocio de VulnFollowUp\nEmpresa e Iniciativa Emprendedora II', flat(S))
print('ok')
