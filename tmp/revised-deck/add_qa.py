from pathlib import Path
from zipfile import ZipFile
from pptx import Presentation
from pptx.util import Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
src='output/presentation/revised/Lex-Core-Complete.pptx'
p=Presentation(src)
U=9525
def text(s,t,x,y,w,h,size,font='Georgia',bold=False,color='222831'):
 sh=s.shapes.add_textbox(int(x*U),int(y*U),int(w*U),int(h*U));tf=sh.text_frame
 tf.word_wrap=False;tf.margin_left=tf.margin_right=tf.margin_top=tf.margin_bottom=0
 para=tf.paragraphs[0];para.text=t;para.alignment=PP_ALIGN.CENTER
 for r in para.runs:r.font.name=font;r.font.size=Pt(size*.75);r.font.bold=bold;r.font.color.rgb=RGBColor.from_string(color)
 return sh
def slide(title):
 s=p.slides.add_slide(p.slide_layouts[0])
 for sh in list(s.shapes):
  el=sh._element;el.getparent().remove(el)
 s.background.fill.solid();s.background.fill.fore_color.rgb=RGBColor.from_string('F4F6FA')
 text(s,title,65,40,1310,80,58,'Impact',False,'428BE6')
 return s
s=slide('ANY QUESTIONS?')
s.shapes.add_picture('output/presentation/revised/closing-images/Questions-Portrait.jpg',int(570*U),int(155*U),width=int(300*U),height=int(300*220/167*U))
text(s,'Aandi Mandi Shandii.....',90,617,1260,86,48,'Georgia',True)
s.notes_slide.notes_text_frame.text='Humorous Q&A slide requested by the user. Portrait supplied as image-1.jpg. Caption transcribed from image-2.jpg; only the caption is reproduced, not the cat photo. Do not expand the rhyme beyond the supplied text.'
s=slide('I KNEW THIS QUESTION WAS COMING!')
text(s,'“Is there already an app like this in the market?”',90,132,1260,45,29)
s.shapes.add_picture('output/presentation/revised/closing-images/Expected-Question.jpg',int(437.5*U),int(203*U),width=int(565*U),height=int(565*486/650*U))
text(s,"We’re the UNIQUE KEY in this market!",70,676,1300,65,40,'Georgia',True,'428BE6')
s.notes_slide.notes_text_frame.text='SQL wordplay for the humorous Q&A segment, not an evidence-based claim that competing legal apps do not exist. If the teacher asks seriously, explain the specific project combination of case workflow, role-based access, encrypted evidence and optional AI review. Image supplied by user as image-3.jpg.'
# Keep the existing video as the final slide. All original slide parts stay untouched.
ids=p.slides._sldIdLst
anchor=list(ids)[30]
for node in list(ids)[-2:]:
 ids.remove(node);ids.insert(list(ids).index(anchor),node)
assert len(p.slides)==33
out='tmp/revised-deck/candidate-v7.pptx';p.save(out)
with ZipFile(src) as a,ZipFile(out) as b:
 for i in range(1,32):assert a.read(f'ppt/slides/slide{i}.xml')==b.read(f'ppt/slides/slide{i}.xml')
 assert [a.read(n) for n in a.namelist() if n.lower().endswith('.mp4')]==[b.read(n) for n in b.namelist() if n.lower().endswith('.mp4')]
print('33 slides. All 31 original slide parts and embedded video preserved.')
f=Path('tmp/revised-deck/finalize-v6.mjs').read_text().replace('candidate-v6.pptx','candidate-v7.pptx').replace('Lex-Core-Complete.pptx','Lex-Core-QA-Final.pptx').replace('explicitTotalSlideCount:31','explicitTotalSlideCount:33').replace('validation-v6.json','validation-v7.json')
Path('tmp/revised-deck/finalize-v7.mjs').write_text(f)
