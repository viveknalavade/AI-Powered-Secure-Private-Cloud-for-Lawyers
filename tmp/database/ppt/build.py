from pathlib import Path
from pptx import Presentation
from pptx.util import Inches,Pt
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_CONNECTOR,MSO_SHAPE
from reportlab.pdfgen import canvas
from reportlab.lib.colors import HexColor
from xml.sax.saxutils import escape
W,H=1920,1080
out=Path('output/database/ppt');tmp=Path('tmp/database/ppt')
prs=Presentation();prs.slide_width=Inches(20);prs.slide_height=Inches(11.25)
pdf=canvas.Canvas(str(tmp/'render.pdf'),pagesize=(W,H))
navy='#183D38';green='#286E62';muted='#536963';light='#EDF5F0';gold='#EAF0FB'
slide=None;svg=[]
def start(title,subtitle):
 global slide,svg
 slide=prs.slides.add_slide(prs.slide_layouts[6]);svg=[f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}"><rect width="1920" height="1080" fill="white"/>']
 text(45,28,title,42,True);text(45,88,subtitle,23)
def text(x,y,t,size=23,bold=False,color=navy,center=False,w=1820):
 w=min(w,W-35-x)
 # Coordinates use pixels consistently in both representations.
 b=slide.shapes.add_textbox(Inches(x/96),Inches(y/96),Inches(w/96),Inches((size*1.5)/96));tf=b.text_frame;tf.margin_left=tf.margin_right=tf.margin_top=tf.margin_bottom=0
 p=tf.paragraphs[0];p.text=t;p.font.name='Arial';p.font.size=Pt(size*.75);p.font.bold=bold;p.font.color.rgb=RGBColor.from_string(color[1:])
 if center:
  from pptx.enum.text import PP_ALIGN
  p.alignment=PP_ALIGN.CENTER
 pdf.setFont('Helvetica-Bold' if bold else 'Helvetica',size);pdf.setFillColor(HexColor(color))
 (pdf.drawCentredString if center else pdf.drawString)(x+w/2 if center else x,H-y-size,t)
 svg.append(f'<text x="{x+w/2 if center else x}" y="{y+size}" fill="{color}" font-family="Arial,sans-serif" font-size="{size}" font-weight="{700 if bold else 400}" text-anchor="{"middle" if center else "start"}">{escape(t)}</text>')
def box(x,y,w,h,title,detail='',fill=light,fs=25):
 sh=slide.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE,Inches(x/96),Inches(y/96),Inches(w/96),Inches(h/96));sh.fill.solid();sh.fill.fore_color.rgb=RGBColor.from_string(fill[1:]);sh.line.color.rgb=RGBColor.from_string(green[1:])
 pdf.setFillColor(HexColor(fill));pdf.setStrokeColor(HexColor(green));pdf.roundRect(x,H-y-h,w,h,10,fill=1,stroke=1)
 svg.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="10" fill="{fill}" stroke="{green}"/>')
 text(x,y+12,title,fs,True,center=True,w=w)
 if detail:text(x,y+48,detail,20,center=True,w=w)
def line(points,color=green):
 pdf.setStrokeColor(HexColor(color));pdf.setLineWidth(2)
 for (x,y),(a,b) in zip(points,points[1:]):
  sh=slide.shapes.add_connector(MSO_CONNECTOR.STRAIGHT,Inches(x/96),Inches(y/96),Inches(a/96),Inches(b/96));sh.line.color.rgb=RGBColor.from_string(color[1:]);sh.line.width=Pt(1.5)
  pdf.line(x,H-y,a,H-b)
 svg.append('<polyline points="'+' '.join(f'{x},{y}' for x,y in points)+f'" fill="none" stroke="{color}" stroke-width="2"/>')
def done(name):
 svg.append('</svg>');(out/(name+'.svg')).write_text('\n'.join(svg));pdf.showPage()
start('Secure Lawyer Cloud: database connections','Main foreign-key paths. 1 = one record; 0..1 = optional single record; 0..N = zero or many records.')
box(810,145,300,85,'users','PK id')
for x,t in [(320,'clients'),(810,'lawyers'),(1300,'admins')]:
 line([(960,230),(960,270),(x+150,270),(x+150,330)])
 text(x+160,287,'0..1',23,w=80)
 box(x,330,300,85,t,'FK user_id, account_role')
text(973,231,'1',22,w=35)
line([(470,415),(470,466),(785,466),(785,500)]);text(485,425,'1',23,w=40);text(726,468,'0..N',23,w=70)
line([(960,415),(960,500)]);text(971,425,'1',23,w=40);text(971,468,'0..N',23,w=70)
box(690,500,430,100,'legal_cases','FK client_id, lawyer_id',gold,29)
text(1220,476,'Clients and lawyers: M:N through legal_cases',23,True,w=650)
text(1220,518,'One case belongs to one client and one lawyer.',22,w=650)
text(1220,554,'A client and lawyer may have multiple cases together.',21,w=650)
line([(905,600),(905,652)]);text(918,611,'1',23,w=35)
leaf=[('documents','0..N'),('case_history','0..N'),('meetings','0..N'),('notifications','0..N'),('case_summaries','0..1'),('case_document_indexes','0..1'),('lawyer_reviews','0..1')]
for i,(name,card) in enumerate(leaf):
 x=35+i*269
 line([(905,652),(x+117,652),(x+117,726)])
 text(x,680,card,23,True,center=True,w=235)
 box(x,726,235,82,name,'FK case_id',fs=18 if len(name)>18 else 23)
text(45,838,'Other enforced links: clients to documents and reviews; lawyers to reviews; users to history and notifications.',22)
text(45,875,'The review-to-case foreign key also checks client_id and lawyer_id. These secondary links are not drawn above.',21)
text(45,922,'No declared foreign keys:',21,True)
for x,t in [(365,'admin_activity'),(735,'admin_control'),(1105,'id_sequences'),(1475,'flyway_schema_history')]:box(x,912,345,57,t,fs=22,fill='#F4F4F4')
text(45,1017,'16 physical tables. Account profile links are composite keys. Column details and exact constraints are in the database reference.',20)
done('database-connections')
start('Relationship types in your database','The same relationship can be read from either end. Many-to-one is the reverse of one-to-many.')
text(65,168,'ONE-TO-ONE',28,True)
box(450,160,370,90,'users','PK id');box(1270,160,370,90,'clients','FK user_id + account_role')
line([(820,205),(1270,205)]);text(846,161,'1',28,True,w=60);text(1140,161,'0..1',28,True,w=100)
text(450,277,'A user has at most one client profile. A client profile belongs to exactly one user.',25)
text(65,393,'MANY-TO-ONE',28,True)
box(450,385,370,90,'legal_cases','FK lawyer_id');box(1270,385,370,90,'lawyers','PK id')
line([(820,430),(1270,430)]);text(846,387,'0..N',28,True,w=100);text(1180,387,'1',28,True,w=60)
text(450,503,'Many cases can belong to one lawyer. In reverse, one lawyer can have many cases.',25)
text(65,618,'MANY-TO-MANY',28,True)
box(450,660,300,95,'clients','PK id');box(920,660,430,95,'legal_cases','FK client_id, lawyer_id',gold);box(1520,660,300,95,'lawyers','PK id')
line([(750,708),(920,708)]);text(767,665,'1',24,True,w=40);text(835,665,'0..N',24,True,w=80)
line([(1350,708),(1520,708)]);text(1370,665,'0..N',24,True,w=80);text(1475,665,'1',24,True,w=40)
text(450,788,'Clients can work with different lawyers across cases, and lawyers can serve different clients.',24)
text(450,829,'The many-to-many relationship is implemented through legal_cases, not a direct foreign key.',24)
text(65,973,'N means many. Optionality matters: a newly registered user or lawyer may have no profile of a given type or no cases yet.',22)
done('relationship-types')

def arrow(points,color=green):
 line(points,color)
 x,y=points[-1];a,b=points[-2]
 if x>=a and abs(x-a)>=abs(y-b):ends=[(x-10,y-5),(x-10,y+5)]
 elif abs(x-a)>=abs(y-b):ends=[(x+10,y-5),(x+10,y+5)]
 elif y>=b:ends=[(x-5,y-10),(x+5,y-10)]
 else:ends=[(x-5,y+10),(x+5,y+10)]
 for ex,ey in ends:line([(ex,ey),(x,y)],color)
start('Data-flow diagram: system context','External entities exchange data with Secure Lawyer Cloud. Arrows show data movement, not database cardinality.')
box(65,240,310,100,'Client','External entity',fill='#F4F4F4')
box(65,490,310,100,'Lawyer','External entity',fill='#F4F4F4')
box(65,740,310,100,'Administrator','External entity',fill='#F4F4F4')
box(820,415,440,185,'0. Secure Lawyer Cloud','Case and account services',fill=gold,fs=31)
box(1560,450,305,120,'AI provider','Gemini / OpenAI',fill='#F4F4F4')
for y,dest,inp,resp in [(260,440,'Registration, case details, documents','Profiles, case updates, downloads'),(510,505,'Profile, decisions, questions','Assigned cases, evidence, AI results'),(760,570,'Verification and account changes','User lists, statistics, activity')]:
 arrow([(375,y),(650,y),(650,dest),(820,dest)])
 text(390,y-43,inp,21,w=425)
 arrow([(820,dest+20),(710,dest+20),(710,y+65),(375,y+65)])
 text(390,y+72,resp,21,w=425)
arrow([(1260,470),(1560,470)]);text(1280,378,'Selected case text,',22,w=280);text(1280,410,'prompts / source chunks',22,w=280)
arrow([(1560,535),(1260,535)]);text(1280,580,'Generated results /',22,w=280);text(1280,612,'embedding vectors',22,w=280)
text(65,963,'AI requests are initiated through the application. Account access and case ownership checks happen inside the system.',23)
done('data-flow-context')
start('Data-flow diagram: internal processes','Level 1 summary. Repeated actors and stores represent the same entity. Each lane names the input, output and storage.')
rows=[
 ('Client / Lawyer / Admin','1. Authentication','users + role profiles','credentials / account data','account / password hash'),
 ('Client / Lawyer','2. Lawyer discovery & profiles','lawyers + lawyer_reviews','filters / profile changes','profiles / review data'),
 ('Client / Assigned lawyer','3. Case submission & review','legal_cases + case_history','case details / decisions','case record / status'),
 ('Client / Assigned lawyer','4. Document management','documents + private files','file bytes / download ID','metadata / encrypted bytes'),
 ('Assigned lawyer','5. AI analysis & questions','summaries + document indexes','case text / question','encrypted results / index'),
 ('Client / Assigned lawyer','6. Meetings & notifications','meetings + notifications','schedule / response / read','meeting state / messages'),
 ('Administrator','7. Account administration','users, lawyers + admin audit','approval / access changes','verification / audit record')]
for i,(actor,proc,store,inp,result) in enumerate(rows):
 y=190+i*111
 box(45,y,365,67,actor,fs=23,fill='#F4F4F4');box(705,y,530,67,proc,fs=25);box(1540,y,340,67,store,fs=20,fill=gold)
 arrow([(410,y+22),(705,y+22)]);arrow([(705,y+47),(410,y+47)]);text(422,y-25,inp,19,w=290)
 response=['token / account','profile list','case status','file / upload result','AI result / cited answer','schedule / updates','change confirmation'][i]
 text(422,y+52,response,18,w=285)
 arrow([(1235,y+22),(1540,y+22)]);arrow([(1540,y+47),(1235,y+47)]);text(1247,y-25,result,19,w=290)
text(45,1010,'Process 5 also exchanges prompts/results with the external AI provider. Authenticated users receive results from each process.',20)
done('data-flow-level-1')
# Add the exact relationships as an editable ER reference slide.
import json,collections
schema=json.loads(Path('tmp/database/schema.json').read_text())
groups=collections.defaultdict(list)
for r in schema['fks']:groups[(r[0],r[6])].append(r)
uks=collections.defaultdict(list)
for t,k,n,seq,col in schema['indexes']:
 if n=='0':uks[(t,k)].append(col)
start('ER diagram: complete relationship index','All 17 physical foreign-key constraints. Use this slide with the connected overview to include the secondary relationships.')
for i,((child,key),rs) in enumerate(groups.items()):
 col=i//9;row=i%9;x=45+col*960;y=163+row*89
 parent=rs[0][2];fields=[r[1] for r in rs];one=any(set(v)<=set(fields) for (t,k),v in uks.items() if t==child)
 box(x,y,285,48,parent,fs=21);box(x+525,y,340,48,child,fs=21)
 line([(x+285,y+24),(x+525,y+24)]);text(x+300,y-9,'1',21,True,w=35);text(x+405,y-9,'0..1' if one else '0..N',21,True,w=95)
 text(x,y+51,'FK: '+', '.join(fields),19,w=865)
text(45,1015,'No physical FKs: admin_activity, admin_control, id_sequences, flyway_schema_history. M:N clients/lawyers is represented by cases.',20)
done('er-complete-relationships')
prs.save(out/'database-relationships.pptx');pdf.save()

print('Created five editable slides and five SVG diagrams.')
