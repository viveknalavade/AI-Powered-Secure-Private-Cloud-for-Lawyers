from pathlib import Path
from PIL import Image,ImageDraw
import pdfplumber,json
out=Path('tmp/pdfs/table-guide-render');files=sorted(out.glob('page-*.png'))
for batch in range(3):
 canvas=Image.new('RGB',(1500,2150),'#d9dfe0');draw=ImageDraw.Draw(canvas)
 for n,p in enumerate(files[batch*25:batch*25+25]):
  im=Image.open(p);im.thumbnail((290,400));x=n%5*300;y=n//5*430;canvas.paste(im,(x,y));draw.text((x+10,y+404),p.stem,fill='black')
 canvas.save(out/f'contact-{batch+1}.png')
errors=[]
with pdfplumber.open('output/pdf/Database-Tables-Photos-and-Line-by-Line-Guide.pdf') as doc:
 for i,p in enumerate(doc.pages):
  for word in p.extract_words():
   if word['x0']<35 or word['x1']>560 or word['top']<28 or word['bottom']>823:errors.append([i+1,word['text']])
 print(json.dumps({'pages':len(doc.pages),'out_of_bounds':errors,'images':sum(len(p.images) for p in doc.pages)}))
