from PIL import Image,ImageDraw
from pathlib import Path
import pdfplumber
paths=sorted(Path('tmp/revised-deck/guide-render').glob('page-*.png'))
for start in range(0,len(paths),8):
 out=Image.new('RGB',(1200,900),'#D6DCE5')
 for j,p in enumerate(paths[start:start+8]):
  im=Image.open(p);im.thumbnail((290,412));x=(j%4)*300;y=(j//4)*450;out.paste(im,(x,y));ImageDraw.Draw(out).text((x+8,y+416),p.stem,fill='black')
 out.save(f'tmp/revised-deck/guide-contact-{start}.png')
with pdfplumber.open('output/pdf/Lex-Core-Presentation-Speaking-Guide.pdf') as p:
 for i,page in enumerate(p.pages,1):
  for w in page.extract_words():
   assert w['x0']>=40 and w['x1']<=557,(i,w)
 print('All 23 pages: text stays within horizontal margins.')
