from pptx import Presentation
from PIL import Image
from zipfile import ZipFile
from pathlib import Path
src='output/presentation/revised/Lex-Core-Updated-Video.pptx'
p=Presentation(src);s=p.slides[2]
for sh in list(s.shapes):
 if sh.has_text_frame and sh.text.strip()=='Photo space':
  el=sh._element;el.getparent().remove(el)
path='output/presentation/revised/closing-images/Problem-Statement.png'
w,h=Image.open(path).size
s.shapes.add_picture(path,830*9525,285*9525,width=560*9525,height=int(560*h/w*9525))
p.save('tmp/revised-deck/candidate-v6.pptx')
with ZipFile(src) as a,ZipFile('tmp/revised-deck/candidate-v6.pptx') as b:
 va=[a.read(n) for n in a.namelist() if n.lower().endswith('.mp4')]
 vb=[b.read(n) for n in b.namelist() if n.lower().endswith('.mp4')]
 assert va==vb
 for i in range(1,32):
  if i!=3:assert a.read(f'ppt/slides/slide{i}.xml')==b.read(f'ppt/slides/slide{i}.xml')
print('Only slide 3 changed. Embedded video unchanged.')
f=Path('tmp/revised-deck/finalize-v5.mjs').read_text().replace('candidate-v5.pptx','candidate-v6.pptx').replace('Lex-Core-Updated-Video.pptx','Lex-Core-Complete.pptx').replace('validation-v5.json','validation-v6.json')
Path('tmp/revised-deck/finalize-v6.mjs').write_text(f)
