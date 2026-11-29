from reportlab.pdfgen import canvas
from pathlib import Path
from pypdf import PdfReader
out=Path('output/pdf/Lex-Core-Final-Updated.pdf')
c=canvas.Canvas(str(out),pagesize=(1440,810));c.setTitle('Lex Core - Revised Project Presentation')
for p in sorted(Path('tmp/revised-deck/render-v2').glob('*.png')):
 c.drawImage(str(p),0,0,width=1440,height=810);c.showPage()
c.save()
r=PdfReader(out);assert len(r.pages)==30
print('PDF preview: 30 pages')

