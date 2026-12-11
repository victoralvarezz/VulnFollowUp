"""Genera los wireframes (SVG editables, importables en Figma arrastrando el fichero) con anotaciones WCAG 2.1 AA."""
import os, html
OUT = os.path.join(os.path.dirname(__file__), '..', 'docs', 'di', 'wireframes')
INK, MUTED, LINE, BG, SURF, SOFT, PRIM = '#0F1B2D', '#475467', '#6B7A8D', '#F4F6F9', '#FFFFFF', '#E3E8EF', '#0A6A78'
NOTE = '#B54708'

class S:
    def __init__(s, w, h, title): s.w, s.h, s.t, s.o, s.notes = w, h, title, [], []
    def r(s, x, y, w, h, fill=SURF, stroke=LINE, rx=6, sw=1.2, dash=None):
        d = f' stroke-dasharray="{dash}"' if dash else ''
        s.o.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{rx}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}"{d}/>')
    def t_(s, x, y, txt, size=14, w=400, fill=INK, anchor='start'):
        s.o.append(f'<text x="{x}" y="{y}" font-size="{size}" font-weight="{w}" fill="{fill}" text-anchor="{anchor}">{html.escape(txt)}</text>')
    def line(s, x1, y1, x2, y2, c=SOFT): s.o.append(f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="{c}" stroke-width="1"/>')
    def input(s, x, y, w, label, val='', err=None):
        s.t_(x, y - 6, label, 12, 700, MUTED); s.r(x, y, w, 44, SURF, '#B42318' if err else LINE, 6, 2 if err else 1.2)
        if val: s.t_(x + 12, y + 28, val, 14, 400, INK)
        if err: s.t_(x, y + 64, '⚠ ' + err, 12, 700, '#B42318')
    def btn(s, x, y, w, label, primary=True, h=44):
        s.r(x, y, w, h, PRIM if primary else SURF, PRIM, 6, 2); s.t_(x + w / 2, y + h / 2 + 5, label, 14, 700, '#fff' if primary else PRIM, 'middle')
    def badge(s, x, y, label, fill):
        s.r(x, y, len(label) * 7.2 + 28, 24, fill, 'none', 12); s.t_(x + 12, y + 16, '● ' + label, 12, 700, INK)
    def note(s, n, x, y, text):
        s.o.append(f'<circle cx="{x}" cy="{y}" r="11" fill="{NOTE}"/><text x="{x}" y="{y + 4}" font-size="12" font-weight="700" fill="#fff" text-anchor="middle">{n}</text>')
        s.notes.append((n, text))
    def nav(s, active, h=None):
        h = h or s.h; s.r(0, 0, 236, h, INK, INK, 0); s.t_(24, 42, 'VulnFollowUp', 18, 700, '#fff')
        for i, n in enumerate(['Panel', 'Vulnerabilidades', 'Activos', 'Proveedores TIC']):
            y = 70 + i * 48
            if n == active: s.r(12, y, 212, 40, PRIM, PRIM, 8)
            s.t_(40, y + 26, n, 14, 700 if n == active else 400, '#fff' if n == active else '#DCE6F2')
        s.t_(24, h - 54, 'Analista de seguridad', 13, 700, '#fff'); s.t_(24, h - 34, 'Cerrar sesión', 13, 400, '#DCE6F2')
        s.r(250, 14, 1100, 48, SURF, SOFT, 0); s.t_(272, 44, 'Plataforma de gestión de vulnerabilidades', 13, 400, MUTED); s.r(1296, 20, 36, 36, SURF, LINE, 6); s.t_(1314, 44, '☾', 16, 400, INK, 'middle')
    def save(s, name):
        legend_h = 40 + 26 * len(s.notes); H = s.h + (legend_h if s.notes else 0)
        body = '\n'.join(s.o)
        leg = ''.join(f'<circle cx="26" cy="{s.h + 40 + i * 26}" r="10" fill="{NOTE}"/><text x="26" y="{s.h + 44 + i * 26}" font-size="11" font-weight="700" fill="#fff" text-anchor="middle">{n}</text><text x="46" y="{s.h + 44 + i * 26}" font-size="13" fill="{INK}">{html.escape(t)}</text>' for i, (n, t) in enumerate(s.notes))
        head = f'<text x="20" y="{s.h + 18}" font-size="13" font-weight="700" fill="{MUTED}">Anotaciones de accesibilidad y diseño</text>' if s.notes else ''
        svg = f'<svg xmlns="http://www.w3.org/2000/svg" width="{s.w}" height="{H}" viewBox="0 0 {s.w} {H}" font-family="Atkinson Hyperlegible, Arial, sans-serif"><title>{html.escape(s.t)}</title><rect width="{s.w}" height="{H}" fill="#fff"/><rect width="{s.w}" height="{s.h}" fill="{BG}"/>{body}{head}{leg}</svg>'
        open(os.path.join(OUT, name + '.svg'), 'w', encoding='utf-8').write(svg)

D = (1366, 860)
# W1 Login
s = S(*D, 'W1 · Inicio de sesión'); s.r(0, 0, 683, 860, INK, INK, 0)
s.t_(80, 330, 'VulnFollowUp', 40, 700, '#fff'); s.t_(80, 372, 'Qué se sabe, quién lo corrige y qué', 20, 400, '#DCE6F2'); s.t_(80, 398, 'evidencias hay. Todo en un único lugar.', 20, 400, '#DCE6F2')
s.r(80, 240, 56, 56, PRIM, PRIM, 14); s.t_(80, 640, 'Herramienta defensiva. Solo datos sintéticos.', 13, 400, '#B8C6D8')
s.t_(780, 270, 'Iniciar sesión', 22, 700); s.input(780, 310, 460, 'Usuario'); s.input(780, 400, 460, 'Contraseña', '••••••••'); s.t_(1196, 428, '👁', 16)
s.btn(780, 490, 460, 'Entrar'); s.t_(780, 580, '▸ Cuentas de demostración', 14, 700)
s.note(1, 770, 262, 'Un solo h1 por pantalla («VulnFollowUp»); el formulario tiene su propio h2.'); s.note(2, 770, 318, 'Etiquetas visibles y asociadas (no solo placeholder). autocomplete=username / current-password (WCAG 1.3.5).')
s.note(3, 1262, 428, 'Botón «mostrar contraseña» con aria-pressed y nombre accesible; objetivo táctil ≥ 44×44 px.'); s.note(4, 770, 512, 'Errores con role=alert, texto + icono, junto al campo; nunca solo color (WCAG 3.3.1, 1.4.1).')
s.save('W1-login')
# W2 Panel
s = S(*D, 'W2 · Panel de riesgo'); s.nav('Panel'); s.t_(272, 110, 'Panel de riesgo', 28, 700)
for i, (k, l) in enumerate([('26', 'Vulnerabilidades'), ('20', 'Sin resolver'), ('5', 'Críticas'), ('2', 'Vencidas')]):
    x = 272 + i * 270; s.r(x, 134, 250, 110); s.t_(x + 20, 190, k, 40, 700); s.t_(x + 20, 222, l, 14, 400, MUTED)
s.r(272, 262, 1066, 110); s.t_(292, 292, 'Distribución por severidad', 16, 700)
for i, (w_, c) in enumerate([(200, '#C0392B'), (320, '#D9730D'), (320, '#C79A00'), (180, '#2E9E67')]): s.r(292 + sum([200, 320, 320, 180][:i]) + i * 2, 308, w_, 16, c, 'none', 8)
for i, l in enumerate(['● Crítica 5', '● Alta 9', '● Media 9', '● Baja 3']): s.t_(292 + i * 140, 352, l, 13, 700)
s.r(272, 390, 526, 330); s.t_(292, 420, 'Por severidad', 16, 700); s.r(272 + 540, 390, 526, 330); s.t_(832, 420, 'Por estado', 16, 700)
for i, h_ in enumerate([140, 220, 220, 90, 4]): s.r(312 + i * 90, 690 - h_, 56, h_, SOFT, LINE, 3)
s.o.append('<circle cx="1070" cy="560" r="90" fill="none" stroke="#B8C6D8" stroke-width="40"/>')
s.r(272, 738, 1066, 70); s.t_(292, 770, 'Datos en tabla', 16, 700); s.btn(1170, 748, 150, 'Mostrar tabla', False, 40)
s.note(1, 262, 124, 'Cada KPI es texto real (no imagen); orden de lectura: título → KPIs → distribución → gráficos.'); s.note(2, 262, 280, 'Barra de severidad con etiqueta y recuento al lado: color + texto + posición (WCAG 1.4.1).')
s.note(3, 262, 408, 'Gráficos con role=img y aria-label; los mismos datos están en una tabla alternativa (WCAG 1.1.1).'); s.note(4, 1190, 738, 'Botón de la tabla con aria-expanded/aria-controls.')
s.save('W2-panel')
# W3 Activos
s = S(*D, 'W3 · Activos'); s.nav('Activos'); s.t_(272, 110, 'Activos', 28, 700); s.btn(1160, 84, 176, '+ Nuevo activo'); s.input(272, 150, 360, 'Buscar activo', 'Nombre, tipo o responsable')
s.r(272, 224, 1066, 480); cols = [('Activo ⇅', 292), ('Tipo ⇅', 560), ('Responsable ⇅', 700), ('Entorno ⇅', 860), ('Estado ⇅', 990), ('Proveedor TIC', 1090)]
s.r(272, 224, 1066, 44, SOFT, LINE, 6)
for l, x in cols: s.t_(x, 252, l, 13, 700, MUTED)
for i in range(7):
    y = 268 + i * 56; s.line(272, y + 56, 1338, y + 56)
    for (l, x), v in zip(cols, ['API de pagos', 'API', 'ana.ruiz', 'Producción', '● Activo', 'HostingSur']): s.t_(x, y + 34, v, 14, 700 if x == 292 else 400)
    s.t_(1240, y + 34, 'Editar', 13, 700, PRIM)
s.note(1, 262, 242, 'Cabeceras ordenables son botones con aria-sort; th scope=col y th scope=row en la primera columna.'); s.note(2, 1156, 106, 'Acción visible solo para ADMIN/ANALYST; VIEWER solo consulta.')
s.note(3, 1226, 300, 'Cada «Editar» lleva el nombre del activo en texto oculto para lectores de pantalla.'); s.note(4, 262, 172, 'Contador de resultados en region aria-live=polite.')
s.save('W3-activos')
# W4 Vulnerabilidades
s = S(*D, 'W4 · Vulnerabilidades con filtros'); s.nav('Vulnerabilidades'); s.t_(272, 110, 'Vulnerabilidades', 28, 700); s.btn(1100, 84, 236, '+ Registrar vulnerabilidad')
s.r(272, 132, 1066, 196)
for i, l in enumerate(['Severidad', 'Estado', 'Activo', 'Responsable']): s.input(292 + i * 260, 166, 240, l, 'Todas' if i < 3 else '')
s.input(292, 252, 240, 'Puntuación mínima'); s.input(552, 252, 240, 'Puntuación máxima', '9', 'El mínimo no puede superar al máximo.'); s.btn(810, 252, 160, 'Aplicar filtros'); s.btn(984, 252, 110, 'Limpiar', False)
s.t_(272, 358, '26 vulnerabilidades · página 1 de 3', 13, 400, MUTED); s.r(272, 372, 1066, 420); s.r(272, 372, 1066, 40, SOFT, LINE, 6)
for l, x in [('Identificador', 292), ('Título', 410), ('CVSS', 700), ('Severidad', 780), ('Estado', 900), ('Responsable', 1070), ('', 1230)]: s.t_(x, 398, l, 13, 700, MUTED)
for i in range(5):
    y = 412 + i * 62; s.line(272, y + 62, 1338, y + 62); s.r(272, y, 5, 62, ['#C0392B', '#C0392B', '#D9730D', '#C79A00', '#2E9E67'][i], 'none', 0)
    s.t_(292, y + 36, f'VFU-000{i + 1}', 13, 400, PRIM); s.t_(410, y + 36, 'Inyección en motor de plantillas', 14); s.t_(700, y + 36, ['10.0', '9.8', '8.1', '6.1', '3.5'][i], 15, 700)
    s.badge(780, y + 20, ['Crítica', 'Crítica', 'Alta', 'Media', 'Baja'][i], ['#FDE7E4', '#FDE7E4', '#FDEBD3', '#FFF1C2', '#D5F5E3'][i]); s.t_(900, y + 36, '◐ Pendiente', 14); s.t_(1070, y + 36, 'luis.vega', 14); s.t_(1230, y + 36, '⇄ Estado', 13, 700, PRIM)
s.note(1, 262, 150, 'Filtros agrupados en un form; Enter aplica. Chips de filtros activos debajo (lista semántica).'); s.note(2, 790, 290, 'Validación reactiva del rango: mensaje role=alert vinculado con aria-describedby.')
s.note(3, 880, 432, 'Severidad = color + icono + texto. Estado con icono y borde distinto (no solo color).'); s.note(4, 1218, 432, 'Botón «Estado» solo para ADMIN/ANALYST; abre el modal W5.')
s.save('W4-vulnerabilidades')
# W5 Modal estado
s = S(*D, 'W5 · Modal de cambio de estado y evidencias'); s.nav('Vulnerabilidades'); s.r(236, 0, 1130, 860, '#0F1B2D', 'none', 0); s.o[-1] = s.o[-1].replace('fill="#0F1B2D"', 'fill="#0F1B2D" fill-opacity=".55"')
s.r(433, 150, 500, 560, SURF, LINE, 12); s.t_(463, 196, 'Cambiar estado', 22, 700); s.t_(463, 224, 'VFU-0002 · Inyección en motor de plantillas', 13, 400, MUTED)
s.r(463, 250, 440, 120, SURF, SOFT, 6); s.t_(479, 276, 'Nuevo estado', 13, 700)
for i, l in enumerate(['Resuelta', 'Cerrada']): s.o.append(f'<circle cx="{490}" cy="{306 + i * 36}" r="9" fill="{PRIM if i == 0 else SURF}" stroke="{PRIM}" stroke-width="2"/>'); s.t_(512, 311 + i * 36, l, 15)
s.input(463, 410, 440, 'Evidencia', '', 'Para resolver o cerrar hace falta una evidencia.'); s.r(463, 410, 440, 90, 'none', '#B42318', 6, 2); s.input(463, 548, 440, 'Responsable', 'luis.vega')
s.btn(633, 640, 120, 'Cancelar', False); s.btn(767, 640, 136, 'Guardar cambio')
s.note(1, 423, 160, 'Modal con role=dialog, foco atrapado, Esc cierra y el foco vuelve al botón que lo abrió (WCAG 2.4.3).'); s.note(2, 453, 262, 'Solo se ofrecen las transiciones válidas del ciclo ABIERTA → PENDIENTE → RESUELTA → CERRADA.')
s.note(3, 453, 420, 'Evidencia obligatoria al resolver o cerrar; el error aparece al tocar el campo.'); s.note(4, 943, 660, 'Botones ≥ 44 px; acción principal a la derecha, secundaria a su izquierda.')
s.save('W5-modal-estado')
# W6 Nueva vulnerabilidad
s = S(*D, 'W6 · Registrar vulnerabilidad (formulario)'); s.nav('Vulnerabilidades'); s.r(236, 0, 1130, 860, '#0F1B2D', 'none', 0); s.o[-1] = s.o[-1].replace('fill="#0F1B2D"', 'fill="#0F1B2D" fill-opacity=".55"')
s.r(383, 40, 600, 790, SURF, LINE, 12); s.t_(413, 84, 'Registrar vulnerabilidad', 22, 700)
s.input(413, 122, 270, 'Identificador (CVE o interno)', 'VFU-0027'); s.input(703, 122, 250, 'Fecha de publicación', '10/12/2026'); s.input(413, 204, 540, 'Título', 'Redirección abierta en el portal'); s.input(413, 286, 540, 'Descripción'); s.input(413, 368, 540, 'Activos afectados', 'Portal web de clientes ▾')
s.r(413, 440, 540, 270, SURF, SOFT, 6); s.t_(429, 464, 'Valoración CVSS Base', 14, 700); s.input(429, 500, 240, 'Versión', 'CVSS v3.1 ▾'); s.input(689, 500, 250, 'Puntuación Base (0–10)', '4.3'); s.input(429, 578, 510, 'Vector Base', 'CVSS:4.0/AV:N/AC:L/AT:N/PR:N…'); s.input(429, 654, 240, 'Severidad', 'Alta ▾')
s.t_(689, 676, '⚠ Vector y severidad no coherentes', 12, 700, '#B42318'); s.btn(623, 760, 120, 'Cancelar', False); s.btn(757, 760, 196, 'Registrar')
s.note(1, 373, 130, 'Cada control con etiqueta propia; grupos relacionados en fieldset/legend (WCAG 1.3.1).'); s.note(2, 679, 508, 'Validador de grupo: versión ↔ prefijo del vector ↔ puntuación ↔ severidad (apartado 3 del enunciado).')
s.note(3, 679, 662, 'Se sugiere la severidad según la puntuación (Tabla 2) y se explica el error con texto claro.'); s.note(4, 373, 450, 'Ayuda contextual: calculadora oficial de FIRST; no se pide calcular el vector.')
s.save('W6-nueva-vulnerabilidad')
# W7 Detalle
s = S(*D, 'W7 · Detalle de vulnerabilidad y valoración CVSS'); s.nav('Vulnerabilidades'); s.t_(272, 100, '← Volver al listado', 14, 700, PRIM); s.t_(272, 146, 'Inyección en motor de plantillas del portal', 26, 700); s.btn(1160, 114, 176, 'Cambiar estado')
s.r(272, 176, 520, 250); s.t_(292, 208, 'Valoración CVSS Base', 17, 700); s.r(292, 236, 5, 70, '#C0392B', 'none', 0); s.t_(312, 290, '10.0', 52, 700); s.badge(440, 244, 'Crítica', '#FDE7E4'); s.t_(440, 290, 'Requiere actuación inmediata.', 13, 400, MUTED)
s.r(292, 322, 480, 10, SOFT, 'none', 5); s.r(292, 322, 480, 10, INK, 'none', 5); s.t_(292, 362, 'Versión: CVSS v3.1', 14); s.r(292, 376, 480, 34, SOFT, 'none', 6); s.t_(302, 398, 'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:C/C:H/I:H/A:H', 12)
s.r(812, 176, 526, 250); s.t_(832, 208, 'Gestión', 17, 700)
for i, (k, v) in enumerate([('Estado', '◐ Pendiente de remediación'), ('Responsable', 'luis.vega'), ('Fecha objetivo', '2026-12-15'), ('Evidencia', 'Sin evidencia registrada todavía.')]): s.t_(832, 248 + i * 34, k, 13, 400, MUTED); s.t_(980, 248 + i * 34, v, 14)
s.r(272, 444, 1066, 220); s.t_(292, 476, 'Descripción', 17, 700); s.t_(292, 506, 'Entrada no saneada en plantillas del portal de clientes.', 14); s.t_(292, 548, 'Activos afectados', 15, 700); s.t_(292, 578, '• Servidor de aplicaciones · ana.ruiz', 14); s.t_(292, 604, '• Portal web de clientes · luis.vega', 14)
s.note(1, 262, 176, 'El número se lee como «Puntuación 10.0 sobre 10»; la barra es decorativa (valor repetido en texto).'); s.note(2, 802, 290, 'Vector en tipografía monoespaciada con salto de línea seguro; seleccionable y copiable.')
s.note(3, 1148, 130, 'Un único h1; secciones como h2 con sections etiquetadas (aria-labelledby).'); s.note(4, 262, 464, 'Ancho de línea ≤ 80 caracteres; contraste de texto ≥ 7:1 en la mayoría de pares.')
s.save('W7-detalle-cvss')
# W8 Proveedores
s = S(*D, 'W8 · Proveedores TIC'); s.nav('Proveedores TIC'); s.t_(272, 110, 'Proveedores TIC', 28, 700); s.btn(1160, 84, 176, '+ Nuevo proveedor')
for i, (n, c, f) in enumerate([('HostingSur S.L.', 'Criticidad alta', '#FDEBD3'), ('DatosSegura S.A.', 'Criticidad media', '#FFF1C2'), ('ColasPro Ltd.', 'Criticidad crítica', '#FDE7E4')]):
    x = 272 + i * 360; s.r(x, 140, 340, 280); s.t_(x + 20, 176, n, 17, 700); s.badge(x + 20, 190, c, f); s.t_(x + 20, 244, 'Contrato CT-2025-014', 13); s.t_(x + 20, 268, 'Revisión 2027-03-15', 13); s.t_(x + 20, 292, 'soporte@hostingsur.example', 13, 400, MUTED); s.btn(x + 20, 340, 150, 'Ver informe', False, 40)
s.r(272, 450, 1066, 260, SURF, '#B42318', 8, 2); s.t_(292, 482, 'Informe: HostingSur S.L.', 17, 700); s.r(292, 498, 1026, 44, '#FDE7E4', 'none', 6); s.t_(308, 526, '⚠ Proveedor en riesgo: criticidad alta con vulnerabilidades críticas pendientes.', 14, 700, '#9F1C13')
for i in range(3): s.t_(292, 580 + i * 36, f'VFU-000{i + 1}   Inyección…   10.0   ● Crítica   ◐ Pendiente   2026-12-15', 13)
s.note(1, 262, 150, 'Regla de negocio (SGE): «en riesgo» se anuncia con role=status, texto y icono, no solo con el rojo.'); s.note(2, 262, 460, 'El informe se abre en un modal accesible y lista solo vulnerabilidades pendientes, por CVSS descendente.')
s.note(3, 1152, 106, 'Alta/edición solo ADMIN; ANALYST y VIEWER consultan.'); s.save('W8-proveedores')

M = (390, 844)
# M1 login móvil
s = S(*M, 'M1 · Login móvil'); s.r(0, 0, 390, 844, BG, BG, 0); s.r(24, 150, 48, 48, PRIM, PRIM, 12); s.t_(24, 240, 'VulnFollowUp', 30, 700); s.t_(24, 268, 'Consulta y seguimiento', 15, 400, MUTED)
s.input(24, 320, 342, 'Usuario'); s.input(24, 410, 342, 'Contraseña', '••••••••'); s.btn(24, 500, 342, 'Entrar', True, 52)
s.note(1, 14, 328, 'Campos a ancho completo; teclado con IME «siguiente/hecho»; objetivo táctil ≥ 48 dp.'); s.note(2, 14, 520, 'Texto escalable con el tamaño de fuente del sistema (hasta 200 %).'); s.save('M1-login-movil')
# M2 listado móvil
s = S(*M, 'M2 · Listado móvil con filtros'); s.r(0, 0, 390, 56, SURF, SOFT, 0); s.t_(16, 36, 'Vulnerabilidades', 18, 700); s.t_(300, 36, '⏷  ⎋', 18)
s.r(0, 56, 390, 40, '#DDF1F4', 'none', 0); s.t_(16, 82, '☁ Sin conexión. Mostrando datos guardados (10:42).', 12)
for i in range(4):
    y = 112 + i * 150; s.r(16, y, 358, 134, SURF, SOFT, 12); s.r(16, y, 6, 134, ['#C0392B', '#C0392B', '#D9730D', '#C79A00'][i], 'none', 3)
    s.t_(36, y + 28, f'VFU-000{i + 1}', 13, 700, PRIM); s.t_(330, y + 30, ['10.0', '9.8', '8.1', '6.1'][i], 20, 700, INK, 'end'); s.t_(36, y + 56, 'Inyección en motor de plantillas', 15)
    s.badge(36, y + 70, ['Crítica', 'Crítica', 'Alta', 'Media'][i], ['#FDE7E4', '#FDE7E4', '#FDEBD3', '#FFF1C2'][i]); s.t_(160, y + 88, '◐ Pendiente', 13); s.t_(36, y + 118, 'luis.vega · 2026-12-15', 12, 400, MUTED)
s.note(1, 372, 120, 'Tarjeta entera = un solo objetivo táctil con contentDescription completo para TalkBack.'); s.note(2, 14, 76, 'Banner offline: los datos vienen de Room; se indica la hora de la última sincronización.'); s.note(3, 330, 24, 'Icono de filtros con badge cuando hay filtros activos (descripción «Filtros (activos)»).'); s.save('M2-listado-movil')
# M3 detalle móvil
s = S(*M, 'M3 · Detalle CVSS y cambio de estado'); s.r(0, 0, 390, 56, SURF, SOFT, 0); s.t_(16, 36, '←  VFU-0002', 18, 700)
s.t_(16, 96, 'Inyección en motor de plantillas', 20, 700); s.r(16, 112, 358, 230, SURF, SOFT, 12); s.t_(32, 142, 'Valoración CVSS Base', 15, 700); s.t_(32, 200, '10.0', 52, 700); s.badge(150, 160, 'Crítica', '#FDE7E4'); s.t_(150, 204, 'Actuación inmediata.', 12, 400, MUTED)
s.r(32, 220, 326, 10, SOFT, 'none', 5); s.r(32, 220, 326, 10, INK, 'none', 5); s.t_(32, 256, 'CVSS v3.1', 13); s.r(32, 270, 326, 56, SOFT, 'none', 6); s.t_(40, 292, 'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:C', 11); s.t_(40, 310, '/C:H/I:H/A:H', 11)
s.r(16, 358, 358, 150, SURF, SOFT, 12); s.t_(32, 388, 'Gestión', 15, 700); s.t_(32, 416, 'Estado: ◐ Pendiente de remediación', 13); s.t_(32, 440, 'Responsable: luis.vega', 13); s.t_(32, 464, 'Evidencia: Sin evidencia registrada.', 13)
s.r(0, 772, 390, 72, SURF, SOFT, 0); s.btn(16, 786, 358, 'Cambiar estado', True, 48)
s.note(1, 372, 124, 'Puntuación, severidad y lectura se agrupan en un solo elemento accesible: «Puntuación 10 sobre 10. Crítica».'); s.note(2, 14, 796, 'Acción fija abajo, solo para ANALYST/ADMIN. El diálogo valida la evidencia como en la web.'); s.save('M3-detalle-movil')

# índice navegable (prototipo de recorrido)
files = sorted(f for f in os.listdir(OUT) if f.endswith('.svg'))
idx = '<!doctype html><html lang="es"><meta charset="utf-8"><title>Wireframes VulnFollowUp</title><meta name="viewport" content="width=device-width,initial-scale=1"><style>body{font:16px/1.5 system-ui;margin:0;background:#F4F6F9;color:#0F1B2D}header{padding:24px 32px;background:#0F1B2D;color:#fff}main{max-width:1400px;margin:0 auto;padding:24px}nav{display:flex;flex-wrap:wrap;gap:8px;margin:0 0 20px}nav a{padding:10px 14px;border-radius:6px;background:#fff;border:1px solid #6B7A8D;color:#0F1B2D;text-decoration:none;font-weight:700}nav a:focus-visible{outline:3px solid #0B4DBB}figure{margin:0 0 40px;background:#fff;border:1px solid #D5DCE5;border-radius:10px;overflow:auto}figcaption{padding:12px 16px;font-weight:700}img{max-width:100%;height:auto;display:block}</style><header><h1 style="margin:0">Wireframes · VulnFollowUp</h1><p style="margin:4px 0 0">Baja fidelidad con anotaciones WCAG 2.1 AA. Arrastra cualquier .svg a Figma para editarlo.</p></header><main><nav aria-label="Pantallas">' + ''.join(f'<a href="#{f[:-4]}">{f[:2]}</a>' for f in files) + '</nav>' + ''.join(f'<figure id="{f[:-4]}"><figcaption>{f[:-4]}</figcaption><img src="{f}" alt="Wireframe {f[:-4]} con sus anotaciones de accesibilidad"></figure>' for f in files) + '</main></html>'
open(os.path.join(OUT, 'index.html'), 'w', encoding='utf-8').write(idx)
print(len(files), 'wireframes')
