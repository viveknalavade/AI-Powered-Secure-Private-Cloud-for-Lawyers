from PIL import Image,ImageOps,ImageDraw
from pathlib import Path
files=list(Path('output/database/table-images').glob('*.png'))
canvas=Image.new('RGB',(1600,1000),'#ddd')
for i,p in enumerate(files):
 im=Image.open(p);im.thumbnail((390,220));x=(i%4)*400;y=(i//4)*250;canvas.paste(im,(x,y));ImageDraw.Draw(canvas).text((x+10,y+223),p.stem,fill='black')
canvas.save('tmp/table-images/contact.png')
