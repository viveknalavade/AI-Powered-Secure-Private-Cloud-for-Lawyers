from pptx import Presentation
import json
from pathlib import Path
p=Presentation('tmp/revised-deck/candidate-v8.pptx')
a=[]
for i,s in enumerate(p.slides,1):
 a.append({'slide':i,'text':'\n'.join(x.text for x in s.shapes if x.has_text_frame),'notes':s.notes_slide.notes_text_frame.text})
Path('tmp/revised-deck/current-slide-text.json').write_text(json.dumps(a,ensure_ascii=False,indent=2),encoding='utf-8')
for x in a:print(x['slide'],x['text'][:125].replace('\n',' | '))
