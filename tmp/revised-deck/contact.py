from PIL import Image,ImageOps,ImageDraw
from pathlib import Path
paths=sorted(Path('tmp/revised-deck/render').glob('*.png'))
for start in range(0,len(paths),8):
 out=Image.new('RGB',(1440,900),'#cccccc')
 for j,p in enumerate(paths[start:start+8]):
  im=Image.open(p);im.thumbnail((480,270));x=j%3*480;y=j//3*300;out.paste(im,(x,y));ImageDraw.Draw(out).text((x+10,y+272),p.stem,fill='black')
 out.save(f'tmp/revised-deck/contact-{start}.png')
