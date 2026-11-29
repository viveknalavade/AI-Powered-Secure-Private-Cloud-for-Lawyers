from pathlib import Path
from copy import deepcopy
import json, re
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_SHAPE, MSO_CONNECTOR
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
from pptx.oxml.xmlchemy import OxmlElement

ROOT=Path(__file__).resolve().parents[2]
SRC=Path('C:/Users/Vivek/Downloads/Kanvas-Project-With-Video (1).pptx')
prs=Presentation(SRC)
schema=json.loads((ROOT/'tmp/database/schema.json').read_text())
BG='0D101B'; WHITE='F2F3FC'; MUTE='A9B7CC'; TEAL='63E0DA'; LAV='B5A0FF'; PANEL='171F30'; BORDER='35445F'
def rgb(c): return RGBColor.from_string(c)
def shape(s,i):return next(x for x in s.shapes if x.shape_id==i)
def put(s,i,t,size=None):
 sh=shape(s,i);tf=sh.text_frame
 p=next((p for p in tf.paragraphs if p.runs),tf.paragraphs[0]); pp=deepcopy(p._p.pPr) if p._p.pPr is not None else None
 rp=deepcopy(p.runs[0]._r.rPr) if p.runs and p.runs[0]._r.rPr is not None else None
 tf.clear()
 for k,line in enumerate(t.split('\n')):
  p=tf.paragraphs[0] if k==0 else tf.add_paragraph()
  if pp is not None:p._p.insert(0,deepcopy(pp))
  r=p.add_run();r.text=line
  if rp is not None:r._r.insert(0,deepcopy(rp))
  r.font.name='Arial'
  if size:r.font.size=Pt(size)
 tf.word_wrap=True
 return sh
def delete(s,sh):
 for a in sh._element.iter():
  for k,v in list(a.attrib.items()):
   if k.endswith('}embed') or k.endswith('}link'):
    try:s.part.drop_rel(v)
    except KeyError:pass
 sh._element.getparent().remove(sh._element)
def clear(s,keep=()):
 for sh in list(s.shapes):
  if sh.shape_id not in keep:delete(s,sh)
 for t in list(s._element):
  if t.tag.endswith('}timing'):s._element.remove(t)
 s.background.fill.solid();s.background.fill.fore_color.rgb=rgb(BG)
def txt(s,x,y,w,h,t,fs=19,c=WHITE,b=False,align=None):
 sh=s.shapes.add_textbox(Inches(x),Inches(y),Inches(w),Inches(h));tf=sh.text_frame
 tf.margin_left=tf.margin_right=tf.margin_top=tf.margin_bottom=0;tf.word_wrap=True
 for k,line in enumerate(t.split('\n')):
  p=tf.paragraphs[0] if k==0 else tf.add_paragraph();p.text=line;p.font.name='Arial';p.font.size=Pt(fs);p.font.bold=b;p.font.color.rgb=rgb(c);p.space_after=Pt(6)
  if align is not None:p.alignment=align
 return sh
def head(s,n,title,sub=''):
 clear(s)
 txt(s,.65,.5,12,.69,title,33,b=True)
 if sub:txt(s,.67,1.3,12,.5,sub,16,c=MUTE)
 txt(s,12.4,7.04,.47,.23,f'{n:02}',12,c=MUTE)
def foot(s,t):txt(s,.73,6.76,11.9,.38,t,13.5,c=TEAL)
def box(s,x,y,w,h,title,body='',fs=17):
 sh=s.shapes.add_shape(MSO_SHAPE.RECTANGLE,Inches(x),Inches(y),Inches(w),Inches(h));sh.fill.solid();sh.fill.fore_color.rgb=rgb(PANEL);sh.line.color.rgb=rgb(BORDER)
 txt(s,x+.13,y+.1,w-.26,.35,title,fs,c=WHITE,b=True,align=PP_ALIGN.CENTER)
 if body:txt(s,x+.13,y+.52,w-.26,h-.56,body,12.5,c=MUTE,align=PP_ALIGN.CENTER)
 return (x,y,w,h)
def line(s,pts,label='',lx=0,ly=0,arrow=False):
 for (x,y),(a,b) in zip(pts,pts[1:]):
  sh=s.shapes.add_connector(MSO_CONNECTOR.STRAIGHT,Inches(x),Inches(y),Inches(a),Inches(b));sh.line.color.rgb=rgb(MUTE);sh.line.width=Pt(1.25)
 if arrow:
  e=OxmlElement('a:tailEnd');e.set('type','triangle');sh._element.spPr.get_or_add_ln().append(e)
 if label:txt(s,lx,ly,2.4,.3,label,13,c=TEAL,b=True,align=PP_ALIGN.CENTER)
def photo(s,name,x,y,w,h):
 from PIL import Image
 p=ROOT/'backend/target'/name
 im=Image.open(p);iw,ih=im.size
 factor=min(w/iw,h/ih);ww,hh=iw*factor,ih*factor
 s.shapes.add_picture(str(p),Inches(x+(w-ww)/2),Inches(y+(h-hh)/2),width=Inches(ww),height=Inches(hh))
def notes(s,t):s.notes_slide.notes_text_frame.text=t
def table(s,x,y,w,h,rows,widths=None,fs=15):
 sh=s.shapes.add_table(len(rows),len(rows[0]),Inches(x),Inches(y),Inches(w),Inches(h));tb=sh.table
 if widths:
  for col,v in zip(tb.columns,widths):col.width=Inches(v)
 for ri,row in enumerate(rows):
  for ci,v in enumerate(row):
   cell=tb.cell(ri,ci);cell.text=str(v);cell.fill.solid();cell.fill.fore_color.rgb=rgb(BORDER if ri==0 else PANEL)
   cell.margin_left=Inches(.12);cell.margin_right=Inches(.08);cell.margin_top=Inches(.06);cell.margin_bottom=Inches(.03)
   cell.vertical_anchor=MSO_ANCHOR.MIDDLE
   for p in cell.text_frame.paragraphs:p.font.name='Arial';p.font.size=Pt(fs);p.font.color.rgb=rgb(TEAL if ri==0 else WHITE);p.font.bold=ri==0
 return sh
def schema_slide(n,title,tables,fields,rules,takeaway):
 s=prs.slides[n-1]
 # Preserve the paired-content geometry and headings of the source database slides.
 head(s,n,title,'Selected schema fields • exact table definitions are included in speaker notes')
 txt(s,.73,1.98,5.8,.4,'FIELDS AND DATA TYPES',19,c=LAV,b=True)
 txt(s,7,1.98,5.5,.4,'PURPOSE AND CONSTRAINTS',19,c=TEAL,b=True)
 rows=[['Column','Type / key']]
 for t,col in fields:
  c=next(c for c in schema['columns'] if c[0]==t and c[1]==col)
  typ=c[2]
  if len(typ)>25:typ='ENUM' if typ.startswith('enum') else typ
  key='PK' if c[4]=='PRI' else ('UNIQUE' if c[4]=='UNI' else '')
  display=col
  if title.startswith('System tables'):
   display={'admin_activity':'Audit','admin_control':'Control','id_sequences':'IDs','flyway_schema_history':'Flyway'}[t]+': '+col
  if title.startswith('Profiles') and col in ['user_id','account_role']:display='Common: '+col
  rows.append([display,typ+((' • '+key) if key else '')])
 table(s,.73,2.48,5.85,3.95,rows,[3.3,2.55],fs=14.5)
 txt(s,7,2.52,5.45,3.95,'\n\n'.join(rules),20)
 foot(s,takeaway)
 notes(s,'Explain: '+takeaway+'\n\n'+'\n\n'.join(schema['ddl'][t] for t in tables)+'\nSource: read-only MySQL schema export, tmp/database/schema.json. Selected columns only on slide; the exact CREATE TABLE statements above are the full definition.')

# In-place edits retain the provided presentation's typography, theme, layouts and narrative rhythm.
s=prs.slides[0]
for sh in list(s.shapes):
 if sh.shape_type==13:delete(s,sh)
s.background.fill.solid();s.background.fill.fore_color.rgb=rgb(BG)
put(s,4,'SECURE LAWYER CLOUD',23)
put(s,5,'Your case.\nYour lawyer.\nOne secure workspace.',36)
put(s,6,'AI-powered case support with Java, Spring Boot and MySQL',20)
photo(s,'phase14-client-desktop.png',7.8,1.45,4.9,4.9)
txt(s,8,6.46,4.6,.3,'Actual application • synthetic test data',12,c=MUTE)
notes(s,'Project: AI-Powered Secure Private Cloud for Lawyers. This is the existing Java/Spring Boot project, not the Django/React architecture shown in the reference PDF. Current deployment is local; cloud deployment is future work. Screenshot uses synthetic test data.')
s=prs.slides[1]
for i,t in {16:'What we will cover',2:'The problem, the working application and the database behind it',5:'Project overview',6:'Problem, users and main features',8:'System design',9:'Relationships, ER and data flow',11:'Database',12:'All 16 tables and their purpose',14:'Demonstration',15:'Security, future scope and conclusion'}.items():put(s,i,t)
s=prs.slides[2]
for i,t in {7:'What the project does',2:'A private workspace connecting clients with lawyers',4:'Manage a legal case\nfrom one place',5:'Find a lawyer\nSubmit a case\nShare documents\nTrack progress',6:'Clients share case details and evidence.\nLawyers review assigned cases and use AI support.\nAdministrators manage accounts and verification.'}.items():put(s,i,t)
s=prs.slides[3]
for i,t in {12:'Problem and solution',2:'Legal work needs organized records and controlled access',4:'THE PROBLEM',5:'OUR SOLUTION',6:'Case details are scattered',7:'Evidence is difficult to organize',8:'Progress is hard to follow',9:'One case workspace',10:'Encrypted document storage',11:'History, meetings and notifications'}.items():put(s,i,t)
s=prs.slides[4]
put(s,6,'Three roles, clear responsibilities',31);put(s,2,'Client → submits the case\nLawyer → reviews the case\nAdmin → verifies profiles',25)
put(s,3,'Each role has its own dashboard.\nCase content is restricted to the client and assigned lawyer.',20)
for sh in list(s.shapes):
 if sh.shape_type==13:delete(s,sh)
photo(s,'phase14-lawyer-desktop.png',6.9,1.9,5.55,4.65)
txt(s,7,6.64,5,.25,'Lawyer dashboard • synthetic test data',11,c=MUTE)
s=prs.slides[5]
for i,t in {16:'Key features',2:'The application supports six main activities',4:'Lawyer discovery',5:'Search, filter and compare professional profiles',6:'Case management',7:'Submit, accept or reject; track case history',8:'Document management',9:'Upload and retrieve encrypted case evidence',10:'AI assistance',11:'Case insights and document questions with sources',12:'Meeting coordination',13:'Propose meetings and handle client responses',14:'Role-based administration',15:'Verify lawyer profiles and manage accounts'}.items():put(s,i,t)

# Relationship terminology: maximum-cardinality labels; optionality is explained in words.
s=prs.slides[6];head(s,7,'Relationships made simple','Read the relationship from the first table to the second table. M means many.')
examples=[('1:1','users','clients','One client profile belongs to one user account.'),('1:M','clients','legal_cases','One client can submit many cases.'),('M:1','legal_cases','lawyers','Many cases can belong to one lawyer.'),('M:N','clients','lawyers','Clients and lawyers connect through legal_cases.')]
for k,(card,a,b,exp) in enumerate(examples):
 y=2+k*1.08;txt(s,.73,y+.11,1,.35,card,25,c=LAV,b=True)
 box(s,2,y,2.5,.62,a,fs=18);box(s,6.35,y,2.65,.62,b,fs=18)
 line(s,[(4.5,y+.31),(6.35,y+.31)])
 txt(s,9.3,y,3.1,.78,exp,16)
 txt(s,4.53,y-.02,1.8,.32,'via cases' if card=='M:N' else card,14,c=TEAL,align=PP_ALIGN.CENTER)
foot(s,'These labels show maximum relationships. A new account may have no cases yet; a user has only its matching role profile.')
notes(s,'1:1: each client profile links to exactly one user; UNIQUE(user_id) prevents two client profiles for that user. Non-client users do not have a client profile. 1:M and M:1 are the same relationship read in opposite directions. M:N is conceptual: clients may engage different lawyers across different cases, while a lawyer may serve different clients. legal_cases contains client_id and lawyer_id; there is no direct many-to-many foreign key. M means many, and does not require existing child rows.')
s=prs.slides[7];head(s,8,'ER diagram: accounts and cases','Actual table names • PK = primary key • FK = foreign key • labels show maximum cardinality')
box(s,5.05,1.95,3.1,.78,'users','PK id • role')
line(s,[(6.6,2.73),(6.6,2.98)])
line(s,[(2.55,2.98),(10.65,2.98)])
for x,t in [(1,'clients'),(5.05,'lawyers'),(9.1,'admins')]:
 line(s,[(x+1.55,2.98),(x+1.55,3.45)])
 txt(s,x+.7,3.05,1.7,.25,'1:1',13,c=TEAL,align=PP_ALIGN.CENTER)
 box(s,x,3.45,3.1,.95,t,'PK id • FK user_id + account_role')
line(s,[(2.55,4.4),(2.55,4.92),(5.05,4.92)])
txt(s,2.85,4.56,1.9,.3,'1:M',15,c=TEAL)
line(s,[(6.6,4.4),(6.6,4.8)]);txt(s,6.78,4.46,1,.3,'1:M',15,c=TEAL)
box(s,5.05,4.8,3.1,1.05,'legal_cases','PK id\nFK client_id • FK lawyer_id')
txt(s,9.15,4.8,3.2,1.2,'Client ↔ Lawyer: M:N\nImplemented through cases.\nEach case has one of each.',17,c=TEAL)
txt(s,.8,6.1,11.8,.5,'A user has one matching role profile. A client or lawyer may have no cases when first registered.',15,c=MUTE)
notes(s,'This is the account-and-case section of the physical ER diagram. Slide 22 shows all remaining enforced links. Profile links are composite foreign keys (user_id, account_role) to users(id, role). user_id is UNIQUE in each profile table. Both legal_cases.client_id and lawyer_id are NOT NULL. Every case belongs to one client and one lawyer; each participant can have many cases. Optionality is explained in words, as requested.')

s=prs.slides[8];head(s,9,'Data flow diagram: context','Level 0 • the whole application is represented by one process')
box(s,.7,2,2.25,.7,'CLIENT');box(s,.7,4.65,2.25,.7,'LAWYER');box(s,10.35,2,2.25,.7,'ADMIN');box(s,10.35,4.65,2.25,.7,'AI PROVIDER')
sh=s.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE,Inches(4.9),Inches(3),Inches(3.5),Inches(1.5));sh.fill.solid();sh.fill.fore_color.rgb=rgb(PANEL);sh.line.color.rgb=rgb(TEAL)
txt(s,5.12,3.33,3.05,.82,'0. Secure Lawyer\nCloud',24,b=True,align=PP_ALIGN.CENTER)
flows=[([(2.95,2.22),(4.9,3.25)],'Case details / evidence',2.9,1.91), ([(4.9,3.6),(2.95,2.57)],'Status / meeting updates',2.7,2.75), ([(2.95,4.87),(4.9,4.1)],'Decisions / AI requests',2.75,4.44), ([(4.9,4.4),(2.95,5.2)],'Assigned cases / insights',2.7,5.26), ([(10.35,2.2),(8.4,3.24)],'Verification / account actions',8.03,1.91), ([(8.4,3.56),(10.35,2.6)],'Profiles / activity records',8.25,2.75), ([(8.4,4.1),(10.35,4.85)],'Permitted text / question',8.2,4.42), ([(10.35,5.22),(8.4,4.4)],'Generated response',8.35,5.34)]
for pts,l,x,y in flows:line(s,pts,l,x,y,True)
foot(s,'External AI is optional and requires private configuration. All case-data access is checked by the application.')
notes(s,'Explain: rectangles are external entities. The rounded box is the whole application. Arrows are named data flows, not database relationships. Clients send cases and documents and receive progress. Lawyers send decisions and questions and receive assigned work. Administrators manage accounts and verification; they do not receive private case content. If enabled, an external provider receives permitted text and returns generated content. Internal data stores are intentionally omitted from this context diagram.')
s=prs.slides[9];head(s,10,'Data flow diagram: main processes','Level 1 overview • selected major flows • D1–D5 are logical data stores, not extra tables')
rows=[('Client / lawyer / admin','1. Authenticate & manage profiles','D1 Accounts','Credentials / edits','Account data'),('Client / assigned lawyer','2. Manage cases & documents','D2 Cases + files + history','Case / evidence','Case records'),('Assigned lawyer','3. Generate AI assistance','D3 Summaries + indexes','AI request','Encrypted AI state'),('Client / assigned lawyer','4. Coordinate meetings & alerts','D4 Meetings + notifications','Meeting response','Meeting / alert data'),('Administrator','5. Verify & administer accounts','D1 Accounts + D5 Admin records','Admin action','Profile / audit data')]
for k,(actor,proc,store,request,data) in enumerate(rows):
 y=1.99+k*.95
 box(s,.65,y,2.4,.56,actor,fs=12.5)
 sh=s.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE,Inches(4.7),Inches(y),Inches(3.7),Inches(.56));sh.fill.solid();sh.fill.fore_color.rgb=rgb(PANEL);sh.line.color.rgb=rgb(TEAL)
 txt(s,4.83,y+.11,3.44,.38,proc,14,b=True,align=PP_ALIGN.CENTER)
 line(s,[(12.67,y),(10.02,y),(10.02,y+.56),(12.67,y+.56)])
 txt(s,10.1,y+.12,2.5,.35,store,12.5,b=True,align=PP_ALIGN.CENTER)
 line(s,[(3.05,y+.16),(4.7,y+.16)],arrow=True);line(s,[(4.7,y+.4),(3.05,y+.4)],arrow=True)
 txt(s,3.07,y-.23,1.62,.28,request,10.5,c=TEAL,align=PP_ALIGN.CENTER)
 txt(s,3.07,y+.58,1.62,.2,'Result / status',10,c=MUTE,align=PP_ALIGN.CENTER)
 line(s,[(8.4,y+.16),(10.02,y+.16)],arrow=True);line(s,[(10.02,y+.4),(8.4,y+.4)],arrow=True)
 txt(s,8.41,y-.23,1.6,.29,data,10.5,c=TEAL,align=PP_ALIGN.CENTER)
 txt(s,8.41,y+.58,1.6,.22,'Stored data',10,c=MUTE,align=PP_ALIGN.CENTER)
foot(s,'Other flows: process 3 reads case text from D2 and calls the AI provider; process 4 reads case context from D2.')
notes(s,'D1 includes users, clients, lawyers and admins. D2 includes legal_cases, case_history, documents and encrypted files on disk. D3 includes case_summaries and case_document_indexes. D4 includes meetings and notifications. D5 includes admin_activity and admin_control. Stores are logical groupings, not additional tables. Incoming entity requests and outgoing results are separate arrows. Process 2 also supplies case text and permitted document content to process 3 and case context to process 4; these internal dependencies are explained here to keep the overview readable. Admin actions can update D1 and write D5. AI questions are initiated by the assigned lawyer; the client can access permitted case insight results.')
s=prs.slides[10]
for sh in list(s.shapes):
 if sh.shape_type==13:delete(s,sh)
for i,t in {10:'Database creation',2:'MySQL 8 • secure_lawyer_cloud • versioned Flyway migrations',5:'16',6:'physical tables',7:'17',8:'foreign-key constraints',9:'Schema changes are applied through versioned migrations.'}.items():put(s,i,t)
table(s,.73,2.4,7.65,2.85,[['Group','Tables'],['Accounts','users, clients, lawyers, admins'],['Case workspace','legal_cases, documents, case_history'],['AI + coordination','case_summaries, case_document_indexes, meetings, notifications'],['Review + system','lawyer_reviews, admin_activity, admin_control, id_sequences, flyway_schema_history']],[1.7,5.95],fs=14)
notes(s,'There are 16 physical tables, including Flyway metadata and system support tables. The schema has 17 foreign-key constraints; composite constraints contain multiple column mappings and must not be counted as separate constraints. Schema source: tmp/database/schema.json. No user records or credentials are included in this presentation.')
schema_slide(12,'Users: common login identity',['users'],[('users',c) for c in ['id','full_name','email','phone','password_hash','role','token_version','version']],['Stores login identity for all three roles.','Email is unique. The password is stored as a hash.','version supports optimistic locking; token_version supports token invalidation.'],'The users table stores common identity; profile tables store role-specific details.')
schema_slide(13,'Profiles: clients, lawyers and admins',['clients','lawyers','admins'],[('clients','user_id'),('clients','account_role'),('lawyers','bar_registration_number'),('lawyers','specialization'),('lawyers','years_of_experience'),('lawyers','verification_status'),('lawyers','available'),('lawyers','consultation_fee')],['Each profile has a unique user_id.','Composite FK: (user_id, account_role) → users(id, role).','Lawyer profiles store professional details, verification and availability.'],'users → clients, lawyers or admins is 1:1 for the matching role profile.')
schema_slide(14,'Legal cases: the central record',['legal_cases'],[('legal_cases',c) for c in ['id','client_id','lawyer_id','title','category','incident_date','location','status']],['Stores the case description and selected participants.','client_id and lawyer_id reference their profile tables.','A client and lawyer may share multiple cases; each case has its own history.'],'Client → Cases is 1:M. Cases → Lawyer is M:1. Client ↔ Lawyer is M:N through cases.')
schema_slide(15,'Documents: evidence and storage metadata',['documents'],[('documents',c) for c in ['id','case_id','uploaded_by','original_file_name','storage_name','file_size','checksum','nonce']],['case_id links the document to its case. uploaded_by references clients.','File bytes are encrypted on disk; MySQL stores metadata and encryption information.','Downloads require case ownership checks. The original file bytes are preserved.'],'Case → Documents is 1:M. Client → uploaded Documents is 1:M.')
schema_slide(16,'Case history: traceable status changes',['case_history'],[('case_history',c) for c in ['id','case_id','actor_id','status','note','created_at','updated_at','version']],['Records status events and the user who performed the action.','case_id references legal_cases; actor_id references users.','Clients and assigned lawyers can follow the case timeline.'],'Case → History is 1:M. User → recorded History events is 1:M.')
schema_slide(17,'Case summaries: saved AI insights',['case_summaries'],[('case_summaries',c) for c in ['id','case_id','state','source_hash','encrypted_result','nonce','key_id','model']],['UNIQUE(case_id) keeps one summary-state record per case.','Tracks generation state and source changes.','Stores encrypted output and model information; AI supports human review.'],'Case → Summary is 1:1; the record may be absent before generation is requested.')
s=prs.slides[17];head(s,18,'System architecture and document Q&A','Java 21 + Spring Boot • MySQL • encrypted file storage • optional Gemini / OpenAI provider')
box(s,.75,2,3.4,.95,'WEB FRONTEND','HTML, CSS, JavaScript, Bootstrap')
box(s,5,2,3.4,.95,'SPRING BOOT API','JWT + role and case ownership checks')
line(s,[(4.15,2.48),(5,2.48)],arrow=True)
box(s,9.2,2,3.4,.95,'PERSISTENCE','MySQL + AES-GCM encrypted files')
line(s,[(8.4,2.48),(9.2,2.48)],arrow=True)
stages=[('Extract + split','Read supported case documents'),('Index','Save encrypted retrieval index'),('Retrieve + ask','Select relevant source excerpts'),('Answer + sources','Return grounded response')]
for k,(t,b) in enumerate(stages):
 x=.75+k*3.15;box(s,x,4.22,2.72,1.18,t,b,fs=17)
 if k<3:line(s,[(x+2.72,4.8),(x+3.15,4.8)],arrow=True)
txt(s,.8,3.42,11.8,.4,'RAG = retrieve relevant document content before generating an answer.',22,c=TEAL)
txt(s,.8,5.87,11.8,.62,'case_document_indexes: PK/FK case_id • state • source_hash • embedding_model • encrypted_index',16)
foot(s,'Case → document index is 1:1. The index may be absent until prepared; AI availability depends on configuration.')
notes(s,schema['ddl']['case_document_indexes']+'\n\nArchitecture source: README and docs/phase-6.md, docs/phase-8.md, docs/phase-9.md. RAG means retrieval-augmented generation. One index state row per case is enforced by case_id as primary key and foreign key. The provider is external and configured privately. Do not claim legally correct predictions or autonomous decisions. Schema is not an index row per document.')
schema_slide(19,'Meetings: case-based coordination',['meetings'],[('meetings',c) for c in ['id','case_id','starts_at','ends_at','type','status','destination','response_note']],['Every meeting references one case.','Supports online/offline meeting details and client responses.','Online destination is a meeting link; embedded video calling is not implemented.'],'Case → Meetings is 1:M. Meeting participants are obtained from the case.')
schema_slide(20,'Notifications: private in-app updates',['notifications'],[('notifications',c) for c in ['id','recipient_id','case_id','meeting_id','event_key','type','message','read_at']],['recipient_id references users; case_id references legal_cases.','read_at records when a notification is read.','meeting_id stores a reference value, but has no declared database foreign key.'],'User → Notifications is 1:M. Case → Notifications is 1:M; a case link can be absent.')
schema_slide(21,'Lawyer reviews: schema and current limit',['lawyer_reviews'],[('lawyer_reviews',c) for c in ['id','lawyer_id','client_id','case_id','rating','comment','created_at']],['UNIQUE(case_id) permits at most one review per case.','The composite case FK checks that the client and lawyer match the case.','Review submission is blocked until a completed-case workflow is implemented.'],'Client → Reviews and Lawyer → Reviews are 1:M. Case → Review is 1:1 when a review exists.')
s=prs.slides[21];head(s,22,'ER relationship reference: remaining links','Continuation of slide 8 • each row groups enforced database relationships')
relrows=[['Parent table','Related table','Type'],['legal_cases','documents, case_history, meetings, notifications','1:M each'],['legal_cases','case_summaries, case_document_indexes, lawyer_reviews','1:1 each'],['clients','documents (uploaded_by), lawyer_reviews','1:M each'],['lawyers','lawyer_reviews','1:M'],['users','case_history (actor_id), notifications (recipient_id)','1:M each']]
table(s,.73,2,11.85,3.38,relrows,[2.6,7.45,1.8],fs=16)
txt(s,.8,5.67,11.8,.72,'No declared FKs: admin_activity, admin_control, id_sequences, flyway_schema_history.\nThe review → case FK also includes client_id and lawyer_id to enforce matching participants.',16,c=MUTE)
foot(s,'1:1 child records may be absent. 1:M means a parent may have many children; it does not require existing rows.')
notes(s,'Slides 8 and 22 cover all 17 foreign-key constraints: three profile links, two case-participant links, seven case-child links, and five additional links from clients/lawyers/users. documents.uploaded_by references clients, not users. notifications.meeting_id has no FK. admin_activity.actor_id and target_id have no FK. Do not invent physical relationships merely because a field is named id. Summary and review case_id are UNIQUE; document-index case_id is the PK. Full constraints: output/database/create-tables.sql.')
schema_slide(23,'System tables: audit, counters and migrations',['admin_activity','admin_control','id_sequences','flyway_schema_history'],[('admin_activity','actor_id'),('admin_activity','action'),('admin_activity','reason'),('admin_control','id'),('id_sequences','prefix'),('id_sequences','next_value'),('flyway_schema_history','version'),('flyway_schema_history','success')],['admin_activity records administrative actions; admin_control supports serialized admin changes.','id_sequences allocates readable prefixed identifiers.','flyway_schema_history tracks applied migrations and their status.'],'These four support tables have no declared foreign keys in the current schema.')
s=prs.slides[23]
for i,t in {12:'Advantages and safeguards',2:'Practical benefits of the implemented design',5:'One organized workspace for cases, evidence and meetings',7:'Role checks and case ownership restrict private content',9:'Encrypted file storage and hashed login passwords',11:'Database constraints keep linked records consistent'}.items():put(s,i,t)
s=prs.slides[24]
for i,t in {12:'Future scope',2:'Planned improvements — these features are not yet implemented',5:'Completed-case workflow, followed by eligible reviews',7:'Document authenticity verification and digital signatures',9:'Production hosting, TLS, backup and recovery operations',11:'Password recovery, stronger authentication and mobile apps'}.items():put(s,i,t)
s=prs.slides[25]
for i,t in {6:'Conclusion',2:'A working legal case workspace with clear access boundaries',4:'Connect clients and lawyers.\nKeep case records organized.\nUse AI to support human review.',5:'Java + Spring Boot + MySQL\n16 tables supporting identity, cases, evidence, AI and coordination.'}.items():put(s,i,t)
s=prs.slides[26];head(s,27,'Application demonstration','A short, explainable workflow using synthetic test data')
photo(s,'phase14-client-desktop.png',.75,1.95,5.7,3.96);photo(s,'phase14-lawyer-desktop.png',6.88,1.95,5.7,3.96)
txt(s,.85,6.07,11.7,.65,'Register → Admin verifies lawyer → Client selects lawyer → Submit case\nUpload evidence → Lawyer reviews → AI assistance / meeting coordination',19,c=TEAL,align=PP_ALIGN.CENTER)
notes(s,'Use synthetic demonstration data only. Follow the packaged application verification and availability rules when selecting a lawyer. Explain each role separately. Do not show credentials or private keys. AI demo needs working private provider configuration and quota; if unavailable, explain the saved architecture and UI rather than claim a live response.')
s=prs.slides[27];head(s,28,'Thank you')
txt(s,.75,2.45,11.8,1.25,'Questions & discussion',44,b=True)
txt(s,.8,4.08,11.5,1.18,'Secure Lawyer Cloud\nAI-powered support. Human legal judgment.',25,c=TEAL)
txt(s,.8,6.13,11.4,.48,'Built with Java, Spring Boot, MySQL and a responsive web interface.',18,c=MUTE)

# Straight parallel data flows keep labels clear of connectors in the context diagram.
s=prs.slides[8];head(s,9,'Data flow diagram: context','Level 0 • the whole application is represented by one process')
for x,y,name in [(.65,2.7,'CLIENT'),(.65,4.15,'LAWYER'),(10.43,2.7,'ADMIN'),(10.43,4.15,'AI PROVIDER')]:
 box(s,x,y,2.25,.95,name,fs=19)
sh=s.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE,Inches(5.05),Inches(2.7),Inches(3.2),Inches(2.4));sh.fill.solid();sh.fill.fore_color.rgb=rgb(PANEL);sh.line.color.rgb=rgb(TEAL)
txt(s,5.2,3.27,2.9,1.15,'0. Secure Lawyer\nCloud',25,b=True,align=PP_ALIGN.CENTER)
for a,b,y in [(2.9,5.05,2.95),(5.05,2.9,3.4),(2.9,5.05,4.4),(5.05,2.9,4.85),(10.43,8.25,2.95),(8.25,10.43,3.4),(8.25,10.43,4.4),(10.43,8.25,4.85)]:line(s,[(a,y),(b,y)],arrow=True)
for x,y,label in [(2.94,2.36,'Case details / evidence'),(2.94,3.46,'Status / meeting updates'),(2.94,4.01,'Decisions / AI requests'),(2.94,4.94,'Assigned cases / insights'),(8.29,2.33,'Verification / account actions'),(8.29,3.46,'Profiles / activity records'),(8.29,4.01,'Permitted text / question'),(8.29,4.94,'Generated response')]:
 txt(s,x,y,2.07,.38,label,12,c=TEAL,b=True,align=PP_ALIGN.CENTER)
foot(s,'External AI is optional and requires private configuration. All case-data access is checked by the application.')

# Strip inherited unrelated source notes and assign useful explanations to every slide.
for i,s in enumerate(prs.slides,1):
 if i not in [1,7,8,9,10,11,12,13,14,15,16,17,18,19,20,21,22,23,27]:
  content='\n'.join(sh.text for sh in s.shapes if sh.has_text_frame)
  notes(s,'Presentation explanation:\n'+content+'\n\nSource: project README.md and phase guides in docs/. Screenshots, if present, show synthetic test data. Future features are identified explicitly; no credentials or private user records are included.')
prs.core_properties.title='Secure Lawyer Cloud — Project Presentation'
prs.core_properties.subject='Java / Spring Boot / MySQL legal case management project'
prs.core_properties.author='Secure Lawyer Cloud Project'
prs.core_properties.keywords='ER diagram, DFD, 1:1, 1:M, M:1, M:N, 16 database tables'
out=ROOT/'tmp/project-ppt/candidate.pptx';prs.save(out)
# Data checks are independent of the presentation text and based on exported schema metadata.
assert len(schema['tables'])==16
assert len({r[-1] for r in schema['fks']})==17
assert len(prs.slides)==28
assert (prs.slide_width,prs.slide_height)==(12192000,6858000)
bad=re.compile(r'PLAYWISE|gaming|game library|0\.\.1|0\.\.N|0 to 1',re.I)
for i,s in enumerate(prs.slides,1):
 for sh in s.shapes:
  if sh.has_text_frame:assert not bad.search(sh.text),(i,sh.text)
print(f'Built {out}; 28 slides; 16 actual tables; 17 FK constraints.')
