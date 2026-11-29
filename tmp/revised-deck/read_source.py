from pypdf import PdfReader
from pathlib import Path
p=PdfReader(r'C:/Users/Vivek/Downloads/class.pptx (2).pdf');lines=[]
for i,page in enumerate(p.pages):lines.append(f'PAGE {i+1} SIZE {page.mediabox}\n'+(page.extract_text() or ''))
Path('tmp/revised-deck/source-text.txt').write_text('\n\n'.join(lines),encoding='utf8');print('\n\n'.join(lines))
