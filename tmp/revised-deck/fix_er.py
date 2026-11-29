from pathlib import Path
p=Path('tmp/revised-deck/build-v4.mjs');s=p.read_text(encoding='utf-8')
s=s.replace('942,175','942,165').replace('975,175','975,165').replace("1060,175","1060,165")
s=s.replace("wire(235,300,208,300);wire(1232,300,1205,300);","wire(235,300,218,300);wire(218,281,218,323);wire(208,281,218,281);wire(208,323,218,323);wire(1205,300,1220,300);wire(1220,281,1220,323);wire(1220,281,1232,281);wire(1220,323,1232,323);")
s=s.replace("oval('id (PK), city',118,300,180);oval('id (PK), specialization',1325,300,225);","oval('id (PK)',118,281,180);oval('city',118,323,180);oval('id (PK)',1325,281,185);oval('specialization',1325,323,185);")
s=s.replace("for(const x of [195,545,895,1245])wire(x,686,x,706);","for(const x of [195,545,895,1245]){wire(x,686,x,699);wire(x-85,699,x+80,699);wire(x-85,699,x-85,713);wire(x+80,699,x+80,713);}")
s=s.replace("oval(attr,x,723,245);","oval('id (PK)',x-85,730,120);oval(attr.split(', ')[1],x+80,730,180);")
p.write_text(s,encoding='utf-8')
p=Path('tmp/revised-deck/embed_video.py');p.write_text(p.read_text().replace("n.endswith('.mp4')","n.lower().endswith('.mp4')"))
