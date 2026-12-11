"""Utilidades comunes para los PDF del proyecto (reportlab + Atkinson Hyperlegible)."""
import os
from reportlab.lib.pagesizes import A4
from reportlab.lib import colors
from reportlab.lib.units import mm
from reportlab.lib.styles import ParagraphStyle
from reportlab.lib.enums import TA_LEFT
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import BaseDocTemplate, PageTemplate, Frame, Paragraph, Spacer, Table, TableStyle, PageBreak, Image, KeepTogether, Flowable
F = os.path.join(os.path.dirname(__file__), 'fonts')
for n, f in [('Atk', 'AtkR'), ('Atk-B', 'AtkB'), ('Atk-I', 'AtkI'), ('Mono', 'Mono')]: pdfmetrics.registerFont(TTFont(n, f'{F}/{f}.ttf'))
pdfmetrics.registerFontFamily('Atk', normal='Atk', bold='Atk-B', italic='Atk-I', boldItalic='Atk-B')
INK, MUTED, PRIM, SOFT, LINE = colors.HexColor('#0F1B2D'), colors.HexColor('#475467'), colors.HexColor('#0A6A78'), colors.HexColor('#EEF2F6'), colors.HexColor('#D5DCE5')
ST = {
 'h1': ParagraphStyle('h1', fontName='Atk-B', fontSize=20, leading=25, textColor=INK, spaceBefore=6, spaceAfter=10),
 'h2': ParagraphStyle('h2', fontName='Atk-B', fontSize=14, leading=18, textColor=PRIM, spaceBefore=14, spaceAfter=6),
 'h3': ParagraphStyle('h3', fontName='Atk-B', fontSize=11.5, leading=15, textColor=INK, spaceBefore=10, spaceAfter=3),
 'p': ParagraphStyle('p', fontName='Atk', fontSize=10.2, leading=15, textColor=INK, spaceAfter=6, alignment=TA_LEFT),
 'small': ParagraphStyle('small', fontName='Atk', fontSize=8.6, leading=11.5, textColor=MUTED),
 'cell': ParagraphStyle('cell', fontName='Atk', fontSize=9, leading=12, textColor=INK),
 'cellb': ParagraphStyle('cellb', fontName='Atk-B', fontSize=9, leading=12, textColor=colors.white),
 'bul': ParagraphStyle('bul', fontName='Atk', fontSize=10.2, leading=15, textColor=INK, leftIndent=14, bulletIndent=2, spaceAfter=2),
 'code': ParagraphStyle('code', fontName='Mono', fontSize=8.2, leading=11, textColor=INK, backColor=SOFT, borderPadding=6, spaceAfter=8, leftIndent=4),
 'note': ParagraphStyle('note', fontName='Atk', fontSize=9.6, leading=14, textColor=INK, backColor=colors.HexColor('#DDF1F4'), borderPadding=8, spaceBefore=4, spaceAfter=10),
 'warn': ParagraphStyle('warn', fontName='Atk', fontSize=9.6, leading=14, textColor=INK, backColor=colors.HexColor('#FFF1C2'), borderPadding=8, spaceBefore=4, spaceAfter=10),
}
def P(t, s='p'): return Paragraph(t, ST[s])
def H1(t): return Paragraph(t, ST['h1'])
def H2(t): return Paragraph(t, ST['h2'])
def H3(t): return Paragraph(t, ST['h3'])
def B(items): return [Paragraph(i, ST['bul'], bulletText='•') for i in items]
def CODE(t): return Paragraph(t.replace('&', '&amp;').replace('<', '&lt;').replace('\n', '<br/>').replace(' ', '&nbsp;'), ST['code'])
def NOTE(t): return Paragraph(t, ST['note'])
def WARN(t): return Paragraph(t, ST['warn'])
def TBL(rows, widths, header=True, zebra=True, align_right=()):
    data = [[Paragraph(str(c), ST['cellb'] if (header and i == 0) else ST['cell']) if not isinstance(c, Flowable) else c for c in r] for i, r in enumerate(rows)]
    t = Table(data, colWidths=widths, repeatRows=1 if header else 0)
    st = [('VALIGN', (0, 0), (-1, -1), 'TOP'), ('GRID', (0, 0), (-1, -1), .4, LINE), ('TOPPADDING', (0, 0), (-1, -1), 5), ('BOTTOMPADDING', (0, 0), (-1, -1), 5), ('LEFTPADDING', (0, 0), (-1, -1), 6), ('RIGHTPADDING', (0, 0), (-1, -1), 6)]
    if header: st.append(('BACKGROUND', (0, 0), (-1, 0), INK))
    if zebra: st += [('BACKGROUND', (0, i), (-1, i), SOFT) for i in range(1 if header else 0, len(rows), 2)]
    t.setStyle(TableStyle(st)); return t
def IMG(path, width):
    from PIL import Image as PI
    w, h = PI.open(path).size; return Image(path, width=width, height=width * h / w)

def build(path, title, subtitle, story, meta=''):
    def cover(c, d):
        c.saveState(); c.setFillColor(INK); c.rect(0, 0, A4[0], A4[1], stroke=0, fill=1)
        c.setFillColor(PRIM); c.roundRect(25 * mm, A4[1] - 70 * mm, 18 * mm, 18 * mm, 4 * mm, stroke=0, fill=1)
        c.setStrokeColor(colors.white); c.setLineWidth(2); c.line(30 * mm, A4[1] - 61 * mm, 33.5 * mm, A4[1] - 64.5 * mm); c.line(33.5 * mm, A4[1] - 64.5 * mm, 39 * mm, A4[1] - 57.5 * mm)
        c.setFillColor(colors.white); c.setFont('Atk-B', 30); 
        y = A4[1] - 105 * mm
        for line in title.split('\n'): c.drawString(25 * mm, y, line); y -= 12 * mm
        c.setFont('Atk', 14); c.setFillColor(colors.HexColor('#DCE6F2'))
        for line in subtitle.split('\n'): c.drawString(25 * mm, y - 4 * mm, line); y -= 7 * mm
        c.setFont('Atk', 10); c.setFillColor(colors.HexColor('#B8C6D8')); c.drawString(25 * mm, 40 * mm, 'CFGS Desarrollo de Aplicaciones Multiplataforma · 2.º curso · 2026-2027')
        c.drawString(25 * mm, 34 * mm, 'Proyecto intermodular VulnFollowUp · Instituto Nebrija de Formación Profesional'); c.drawString(25 * mm, 28 * mm, meta or 'Equipo: [nombres del equipo]'); c.restoreState()
    def later(c, d):
        c.saveState(); c.setFont('Atk', 8.5); c.setFillColor(MUTED); c.drawString(20 * mm, 12 * mm, 'VulnFollowUp · ' + title.replace('\n', ' ')); c.drawRightString(A4[0] - 20 * mm, 12 * mm, f'Página {d.page}')
        c.setStrokeColor(LINE); c.line(20 * mm, 16 * mm, A4[0] - 20 * mm, 16 * mm); c.restoreState()
    doc = BaseDocTemplate(path, pagesize=A4, leftMargin=20 * mm, rightMargin=20 * mm, topMargin=18 * mm, bottomMargin=22 * mm, title=title.replace('\n', ' '), author='Equipo VulnFollowUp', lang='es')
    fr = Frame(doc.leftMargin, doc.bottomMargin, doc.width, doc.height, id='f')
    doc.addPageTemplates([PageTemplate(id='cover', frames=[fr], onPage=cover, autoNextPageTemplate='body'), PageTemplate(id='body', frames=[fr], onPage=later)])
    doc.build([Spacer(1, 1), PageBreak()] + story)
W = A4[0] - 40 * mm
