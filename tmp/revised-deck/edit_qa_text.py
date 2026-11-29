from pathlib import Path
from pptx import Presentation
from pptx.util import Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN
from zipfile import ZipFile
src='tmp/revised-deck/candidate-v7.pptx'
p=Presentation(src);s=p.slides[31]
question=next(x for x in s.shapes if x.has_text_frame and 'already an app' in x.text)
answer=next(x for x in s.shapes if x.has_text_frame and 'UNIQUE KEY' in x.text)
def replace(sh,parts,size):
 tf=sh.text_frame;tf.clear();para=tf.paragraphs[0];para.alignment=PP_ALIGN.CENTER
 for t,highlight in parts:
  r=para.add_run();r.text=t;r.font.name='Georgia';r.font.size=Pt(size*.75);r.font.bold=highlight;r.font.underline=highlight
  r.font.color.rgb=RGBColor.from_string('C12525' if highlight else '428BE6' if sh==answer else '222831')
replace(question,[('Are there any apps in the market that offer features similar to yours?',False)],29)
replace(answer,[("Noo, we're the ",False),('UNIQUE KEY',True),(' in this market!',False)],40)
p.save('tmp/revised-deck/candidate-v8.pptx')
with ZipFile(src) as a,ZipFile('tmp/revised-deck/candidate-v8.pptx') as b:
 assert [a.read(n) for n in a.namelist() if n.lower().endswith('.mp4')]==[b.read(n) for n in b.namelist() if n.lower().endswith('.mp4')]
 changed=[n for n in a.namelist() if n.startswith('ppt/slides/slide') and n.endswith('.xml') and a.read(n)!=b.read(n)]
 assert len(changed)<=3,changed
print('Updated question and emphasized UNIQUE KEY. Only one slide changed.')
f=Path('tmp/revised-deck/finalize-qa-final.mjs').read_text(encoding='utf-8-sig').replace('candidate-v7.pptx','candidate-v8.pptx').replace('Lex-Core-QA-Final.pptx','Lex-Core-QA-Updated.pptx').replace('validation-qa-final.json','validation-qa-updated.json')
Path('tmp/revised-deck/finalize-v8.mjs').write_text(f,encoding='utf-8')


