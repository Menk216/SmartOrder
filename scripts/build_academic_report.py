import os
import sys
import docx
from docx import Document
from docx.shared import Pt, RGBColor, Inches, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.style import WD_STYLE_TYPE
from docx.oxml import parse_xml
from docx.oxml.ns import nsdecls, qn

# Add scripts directory to path
sys.path.append(os.path.dirname(os.path.abspath(__file__)))

from report_gen.diagram_gen import generate_erd_diagram, generate_architecture_diagram, generate_placeholder_image
from report_gen.front_matter import setup_cover_and_front_matter
from report_gen.content_ch1 import build_chapter_1
from report_gen.content_ch2 import build_chapter_2
from report_gen.content_ch3 import build_chapter_3
from report_gen.styles import FONT_NAME, COLOR_BLACK

def setup_document_styles(doc):
    print("Setting up Document Heading styles...")
    # Normal Style
    normal = doc.styles['Normal']
    normal.font.name = FONT_NAME
    normal.font.size = Pt(13)
    normal.font.color.rgb = COLOR_BLACK

    # Heading 1
    h1 = doc.styles['Heading 1']
    h1.font.name = FONT_NAME
    h1.font.size = Pt(15)
    h1.font.bold = True
    h1.font.color.rgb = COLOR_BLACK
    h1.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.CENTER
    h1.paragraph_format.line_spacing = 1.35
    h1.paragraph_format.space_before = Pt(14)
    h1.paragraph_format.space_after = Pt(6)
    h1.paragraph_format.keep_with_next = True

    # Heading 2
    h2 = doc.styles['Heading 2']
    h2.font.name = FONT_NAME
    h2.font.size = Pt(13.5)
    h2.font.bold = True
    h2.font.color.rgb = COLOR_BLACK
    h2.paragraph_format.line_spacing = 1.35
    h2.paragraph_format.space_before = Pt(11)
    h2.paragraph_format.space_after = Pt(5)
    h2.paragraph_format.keep_with_next = True

    # Heading 3
    h3 = doc.styles['Heading 3']
    h3.font.name = FONT_NAME
    h3.font.size = Pt(13)
    h3.font.bold = True
    h3.font.color.rgb = COLOR_BLACK
    h3.paragraph_format.line_spacing = 1.35
    h3.paragraph_format.space_before = Pt(8)
    h3.paragraph_format.space_after = Pt(4)
    h3.paragraph_format.keep_with_next = True

    # Caption Style
    try:
        cap_style = doc.styles['Caption']
    except KeyError:
        cap_style = doc.styles.add_style('Caption', WD_STYLE_TYPE.PARAGRAPH)
    cap_style.font.name = FONT_NAME
    cap_style.font.size = Pt(11)
    cap_style.font.color.rgb = COLOR_BLACK

def update_fields_via_word_com(docx_path):
    print("\n--- Running Word COM Automation to update TOC, TOF, and page numbers ---")
    abs_path = os.path.abspath(docx_path)
    try:
        import win32com.client
        word = win32com.client.Dispatch('Word.Application')
        word.Visible = False
        try:
            print(f"Opening document in Word COM: {abs_path}")
            w_doc = word.Documents.Open(abs_path)
            
            # Update all fields in document
            print("Updating document fields...")
            w_doc.Fields.Update()
            
            # Update TOCs
            print(f"Updating {w_doc.TablesOfContents.Count} Table(s) of Contents...")
            for i in range(1, w_doc.TablesOfContents.Count + 1):
                w_doc.TablesOfContents(i).Update()
                
            # Update Tables of Figures / Tables
            print(f"Updating {w_doc.TablesOfFigures.Count} Table(s) of Figures/Tables...")
            for i in range(1, w_doc.TablesOfFigures.Count + 1):
                w_doc.TablesOfFigures(i).Update()
                
            w_doc.Save()
            print("Saved updated Word document.")
            w_doc.Close()
        finally:
            word.Quit()
        print("Word COM Automation completed successfully!")
    except Exception as e:
        print(f"Notice: Word COM automation encountered an issue: {e}")
        print("User can still open file in Microsoft Word and press Ctrl+A then F9 to update all fields.")

def generate_full_report(output_filename="Bao_cao_SmartOrder.docx"):
    print("=" * 65)
    print("BAT DAU KHOI TAO BAO CAO HOC THUAT SMARTORDER (J2EE)")
    print("=" * 65)

    # 1. Sinh so do kien truc / ERD neu chua co
    print("1. Kiem tra va sinh so do kien truc / ERD...")
    generate_erd_diagram("docs/report_assets/diagrams/erd_diagram.png")
    generate_architecture_diagram("docs/report_assets/diagrams/microservices_architecture.png")

    doc = Document()
    setup_document_styles(doc)

    # 2. Trang bia & Dau muc (Section 0 & 1)
    print("2. Khoi tao Trang bia (Section 0) va Loi cam doan bat dau ngay Trang 2 (Section 1)...")
    setup_cover_and_front_matter(doc)

    # 3. Chuong 1: Yeu cau chuc nang
    print("3. Khoi tao Chuong 1: Yeu cau chuc nang...")
    build_chapter_1(doc)

    # 4. Chuong 2: Thiet ke
    print("4. Khoi tao Chuong 2: Thiet ke (CSDL, Kien truc, Giao dien)...")
    doc.add_page_break()
    build_chapter_2(doc)

    # 5. Chuong 3: Ket luan & Tai lieu tham khao
    print("5. Khoi tao Chuong 3: Ket luan & Tai lieu tham khao...")
    doc.add_page_break()
    build_chapter_3(doc)

    # Dam bao tuyet doi: Chi co Section 0 (Trang bia) co khung vien pgBorders, tat ca cac Section con lai khong co khung vien
    print("Kiem tra va xoa bo triet de khung vien o tat ca cac section sau trang bia...")
    for idx, s in enumerate(doc.sections[1:], start=1):
        b = s._sectPr.find(qn('w:pgBorders'))
        if b is not None:
            s._sectPr.remove(b)
            print(f"  - Da go bo pgBorders tai Section {idx}")

    # Add updateFields setting & doNotExpandShiftReturn compatibility
    settings = doc.settings.element
    for child in list(settings):
        if child.tag.endswith('updateFields'):
            settings.remove(child)
    settings.append(parse_xml(f'<w:updateFields {nsdecls("w")} w:val="true"/>'))
    compat = settings.find(qn('w:compat'))
    if compat is None:
        compat = parse_xml(f'<w:compat {nsdecls("w")}/>')
        settings.append(compat)
    if compat.find(qn('w:doNotExpandShiftReturn')) is None:
        compat.append(parse_xml(f'<w:doNotExpandShiftReturn {nsdecls("w")}/>'))

    # Save docx
    doc.save(output_filename)
    print(f"\nDa xuat ban file Word ban dau: {output_filename} ({os.path.getsize(output_filename):,} bytes)")

    # 6. Word COM update fields
    update_fields_via_word_com(output_filename)

    print("=" * 65)
    print(f"HOAN TAT TAO BAO CAO: {output_filename}")
    print(f"Kich thuoc file cuoi cung: {os.path.getsize(output_filename):,} bytes")
    print("=" * 65)

if __name__ == '__main__':
    generate_full_report()
