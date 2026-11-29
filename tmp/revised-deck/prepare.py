from pathlib import Path
import json,re,textwrap,xml.etree.ElementTree as ET
R=Path.cwd();S=json.loads(Path('tmp/database/schema.json').read_text());order=['users','clients','lawyers','admins','legal_cases','documents','case_history','case_summaries','case_document_indexes','meetings','notifications','lawyer_reviews','admin_activity','admin_control','id_sequences','flyway_schema_history']
selected={
'users':['id','full_name','email','phone','password_hash','role','active'],
'clients':['id','user_id','account_role','address','city','state'],
'lawyers':['id','user_id','bar_registration_number','specialization','years_of_experience','verification_status','available','consultation_fee'],
'admins':['id','user_id','account_role'],
'legal_cases':['id','client_id','lawyer_id','title','description','status','submission_key'],
'documents':['id','case_id','uploaded_by','original_file_name','storage_name','file_size','nonce','key_id'],
'case_history':['id','case_id','actor_id','status','note','created_at'],
'case_summaries':['id','case_id','request_key','state','started_at','encrypted_result','nonce','key_id'],
'case_document_indexes':['case_id','state','request_key','started_at','encrypted_index','nonce','key_id'],
'meetings':['id','case_id','starts_at','ends_at','type','status','destination'],
'notifications':['id','recipient_id','case_id','meeting_id','message','read_at'],
'lawyer_reviews':['id','case_id','client_id','lawyer_id','rating','comment'],
'admin_activity':['id','actor_id','target_id','action','reason','created_at'],
'admin_control':['id'],'id_sequences':['prefix','next_value'],
'flyway_schema_history':['installed_rank','version','description','type','script','installed_on','success']}
# Full, constraint-compatible fictional data; never read or export private records.
now="'2026-09-21 09:00:00'";uuid="'550e8400-e29b-41d4-a716-446655440000'"
hashval="'$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy'"
records={
'users':dict(id="'UI_001'",full_name="'Tejas Demo'",email="'tejas@example.test'",phone='9876543210',password_hash='@demo_hash',role="'CLIENT'",created_at='@now',updated_at='@now'),
'clients':dict(id="'CI_101'",user_id="'UI_001'",city="'Pune'",state="'Maharashtra'",created_at='@now',updated_at='@now'),
'lawyers':dict(id="'LI_01'",user_id="'UI_002'",bar_registration_number="'DEMO/BAR/001'",specialization="'Civil Law'",years_of_experience='5',verification_status="'VERIFIED'",available='1',created_at='@now',updated_at='@now'),
'admins':dict(id="'AI_01'",user_id="'UI_003'",created_at='@now',updated_at='@now'),
'legal_cases':dict(id="'CA_001'",client_id="'CI_101'",lawyer_id="'LI_01'",submission_key=uuid,title="'Marker dispute - demo'",category="'General'",description="'Fictional classroom complaint.'",location="'Pune classroom'",status="'ACCEPTED'",created_at='@now',updated_at='@now'),
'documents':dict(id="'DI_001'",case_id="'CA_001'",uploaded_by="'CI_101'",original_file_name="'statement.pdf'",storage_name="'demo-evidence.enc'",media_type="'application/pdf'",file_size='2048',checksum="SHA2('demo',256)",nonce="UNHEX('00112233445566778899aabb')",key_id="'demo-key'",created_at='@now',updated_at='@now'),
'case_history':dict(id="'CHI_001'",case_id="'CA_001'",actor_id="'UI_002'",status="'ACCEPTED'",note="'Accepted for initial review.'",created_at='@now',updated_at='@now'),
'case_summaries':dict(id="'CSI_001'",case_id="'CA_001'",request_key=uuid,state="'RUNNING'",started_at='@now',created_at='@now',updated_at='@now'),
'case_document_indexes':dict(case_id="'CA_001'",state="'RUNNING'",request_key=uuid,started_at='@now'),
'meetings':dict(id="'MI_001'",case_id="'CA_001'",request_key=uuid,starts_at="'2026-09-22 10:00:00'",ends_at="'2026-09-22 10:30:00'",type="'ONLINE'",status="'PROPOSED'",destination="'https://meet.example.test/demo'",created_at='@now',updated_at='@now'),
'notifications':dict(id="'NI_001'",recipient_id="'UI_001'",case_id="'CA_001'",meeting_id="'MI_001'",event_key="'demo-meeting-proposed'",type="'MEETING_PROPOSED'",message="'A meeting has been proposed.'",created_at='@now',updated_at='@now'),
'lawyer_reviews':dict(id="'RI_001'",case_id="'CA_002'",client_id="'CI_101'",lawyer_id="'LI_01'",rating='5',comment="'Clear explanation - demo.'",created_at='@now',updated_at='@now'),
'admin_activity':dict(id="'ADI_001'",actor_id="'UI_003'",target_id="'UI_002'",action="'VERIFY_LAWYER'",reason="'Demo credential check.'",created_at='@now',updated_at='@now'),
'admin_control':dict(id='1'),'id_sequences':dict(prefix="'UI_'",next_value='4'),
'flyway_schema_history':dict(installed_rank='12',version="'12'",description="'compact ids and indian phones'",type="'JDBC'",script="'db.migration.V12__compact_ids_and_indian_phones'",installed_by="'demo_migration'",execution_time='1440',success='1')}
notes={
'users':'One shared identity supports every account role.', 'clients':'UNIQUE(user_id) allows one client profile per matching user.', 'lawyers':'Experience, specialization and approval support lawyer discovery.', 'admins':'The role link requires an ADMIN user account.', 'legal_cases':'Each case links one client with one lawyer.', 'documents':'Metadata stays in MySQL; encrypted evidence stays in file storage.', 'case_history':'A case can have many recorded status events.', 'case_summaries':'One current summary-state row per case.', 'case_document_indexes':'The case ID is both the primary key and a foreign key.', 'meetings':'Case-linked appointments support online or offline meetings.', 'notifications':'One recipient can receive many private case updates.', 'lawyer_reviews':'One review per case; all participants must match.', 'admin_activity':'Audit references are stored without declared foreign keys.', 'admin_control':'A single row coordinates sensitive administrator operations.', 'id_sequences':'Locked counters allocate readable IDs such as UI_001.', 'flyway_schema_history':'Flyway writes migration history automatically.'}
def ins(t,d):return 'INSERT INTO '+t+'\n  ('+', '.join(d)+')\nVALUES\n  ('+', '.join(d.values())+');'
def fmt(s,width=51):
 out=[]
 for line in s.splitlines():out+=textwrap.wrap(line,width=width,subsequent_indent='   ',break_long_words=False,break_on_hyphens=False,replace_whitespace=False) or ['']
 return '\n'.join(out)
slides=[]
for t in order:
 ddl=S['ddl'][t];lines=[]
 for line in ddl.splitlines()[1:-1]:
  m=re.match(r'\s*`([^`]+)`',line)
  if m and m[1] in selected[t]:
   line=line.strip().rstrip(',').replace('`','');line=re.sub(r'\b(varchar|bigint|int|tinyint|text|datetime|decimal|mediumblob|varbinary)\b',lambda m:m[0].upper(),line)
   line=re.sub(r'\benum\b','ENUM',line)
   lines.append('  '+line)
 lines+=['  PRIMARY KEY ('+('case_id' if t=='case_document_indexes' else 'prefix' if t=='id_sequences' else 'installed_rank' if t=='flyway_schema_history' else 'id')+')']
 createsql='CREATE TABLE '+t+' (\n'+',\n'.join(lines)+'\n);'
 # INSERT SET is valid MySQL and keeps long values out of crowded multi-column lists.
 d=records[t];insertsql='INSERT INTO '+t+' SET\n'+',\n'.join('  '+k+' = '+v for k,v in d.items())+';'
 if t=='flyway_schema_history':insertsql="SELECT installed_rank, version,\n       description, type, success\nFROM flyway_schema_history\nORDER BY installed_rank;\n\n-- Example migration result:\n-- 12 | 12 | compact ids...\n-- JDBC | success = 1"
 if t=='id_sequences':insertsql="INSERT INTO id_sequences\n  (prefix, next_value) VALUES\n  ('UI_',4), ('CI_',102),\n  ('LI_',2), ('AI_',2),\n  ('CA_',3), ('DI_',2);"
 slides.append(dict(table=t,create=fmt(createsql),insert=fmt(insertsql),caption=notes[t],notes='Schema excerpt for presentation; exact complete DDL is supplied separately. Fictional sample values, not live database records. '+('Review uses a separate fictional closed case CA_002; this does not claim the current UI exposes a completed-case review flow.' if t=='lawyer_reviews' else '')+('File metadata fixture only; no real ciphertext or usable uploaded file is represented.' if t=='documents' else '')))
Path('tmp/revised-deck/tables.json').write_text(json.dumps(slides,indent=2))
# Supporting full-schema sample SQL, restricted to a dedicated example schema.
sql=['-- Fictional classroom dataset. Run only in an empty demonstration database.','-- Never run this against secure_lawyer_cloud. No real records or secrets are included.','CREATE DATABASE IF NOT EXISTS lexcore_presentation_demo CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;','USE lexcore_presentation_demo;']
creation=['users','clients','lawyers','admins','legal_cases','documents','case_history','case_summaries','case_document_indexes','meetings','notifications','lawyer_reviews','admin_activity','admin_control','id_sequences','flyway_schema_history']
sql += [S['ddl'][t]+';' for t in creation]
sql += ['SET @now = '+now+';','SET @demo_hash = '+hashval+';']
for t in creation:
 sql.append(ins(t,records[t]))
 if t=='users':
  for id,name,role in [('UI_002','Lawyer Demo','LAWYER'),('UI_003','Admin Demo','ADMIN')]:
   d=records[t].copy();d.update(id="'"+id+"'",full_name="'"+name+"'",email="'"+role.lower()+"@example.test'",role="'"+role+"'");sql.append(ins(t,d))
 if t=='legal_cases':
  d=records[t].copy();d.update(id="'CA_002'",submission_key="'550e8400-e29b-41d4-a716-446655440001'",title="'Closed matter - SQL fixture'",status="'CLOSED'");sql.append(ins(t,d))
 if t=='id_sequences':
  for prefix,num in [('CI_',102),('LI_',2),('AI_',2),('CA_',3),('DI_',2),('CHI_',2),('CSI_',2),('MI_',2),('NI_',2),('RI_',2),('ADI_',2)]:sql.append(ins(t,dict(prefix="'"+prefix+"'",next_value=str(num))))
Path('output/presentation/revised/Illustrative-Database-Examples.sql').write_text('\n\n'.join(sql))
# SVGs become editable slide shapes, preserving exact diagram content.
for k in ['01_Conceptual-ER-Diagram','02_Database-ER-Diagram']:
 el=ET.fromstring(Path('output/presentation/er-diagrams/'+k+'.svg').read_text());nodes=[]
 for e in el:
  tag=e.tag.rsplit('}',1)[-1];nodes.append(dict(tag=tag,attrs=e.attrib,text=e.text or ''))
 Path('tmp/revised-deck/'+k+'.json').write_text(json.dumps(nodes))
print('Prepared 16 schema/INSERT slides and editable ER geometry.')
