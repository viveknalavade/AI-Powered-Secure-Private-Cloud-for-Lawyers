import json,re,html,textwrap
from pathlib import Path
schema=json.loads(Path('tmp/database/schema.json').read_text())
order=['users','clients','lawyers','admins','legal_cases','documents','case_history','case_summaries','case_document_indexes','meetings','notifications','lawyer_reviews','admin_activity','admin_control','id_sequences','flyway_schema_history']
notes={
'users':['Stores account details, Indian mobile numbers and BCrypt password hashes.','The role identifies a client, lawyer or administrator.'],
'clients':['Stores each client’s address and location.','A unique user link gives each client account one client profile.'],
'lawyers':['Stores qualifications, specialization, experience, fees and profile photos.','Tracks administrator verification and the lawyer’s availability.'],
'admins':['Links an administrator profile to its user account.','The composite foreign key requires the linked user to have the ADMIN role.'],
'legal_cases':['Stores the case narrative, incident details and current status.','Each case links one client and one lawyer. A submission key prevents duplicate submissions.'],
'documents':['Stores evidence metadata and the details needed to decrypt uploaded files.','Encrypted files live in storage. Each record links a case and its uploading client.'],
'case_history':['Records case status events, notes and the user who performed each action.','One case can have many history records.'],
'case_summaries':['Stores the encrypted AI analysis and its generation status.','A unique case link allows one current summary record per case.'],
'case_document_indexes':['Stores the encrypted document index used for case questions.','The case ID is both the primary key and a foreign key to legal_cases.'],
'meetings':['Stores meeting times, online links or locations, and client responses.','Each meeting belongs to one case. A request key prevents duplicate bookings.'],
'notifications':['Stores in-app updates for a user and records when they were read.','User and case links have foreign keys. meeting_id is an optional logical reference.'],
'lawyer_reviews':['Stores a client’s rating and written feedback about a lawyer.','One review per case. The composite foreign key checks that both participants match the case.'],
'admin_activity':['Records administrator actions, reasons and target account identifiers.','Actor and target IDs are audit references without declared foreign keys.'],
'admin_control':['Contains one coordination row with id = 1.','The application locks this row while performing protected administrator operations.'],
'id_sequences':['Stores the next counter value for each entity ID prefix.','Transactions lock the counter row to allocate IDs such as UI_001 and LI_01.'],
'flyway_schema_history':['Flyway records which database migrations have been applied.','Stores migration versions, checksums, execution times and success status.']}
keywords=set('CREATE TABLE VARCHAR CHAR BIGINT INT TINYINT MEDIUMBLOB VARBINARY DATETIME DATE TEXT TIMESTAMP ENUM NOT NULL DEFAULT PRIMARY KEY UNIQUE FOREIGN REFERENCES ON DELETE UPDATE CASCADE RESTRICT CURRENT_TIMESTAMP ENGINE InnoDB'.upper().split())
def highlight(line):
 parts=re.findall(r"'[^']*'|`[^`]*`|\b\w+\b|[^\w'`]+",line)
 out=''
 for t in parts:
  cls='str' if t.startswith("'") else ('kw' if t.upper() in keywords else '')
  out+=('<span class="'+cls+'">'+html.escape(t)+'</span>') if cls else html.escape(t)
 return out
manifest=[]
for i,t in enumerate(order,1):
 ddl=schema['ddl'][t]
 lines=[]
 for line in ddl.splitlines()[1:-1]:
  s=line.strip().rstrip(',')
  if s.startswith('KEY ') or ' CHECK ' in s:continue
  if s.startswith('CONSTRAINT '):s=re.sub(r'^CONSTRAINT `[^`]+` ','',s)
  s=re.sub(r'^UNIQUE KEY `[^`]+`', 'UNIQUE',s)
  s=re.sub(r'\b(varchar|char|bigint|int|tinyint|mediumblob|varbinary|datetime|date|text|timestamp|enum)\b',lambda m:m[0].upper(),s)
  lines.append('  '+s)
 sql='CREATE TABLE `'+t+'` (\n'+',\n'.join(lines)+'\n);'
 # Preserve every field and every primary/unique/foreign key in this presentation excerpt.
 for c in [c for c in schema['columns'] if c[0]==t]:assert '`'+c[1]+'`' in sql
 wrapped=[]
 for line in sql.splitlines():
  wrapped.extend(textwrap.wrap(line,width=66,subsequent_indent='      ',replace_whitespace=False,drop_whitespace=True,break_long_words=False,break_on_hyphens=False) or [''])
 two=len(wrapped)>27
 if two:
  n=(len(wrapped)+1)//2
  while wrapped[n].startswith('      '):n-=1
  chunks=[wrapped[:n],wrapped[n:]]
 else:chunks=[wrapped]
 fs=min(24,int(658/(max(map(len,chunks))*1.28)))
 assert fs>=19,(t,fs,len(wrapped))
 code=''.join('<pre style="font-size:'+str(fs)+'px">'+'\n'.join(highlight(l) for l in c)+'</pre>' for c in chunks)
 label=t.upper().replace('_',' ')
 bullets=''.join('<li>'+html.escape(n)+'</li>' for n in notes[t])
 css='''*{box-sizing:border-box}body{margin:0;width:1920px;height:1080px;background:#f3eddf;color:#1d1b18;font-family:Georgia,'Times New Roman',serif}.slide{padding:42px 95px;height:1080px;position:relative}h1{margin:0;text-align:right;font-weight:400;font-size:76px;letter-spacing:-2px}h2{font-size:39px;margin:28px 0 22px} .code{background:#fff;padding:30px 32px;display:grid;gap:32px;align-items:start}pre{font-family:Consolas,'Courier New',monospace;line-height:1.28;margin:0;white-space:pre;color:#25343a}.kw{color:#147d9b;font-weight:bold}.str{color:#a36c19}.layout{display:grid;grid-template-columns:1120px 1fr;gap:52px;align-items:center}.layout.wide{display:block}.wide .code{grid-template-columns:minmax(0,1fr) minmax(0,1fr)}.notes{font-size:30px;line-height:1.4;padding-left:24px;margin:0}.notes li{padding-left:5px;margin:0 0 32px}.wide .notes{display:flex;gap:65px;font-size:25px;margin-top:25px}.wide .notes li{flex:1;margin:0}.foot{position:absolute;bottom:23px;left:95px;right:95px;display:flex;justify-content:space-between;font-family:Arial,sans-serif;font-size:16px;color:#706b62}'''
 doc='<!doctype html><html><head><meta charset="utf-8"><style>'+css+'</style></head><body><main class="slide"><h1>DATABASE TABLES</h1><h2>'+label+'</h2><section class="layout '+('wide' if two else '')+'"><div class="code">'+code+'</div><ul class="notes">'+bullets+'</ul></section><footer class="foot"><span>Columns and key relationships. CHECK constraints and secondary indexes omitted for readability.</span><span>Secure Lawyer Cloud &nbsp; '+str(i).zfill(2)+'</span></footer></main></body></html>'
 name=f'{i:02d}_{t}'
 Path('tmp/table-images/'+name+'.html').write_text(doc,encoding='utf8')
 manifest.append({'name':name,'table':t,'columns':len([c for c in schema['columns'] if c[0]==t]),'lines':len(wrapped),'font':fs})
Path('tmp/table-images/manifest.json').write_text(json.dumps(manifest,indent=2))
print(manifest)

