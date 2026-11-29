from pathlib import Path
import json,textwrap,collections,html,math
from reportlab.pdfgen import canvas
from reportlab.lib import colors
from reportlab.lib.utils import simpleSplit
from pypdf import PdfReader
s=json.loads(Path('tmp/database/schema.json').read_text())
out=Path('output/database');out.mkdir(exist_ok=True)
cols={t:[c for c in s['columns'] if c[0]==t] for t in s['tables']}
fks=collections.defaultdict(list)
for r in s['fks']:fks[(r[0],r[6])].append(r)
unique=collections.defaultdict(list)
for t,i,non,seq,c in s['indexes']:
 if non=='0':unique[(t,i)].append(c)
relations=[]
for (t,k),rs in fks.items():
 cs=[r[1] for r in rs]; ps=[r[3] for r in rs];parent=rs[0][2]
 one=any(set(v)<=set(cs) for (ut,ui),v in unique.items() if ut==t)
 relations.append(dict(child=t,parent=parent,columns=cs,refs=ps,name=k,card='0..1' if one else '0..N',delete=rs[0][4]))
# Exact definitions in dependency order.
order=[]
while len(order)<len(s['tables']):
 candidates=[t for t in s['tables'] if t not in order and all(r['parent'] in order for r in relations if r['child']==t)]
 assert candidates
 order.extend(candidates)
(out/'create-tables.sql').write_text('-- Secure Lawyer Cloud | schema-only reference\n-- Actual SHOW CREATE TABLE output; dependency order. No INSERTs or user records.\n-- Do not execute against your existing database. Flyway manages the application schema.\n\n'+'\n\n'.join('-- '+t+'\n'+s['ddl'][t]+';' for t in order)+'\n')
# Complete editable Mermaid ER source, including composite constraint labels.
m=['erDiagram']
for t in s['tables']:
 m.append('    '+t+' {')
 fkcols={r[1] for r in s['fks'] if r[0]==t}
 for row in cols[t]:
  _,n,typ,null,key,default=row
  typ=typ.split('(')[0].replace(' ','_')
  tags=[]
  if key=='PRI':tags.append('PK')
  if n in fkcols:tags.append('FK')
  if any(v==[n] for (ut,ui),v in unique.items() if ut==t and ui!='PRIMARY'):tags.append('UK')
  m.append('        '+typ+' '+n+(' '+','.join(tags) if tags else ''))
 m.append('    }')
for r in relations:m.append('    '+r['parent']+' ||--'+('o|' if r['card']=='0..1' else 'o{')+' '+r['child']+' : "'+','.join(r['columns'])+'"')
(out/'complete-er-diagram.mmd').write_text('\n'.join(m))
W,H=1100,1200
c=canvas.Canvas(str(out/'database-tables-and-relationships.pdf'),pagesize=(W,H))
c.setTitle('Secure Lawyer Cloud - Database Tables and Relationships')
navy=colors.HexColor('#183d38');gray=colors.HexColor('#52665f');line=colors.HexColor('#759a90')
page=0; nodes={}
def txt(x,y,t,size=10,bold=False,color=gray):
 c.setFillColor(color);c.setFont('Helvetica-Bold' if bold else 'Helvetica',size);c.drawString(x,H-y,t)
def header(title,sub):
 global page,nodes
 page+=1;nodes={};txt(45,40,'SECURE LAWYER CLOUD / DATABASE REFERENCE',10,True);txt(45,76,title,25,True,navy);txt(45,101,sub,10)
def footer():
 c.setStrokeColor(colors.HexColor('#dce5df'));c.line(45,38,W-45,38);txt(45,H-23,'Live MySQL schema | 16 tables | 165 columns | 17 foreign-key constraints | Schema only',9);txt(W-80,H-23,str(page),9)
def card(t,x,y,w=300,ref=False):
 rows=cols[t]
 if ref:rows=[r for r in rows if r[4]=='PRI' or r[1] in ['role','client_id','lawyer_id']]
 h=45+19*len(rows)
 c.setFillColor(colors.white);c.setStrokeColor(line);c.roundRect(x,H-y-h,w,h,8,stroke=1,fill=1)
 c.setFillColor(colors.HexColor('#e8f1eb') if not ref else colors.HexColor('#eef0f6'));c.roundRect(x,H-y-35,w,35,8,stroke=0,fill=1)
 txt(x+12,y+23,t+(' [reference]' if ref else ''),12,True,navy)
 for i,r in enumerate(rows):
  _,n,typ,nullable,key,default=r
  tags=[]
  if key=='PRI':tags.append('PK')
  if any(fr[0]==t and fr[1]==n for fr in s['fks']):tags.append('FK')
  typ=typ if len(typ)<24 else typ.split('(')[0]
  txt(x+10,y+52+i*19,'/'.join(tags),8,True)
  txt(x+52,y+52+i*19,n,9)
  c.setFont('Helvetica',8);c.setFillColor(gray);c.drawRightString(x+w-10,H-(y+52+i*19),typ)
 nodes[t]=(x,y,w,h)
 return h
def anchor(t,side):
 x,y,w,h=nodes[t];return {'top':(x+w/2,y),'bottom':(x+w/2,y+h),'left':(x,y+h/2),'right':(x+w,y+h/2)}[side]
def arrow(a,b,label,sa='bottom',sb='top',via=None):
 pts=[anchor(a,sa)]+(via or [])+[anchor(b,sb)]
 c.setStrokeColor(line);c.setFillColor(line);c.setLineWidth(1.1)
 p=c.beginPath();p.moveTo(pts[0][0],H-pts[0][1])
 for x,y in pts[1:]:p.lineTo(x,H-y)
 c.drawPath(p)
 ax,ay=pts[-2];bx,by=pts[-1];ang=math.atan2(by-ay,bx-ax)
 pp=c.beginPath();pp.moveTo(bx,H-by)
 for d in [-.45,.45]:pp.lineTo(bx-8*math.cos(ang+d),H-(by-8*math.sin(ang+d)))
 pp.close();c.drawPath(pp,fill=1,stroke=0)
 if not label:return
 mid=pts[len(pts)//2] if len(pts)>2 else ((pts[0][0]+bx)/2,(pts[0][1]+by)/2)
 width=c.stringWidth(label,'Helvetica',8)+10;mid=(max(55+width/2,min(W-55-width/2,mid[0])),mid[1]);c.setFillColor(colors.white);c.rect(mid[0]-width/2,H-mid[1]-5,width,14,fill=1,stroke=0)
 txt(mid[0]-width/2+5,mid[1]+1,label,8)
def end():footer();c.showPage()
header('01 / Accounts and professional profiles','PK = primary key   FK = foreign-key column   Arrows run from parent to child. Repeated reference cards are not new tables.')
card('users',385,145,330);card('clients',45,485,310);card('lawyers',395,485,330);card('admins',770,485,285)
arrow('users','clients','1 to 0..1',via=[(550,440),(200,440)])
arrow('users','lawyers','1 to 0..1')
arrow('users','admins','1 to 0..1',via=[(550,425),(912,425)])
txt(45,1030,'Each profile links (user_id, account_role) to users(id, role). user_id is unique in each profile table.',11)
txt(45,1052,'CHECK constraints fix the profile role. One user can have at most one matching profile of that type.',11)
end()
header('02 / Case assignment, evidence and reviews','All columns are shown in full table cards. Reference cards show only identifying columns.')
card('clients',45,145,300,True);card('lawyers',755,145,300,True)
card('legal_cases',390,330,330);card('documents',45,780,330);card('lawyer_reviews',735,780,320)
arrow('clients','legal_cases','1 to 0..N',via=[(195,280),(510,280)])
arrow('lawyers','legal_cases','1 to 0..N',via=[(905,280),(600,280)])
arrow('legal_cases','documents','1 to 0..N',via=[(555,710),(210,710)])
arrow('legal_cases','lawyer_reviews','1 to 0..1',via=[(555,730),(895,730)])
arrow('clients','documents','',sa='left',sb='left',via=[(22,190),(22,935)])
arrow('lawyers','lawyer_reviews','',sa='right',sb='right',via=[(1075,190),(1075,875)])
# Additional client-review link explained explicitly to avoid a crossing line through the central table.
txt(45,1140,'Additional FK: lawyer_reviews.client_id -> clients.id (1 to 0..N). Review case FK also checks client_id and lawyer_id.',10)
end()
header('03 / Case history, AI, scheduling and notifications','Connecting lines show case ownership; two user references are detailed below to keep the diagram readable.')
card('legal_cases',385,140,330,True)
card('case_history',45,345,310);card('case_summaries',385,345,330);card('case_document_indexes',750,345,305)
card('meetings',145,780,340);card('notifications',620,780,355)
arrow('legal_cases','case_history','1 to 0..N',via=[(550,280),(200,280)])
arrow('legal_cases','case_summaries','1 to 0..1')
arrow('legal_cases','case_document_indexes','1 to 0..1',via=[(550,300),(902,300)])
arrow('legal_cases','meetings','1 to 0..N',sa='left',via=[(20,191),(20,740),(315,740)])
arrow('legal_cases','notifications','1 to 0..N',sa='right',via=[(1080,191),(1080,745),(797,745)])
txt(45,1110,'Additional FKs: case_history.actor_id -> users.id; notifications.recipient_id -> users.id (both 1 to 0..N).',10)
txt(45,1133,'notifications.meeting_id is a stored reference only: MySQL does not declare a foreign key for this column.',10)
end()
header('04 / Administration and infrastructure','These four tables have no declared foreign keys. No relationship lines are invented for application-level references.')
card('admin_activity',65,170,440);card('flyway_schema_history',585,170,440)
card('admin_control',65,580,440);card('id_sequences',585,580,440)
txt(65,760,'admin_activity',14,True);txt(65,785,'Audit history retains actor_id and target_id as strings without foreign-key constraints.',11)
txt(65,830,'admin_control',14,True);txt(65,855,'Coordination row used when serializing administrator account changes.',11)
txt(65,900,'id_sequences',14,True);txt(65,925,'Stores the next value for each application ID prefix.',11)
txt(65,970,'flyway_schema_history',14,True);txt(65,995,'Tracks applied database migrations. Managed by Flyway.',11)
end()
header('05 / Complete foreign-key index','All 17 declared constraints, including composite keys. Cardinality is from parent to child; N means many.')
y=145
for i,r in enumerate(relations,1):
 text=f"{i:02d}. {r['parent']} ({', '.join(r['refs'])}) -> {r['child']} ({', '.join(r['columns'])})"
 for l in simpleSplit(text,'Helvetica-Bold',10,1000):txt(45,y,l,10,True);y+=15
 txt(65,y,f"1 to {r['card']}  |  ON DELETE {r['delete']}  |  {r['name']}",9);y+=35
end()
# Per-table exact SQL; long constraint lines wrap without altering the standalone .sql.
for i,t in enumerate(order,1):
 header(f'CREATE TABLE / {t}',f'Table {i} of 16. Exact SHOW CREATE TABLE definition, wrapped for reading. Use create-tables.sql for copy/paste.')
 y=145
 lines=[]
 for raw in (s['ddl'][t]+';').splitlines():lines.extend(textwrap.wrap(raw,width=142,subsequent_indent='      ',replace_whitespace=False,drop_whitespace=False) or [''])
 for l in lines:
  if y>1120:
   end();header(f'CREATE TABLE / {t} (continued)','SQL definition continued.');y=145
  c.setFont('Courier',9);c.setFillColor(navy);c.drawString(45,H-y,l);y+=14
 end()
c.save()
r=PdfReader(out/'database-tables-and-relationships.pdf');assert len(r.pages)>=21
print({'pages':len(r.pages),'tables':len(s['tables']),'columns':len(s['columns']),'constraints':len(relations)})
