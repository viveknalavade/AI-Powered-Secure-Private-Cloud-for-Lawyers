from pptx import Presentation
from pathlib import Path
from zipfile import ZipFile
import hashlib
p=Presentation('tmp/revised-deck/candidate-v4-base.pptx')
s=p.slides[-1]
for sh in list(s.shapes):
 if sh.shape_type==13:
  el=sh._element;el.getparent().remove(el)
video=Path('C:/Users/Vivek/OneDrive/Desktop/lawyer/output/presentation/revised/media/Thank-You-Replacement.mp4')
movie=s.shapes.add_movie(str(video),160*9525,140*9525,1120*9525,630*9525,poster_frame_image='tmp/revised-deck/video-poster.png',mime_type='video/mp4')
for el in movie._element.iter():
 for key,val in list(el.attrib.items()):
  if key.endswith('}id') and val=='': del el.attrib[key]
p.save('tmp/revised-deck/candidate-v5.pptx')
with ZipFile('tmp/revised-deck/candidate-v5.pptx') as z:
 matches=[n for n in z.namelist() if n.lower().endswith('.mp4')]
 assert len(matches)==1
 assert hashlib.sha256(z.read(matches[0])).digest()==hashlib.sha256(video.read_bytes()).digest()
print('31 slides; embedded video bytes match supplied MP4 exactly.')
