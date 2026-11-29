from pathlib import Path
s=Path('tmp/revised-deck/build-v3.mjs').read_text(encoding='utf-8-sig')
old="await er('01_Conceptual-ER-Diagram','ER diagram: core relationships');"
new=r"""s=add('ER diagram: core relationships','Maximum cardinalities: users to each matching role profile 1:1; clients and lawyers to cases 1:M; cases to documents and meetings 1:M; cases to summary and review 1:1. Related child records can be absent. Selected attributes, as in the prior diagram.');
function wire(x1,y1,x2,y2){shape(s,'line',Math.min(x1,x2),Math.min(y1,y2),Math.max(.1,Math.abs(x2-x1)),Math.max(.1,Math.abs(y2-y1)),'none','#6A8091',1.6);}
function entity(t,x,y,w=230){shape(s,'rect',x-w/2,y-26,w,52,'#E7F2FA','#24658A',2);tx(s,t,x-w/2+5,y-14,w-10,32,23,'Arial',INK,true,'center');}
function oval(t,x,y,w=170){shape(s,'ellipse',x-w/2,y-17,w,34,'#FFFFFF','#8298A7',1.2);tx(s,t,x-w/2,y-10,w,26,17,'Arial',INK,false,'center');}
function diamond(t,x,y,w=128){shape(s,'diamond',x-w/2,y-30,w,60,'#E1F0E3','#558464',1.6);tx(s,t,x-w/2,y-10,w,26,18,'Arial',INK,true,'center');}
function count(t,x,y){shape(s,'rect',x-14,y-13,28,27,BG);tx(s,t,x-14,y-12,28,28,21,'Arial',INK,true,'center');}
// Every relationship has its own horizontal or vertical lane.
wire(720,174,720,217);wire(350,217,1090,217);wire(350,217,350,274);wire(1090,217,1090,274);
wire(350,326,350,437);wire(350,437,605,437);wire(1090,326,1090,437);wire(835,437,1090,437);
wire(720,463,720,511);wire(195,511,1245,511);
for(const x of [195,545,895,1245])wire(x,511,x,634);
// Attribute connections occupy only the outside or the interior open space.
wire(605,148,530,148);wire(835,148,942,148);wire(942,124,942,175);wire(942,124,975,124);wire(942,175,975,175);
wire(235,300,208,300);wire(1232,300,1205,300);
wire(645,411,645,375);wire(795,411,795,375);
for(const x of [195,545,895,1245])wire(x,686,x,706);
entity('users',720,148);oval('id (PK)',445,148);oval('email',1060,124);oval('phone',1060,175);
diamond('Profile',350,217);diamond('Profile',1090,217);count('1',735,193);count('1',365,258);count('1',1105,258);
entity('clients',350,300);entity('lawyers',1090,300);oval('id (PK), city',118,300,180);oval('id (PK), specialization',1325,300,225);
diamond('Submits',460,437);diamond('Assigned',980,437);count('1',365,351);count('1',1105,351);count('M',577,421);count('M',863,421);
entity('legal_cases',720,437);oval('id (PK)',645,358,140);oval('status',795,358,140);count('1',739,488);
const children=[['documents',195,'Contains','id (PK), file name','M'],['meetings',545,'Schedules','id (PK), starts_at','M'],['case_summaries',895,'Summary','id (PK), state','1'],['lawyer_reviews',1245,'Reviewed','id (PK), rating','1']];
for(const [name,x,rel,attr,c] of children){diamond(rel,x,563);count(c,x+20,611);entity(name,x,660,255);oval(attr,x,723,245);}
tx(s,'Rectangle: entity   |   Oval: selected attributes   |   Diamond: relationship   |   1 = one, M = many',75,774,1275,25,17,'Arial',MUTED);
"""
assert old in s;s=s.replace(old,new)
at=s.index("await fs.writeFile(dir+'/manifest-v2.json'")
s=s[:at]+"s=add('Thank you','User-supplied video IMG_1325.MP4 is embedded in this slide. Click the video in PowerPoint slideshow mode to play.');await photo(s,dir+'/video-poster.png',160,140,1120,630);\n"+s[at:]
s=s.replace('candidate-v3.pptx','candidate-v4-base.pptx').replace("render-v2","render-v4")
Path('tmp/revised-deck/build-v4.mjs').write_text(s,encoding='utf-8')
f=Path('tmp/revised-deck/finalize-v3.mjs').read_text(encoding='utf-8-sig').replace('candidate-v3.pptx','candidate-v4.pptx').replace('Lex-Core-Final-Updated.pptx','Lex-Core-With-Video.pptx').replace('explicitTotalSlideCount:30','explicitTotalSlideCount:31').replace('validation-v3.json','validation-v4.json')
Path('tmp/revised-deck/finalize-v4.mjs').write_text(f,encoding='utf-8')
