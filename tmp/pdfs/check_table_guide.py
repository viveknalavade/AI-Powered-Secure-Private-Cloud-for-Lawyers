import fitz,json
from pathlib import Path
from PIL import Image,ImageDraw
p=Path('output/pdf/Database-Tables-Photos-and-Line-by-Line-Guide.pdf');d=fitz.open(p);out=Path('tmp/pdfs/table-guide-render');out.mkdir(exist_ok=True)
errors=[]
for i,page in enumerate(d):
 for b in page.get_text('dict')['blocks']:
  if b['type']!=0:continue
  x0,y0,x1,y1=b['bbox']
  if x0<35 or x1>560 or y0<28 or y1>820:errors.append((i+1,b['bbox']))
 page.get_pixmap(matrix=fitz.Matrix(.6,.6),alpha=False).save(out/f'{i+1:02d}.png')
for batch in range(3):
 canvas=Image.new('RGB',(1500,2150),'#d9dfe0');draw=ImageDraw.Draw(canvas)
 for n in range(25):
  num=batch*25+n+1
  if num>len(d):break
  im=Image.open(out/f'{num:02d}.png');im.thumbnail((290,400));x=n%5*300;y=n//5*430;canvas.paste(im,(x,y));draw.text((x+10,y+404),str(num),fill='black')
 canvas.save(out/f'contact-{batch+1}.png')
for n in [2,3,11,12,18,75]:d[n-1].get_pixmap(matrix=fitz.Matrix(1.4,1.4)).save(out/f'full-{n}.png')
print(json.dumps({'pages':len(d),'layout_errors':errors,'bytes':p.stat().st_size,'images':sum(len(p.get_images()) for p in d)}))
