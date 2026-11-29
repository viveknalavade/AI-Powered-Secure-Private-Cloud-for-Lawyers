from pathlib import Path
import re,json
s=Path('tmp/revised-deck/av-timing.log').read_text(errors='replace')
for kind in ['showinfo','ashowinfo']:
 vals=[]
 for line in s.splitlines():
  if re.search(r'Parsed_'+kind+r'_\d+.* n:',line):
   m=re.search(r'pts_time:([\d.\-]+)',line)
   if m: vals.append(float(m[1]))
 print(kind, 'frames',len(vals),'first',vals[0] if vals else None,'last',vals[-1] if vals else None,'monotonic',all(b>=a for a,b in zip(vals,vals[1:])))
p=Path('tmp/revised-deck/embed_video.py');s=p.read_text().replace('C:/Users/Vivek/Downloads/IMG_1325.MP4','C:/Users/Vivek/OneDrive/Desktop/lawyer/output/presentation/revised/media/Thank-You-Replacement.mp4').replace('candidate-v4.pptx','candidate-v5.pptx')
Path('tmp/revised-deck/embed_video_v5.py').write_text(s)
s=Path('tmp/revised-deck/finalize-v4.mjs').read_text().replace('candidate-v4.pptx','candidate-v5.pptx').replace('Lex-Core-With-Video.pptx','Lex-Core-Updated-Video.pptx').replace('validation-v4.json','validation-v5.json')
Path('tmp/revised-deck/finalize-v5.mjs').write_text(s)
