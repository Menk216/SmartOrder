import os
import re
from xml.sax.saxutils import escape as xml_escape
import docx
from docx.shared import Inches, Pt, RGBColor, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_ALIGN_VERTICAL
from docx.oxml import parse_xml, OxmlElement
from docx.oxml.ns import nsdecls, qn

FONT_NAME = "Times New Roman"
COLOR_BLACK = RGBColor(0, 0, 0)
HEX_BLACK = "000000"
HEX_WHITE = "FFFFFF"
HEX_HEADER_BG = "F2F2F2"

_bookmark_counter = 100

def get_next_bookmark_id():
    global _bookmark_counter
    _bookmark_counter += 1
    return str(_bookmark_counter)

def add_bookmark_to_paragraph(p, bookmark_name):
    bm_id = get_next_bookmark_id()
    bm_start = parse_xml(f'<w:bookmarkStart {nsdecls("w")} w:id="{bm_id}" w:name="{bookmark_name}"/>')
    bm_end = parse_xml(f'<w:bookmarkEnd {nsdecls("w")} w:id="{bm_id}"/>')
    p._p.insert(0, bm_start)
    p._p.append(bm_end)

def set_cell_margins(cell, top=120, bottom=120, left=150, right=150):
    tcPr = cell._tc.get_or_add_tcPr()
    tcMar = parse_xml(
        f'<w:tcMar {nsdecls("w")}>'
        f'<w:top w:w="{top}" w:type="dxa"/>'
        f'<w:bottom w:w="{bottom}" w:type="dxa"/>'
        f'<w:left w:w="{left}" w:type="dxa"/>'
        f'<w:right w:w="{right}" w:type="dxa"/>'
        f'</w:tcMar>'
    )
    tcPr.append(tcMar)

def set_academic_table_borders(table, color="000000", sz="4"):
    tblPr = table._tbl.tblPr
    borders = parse_xml(
        f'<w:tblBorders {nsdecls("w")}>'
        f'<w:top w:val="single" w:sz="{sz}" w:space="0" w:color="{color}"/>'
        f'<w:bottom w:val="single" w:sz="{sz}" w:space="0" w:color="{color}"/>'
        f'<w:left w:val="single" w:sz="{sz}" w:space="0" w:color="{color}"/>'
        f'<w:right w:val="single" w:sz="{sz}" w:space="0" w:color="{color}"/>'
        f'<w:insideH w:val="single" w:sz="{sz}" w:space="0" w:color="{color}"/>'
        f'<w:insideV w:val="single" w:sz="{sz}" w:space="0" w:color="{color}"/>'
        f'</w:tblBorders>'
    )
    tblPr.append(borders)

def soften_long_tokens(text):
    """Cho phép xuống dòng tại các dấu phân cách và ranh giới từ trong định danh hoặc URL dài."""
    if not text:
        return text

    def _split_token(match):
        token = match.group(0)
        parts = re.sub(
            r'(https?://)|(?<=[A-Za-z0-9])([/_.-])(?=[A-Za-z0-9])',
            lambda m: (m.group(1) or m.group(2)) + '\u200b',
            token,
        )
        chunks = parts.split('\u200b')
        out_chunks = []
        for chunk in chunks:
            if len(chunk) >= 14:
                sub = []
                last_cut = 0
                for i in range(1, len(chunk)):
                    is_camel = chunk[i].isupper() and chunk[i - 1].islower()
                    if is_camel and (i - last_cut) >= 6 and (len(chunk) - i) >= 4:
                        sub.append(chunk[last_cut:i])
                        last_cut = i
                sub.append(chunk[last_cut:])
                out_chunks.append('\u200b'.join(sub))
            else:
                out_chunks.append(chunk)
        result = '\u200b'.join(out_chunks).strip('\u200b')
        result = re.sub(r'\u200b+([),.;:!?]+)$', r'\1', result)
        return result

    return re.sub(r'\S{10,}', _split_token, text)

def add_heading_1(doc, text, bookmark_id=None):
    p = doc.add_paragraph()
    p.style = doc.styles['Heading 1']
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(14)
    p.paragraph_format.space_after = Pt(6)
    p.paragraph_format.line_spacing = 1.35
    p.paragraph_format.keep_with_next = True
    if bookmark_id:
        add_bookmark_to_paragraph(p, bookmark_id)
    r = p.add_run(text.upper())
    r.font.name = FONT_NAME
    r.font.size = Pt(15)
    r.bold = True
    r.font.color.rgb = COLOR_BLACK
    return p

def add_heading_2(doc, text, bookmark_id=None):
    p = doc.add_paragraph()
    p.style = doc.styles['Heading 2']
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    p.paragraph_format.space_before = Pt(11)
    p.paragraph_format.space_after = Pt(5)
    p.paragraph_format.line_spacing = 1.35
    p.paragraph_format.keep_with_next = True
    if bookmark_id:
        add_bookmark_to_paragraph(p, bookmark_id)
    r = p.add_run(text)
    r.font.name = FONT_NAME
    r.font.size = Pt(13.5)
    r.bold = True
    r.font.color.rgb = COLOR_BLACK
    return p

def add_heading_3(doc, text, bookmark_id=None):
    p = doc.add_paragraph()
    p.style = doc.styles['Heading 3']
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    p.paragraph_format.space_before = Pt(8)
    p.paragraph_format.space_after = Pt(4)
    p.paragraph_format.line_spacing = 1.35
    p.paragraph_format.keep_with_next = True
    if bookmark_id:
        add_bookmark_to_paragraph(p, bookmark_id)
    r = p.add_run(text)
    r.font.name = FONT_NAME
    r.font.size = Pt(13)
    r.bold = True
    r.font.color.rgb = COLOR_BLACK
    return p

def add_body_p(doc, text, bold_prefix=None, space_after=6):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(space_after)
    p.paragraph_format.line_spacing = 1.35
    if bold_prefix:
        r_pre = p.add_run(soften_long_tokens(bold_prefix))
        r_pre.font.name = FONT_NAME
        r_pre.font.size = Pt(13)
        r_pre.bold = True
        r_pre.font.color.rgb = COLOR_BLACK
    r = p.add_run(soften_long_tokens(text))
    r.font.name = FONT_NAME
    r.font.size = Pt(13)
    r.font.color.rgb = COLOR_BLACK
    return p

def add_bullet_p(doc, text, bold_prefix=None, indent_cm=0.8):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    p.paragraph_format.left_indent = Cm(indent_cm)
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(4)
    p.paragraph_format.line_spacing = 1.3
    r_dash = p.add_run("- ")
    r_dash.font.name = FONT_NAME
    r_dash.font.size = Pt(13)
    r_dash.bold = True
    r_dash.font.color.rgb = COLOR_BLACK
    if bold_prefix:
        r_pre = p.add_run(soften_long_tokens(bold_prefix))
        r_pre.font.name = FONT_NAME
        r_pre.font.size = Pt(13)
        r_pre.bold = True
        r_pre.font.color.rgb = COLOR_BLACK
    r = p.add_run(soften_long_tokens(text))
    r.font.name = FONT_NAME
    r.font.size = Pt(13)
    r.font.color.rgb = COLOR_BLACK
    return p

def add_caption_table(doc, text):
    """
    Tạo Caption Bảng kèm mã trường SEQ Bảng để Word tự động nhận diện vào Danh mục bảng biểu.
    Ví dụ: 'Bảng 2.1: Từ điển dữ liệu...'
    """
    p = doc.add_paragraph()
    p.style = doc.styles['Caption']
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(8)
    p.paragraph_format.space_after = Pt(4)
    p.paragraph_format.keep_with_next = True

    m = re.match(r'^(Bảng\s+(?:\d+\.)?)(\d+)(:\s+.*)$', text)
    if m:
        pre, num, post = xml_escape(m.group(1)), m.group(2), xml_escape(m.group(3))
        seq_instr = f"SEQ Bảng \\r {num}" if num == "1" else "SEQ Bảng \\* ARABIC"
        p._p.append(parse_xml(f'<w:r {nsdecls("w")}><w:rPr><w:rFonts w:ascii="{FONT_NAME}" w:hAnsi="{FONT_NAME}"/><w:sz w:val="22"/><w:b/><w:color w:val="000000"/></w:rPr><w:t xml:space="preserve">{pre}</w:t></w:r>'))
        p._p.append(parse_xml(
            f'<w:r {nsdecls("w")}>'
            f'<w:rPr><w:rFonts w:ascii="{FONT_NAME}" w:hAnsi="{FONT_NAME}"/><w:sz w:val="22"/><w:b/><w:color w:val="000000"/></w:rPr>'
            f'<w:fldChar w:fldCharType="begin"/>'
            f'<w:instrText xml:space="preserve"> {seq_instr} </w:instrText>'
            f'<w:fldChar w:fldCharType="separate"/>'
            f'<w:t>{num}</w:t>'
            f'<w:fldChar w:fldCharType="end"/>'
            f'</w:r>'
        ))
        p._p.append(parse_xml(f'<w:r {nsdecls("w")}><w:rPr><w:rFonts w:ascii="{FONT_NAME}" w:hAnsi="{FONT_NAME}"/><w:sz w:val="22"/><w:b/><w:color w:val="000000"/></w:rPr><w:t xml:space="preserve">{post}</w:t></w:r>'))
    else:
        r = p.add_run(text)
        r.font.name = FONT_NAME
        r.font.size = Pt(11)
        r.bold = True
        r.font.color.rgb = COLOR_BLACK
    return p

def add_caption_figure(doc, text):
    """
    Tạo Caption Hình kèm mã trường SEQ Hình để Word tự động nhận diện vào Danh mục hình vẽ.
    Ví dụ: 'Hình 1: Sơ đồ quan hệ thực thể...'
    """
    p = doc.add_paragraph()
    p.style = doc.styles['Caption']
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(4)
    p.paragraph_format.space_after = Pt(10)

    m = re.match(r'^(Hình\s+(?:\d+\.)?)(\d+)(:\s+.*)$', text)
    if m:
        pre, num, post = xml_escape(m.group(1)), m.group(2), xml_escape(m.group(3))
        p._p.append(parse_xml(f'<w:r {nsdecls("w")}><w:rPr><w:rFonts w:ascii="{FONT_NAME}" w:hAnsi="{FONT_NAME}"/><w:sz w:val="22"/><w:i/><w:color w:val="000000"/></w:rPr><w:t xml:space="preserve">{pre}</w:t></w:r>'))
        p._p.append(parse_xml(
            f'<w:r {nsdecls("w")}>'
            f'<w:rPr><w:rFonts w:ascii="{FONT_NAME}" w:hAnsi="{FONT_NAME}"/><w:sz w:val="22"/><w:i/><w:color w:val="000000"/></w:rPr>'
            f'<w:fldChar w:fldCharType="begin"/>'
            f'<w:instrText xml:space="preserve"> SEQ Hình \\* ARABIC </w:instrText>'
            f'<w:fldChar w:fldCharType="separate"/>'
            f'<w:t>{num}</w:t>'
            f'<w:fldChar w:fldCharType="end"/>'
            f'</w:r>'
        ))
        p._p.append(parse_xml(f'<w:r {nsdecls("w")}><w:rPr><w:rFonts w:ascii="{FONT_NAME}" w:hAnsi="{FONT_NAME}"/><w:sz w:val="22"/><w:i/><w:color w:val="000000"/></w:rPr><w:t xml:space="preserve">{post}</w:t></w:r>'))
    else:
        r = p.add_run(text)
        r.font.name = FONT_NAME
        r.font.size = Pt(11)
        r.italic = True
        r.font.color.rgb = COLOR_BLACK
    return p

def format_cell(cell, text, bold=False, bg_color=None, font_size=10.5):
    lines = str(text).split('\n')
    for idx, line in enumerate(lines):
        p = cell.paragraphs[0] if idx == 0 else cell.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.space_before = Pt(2 if idx == 0 else 1)
        p.paragraph_format.space_after = Pt(2 if idx == len(lines) - 1 else 1)
        p.paragraph_format.line_spacing = 1.15
        r = p.add_run(soften_long_tokens(line))
        r.font.name = FONT_NAME
        r.font.size = Pt(font_size)
        r.bold = bold
        r.font.color.rgb = COLOR_BLACK
    cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER
    set_cell_margins(cell, top=80, bottom=80, left=120, right=120)
    if bg_color:
        shading = parse_xml(f'<w:shd {nsdecls("w")} w:fill="{bg_color}"/>')
        cell._tc.get_or_add_tcPr().append(shading)

def add_table_data(doc, headers, rows_data, col_widths=None, *, allow_row_split=False):
    table = doc.add_table(rows=len(rows_data) + 1, cols=len(headers))
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    set_academic_table_borders(table)

    # Lặp lại tiêu đề bảng khi sang trang và giữ mỗi hàng trên cùng một trang nếu đủ chỗ.
    table.rows[0]._tr.get_or_add_trPr().append(OxmlElement('w:tblHeader'))
    if not allow_row_split:
        for row in table.rows:
            row._tr.get_or_add_trPr().append(OxmlElement('w:cantSplit'))

    for cell, title in zip(table.rows[0].cells, headers):
        format_cell(cell, title, bold=True, bg_color=HEX_HEADER_BG, font_size=11)
        for paragraph in cell.paragraphs:
            paragraph.paragraph_format.keep_with_next = True

    for row, values in zip(table.rows[1:], rows_data):
        for cell, value in zip(row.cells, values):
            format_cell(cell, value)

    if col_widths:
        for row in table.rows:
            for idx, width in enumerate(col_widths):
                row.cells[idx].width = width

    p_spacer = doc.add_paragraph()
    p_spacer.paragraph_format.space_before = Pt(0)
    p_spacer.paragraph_format.space_after = Pt(4)
    p_spacer.paragraph_format.line_spacing = 1.0
    return table
