import subprocess,os,json
from pathlib import Path
exe=r'C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe'
def query(sql):
 r=subprocess.run([exe,'-u','root','--database=secure_lawyer_cloud','--batch','--raw','--skip-column-names','--execute',sql],capture_output=True,text=True,check=True)
 return [line.split('\t') for line in r.stdout.splitlines()]
tables=[r[0] for r in query("SELECT table_name FROM information_schema.tables WHERE table_schema=DATABASE() AND table_type='BASE TABLE' ORDER BY table_name")]
columns=query("SELECT table_name,column_name,column_type,is_nullable,column_key,COALESCE(column_default,'NULL') FROM information_schema.columns WHERE table_schema=DATABASE() ORDER BY table_name,ordinal_position")
fks=query("SELECT k.table_name,k.column_name,k.referenced_table_name,k.referenced_column_name,r.delete_rule,r.update_rule,k.constraint_name FROM information_schema.key_column_usage k JOIN information_schema.referential_constraints r ON k.constraint_schema=r.constraint_schema AND k.constraint_name=r.constraint_name WHERE k.table_schema=DATABASE() AND k.referenced_table_name IS NOT NULL ORDER BY k.table_name,k.ordinal_position")
indexes=query("SELECT table_name,index_name,non_unique,seq_in_index,column_name FROM information_schema.statistics WHERE table_schema=DATABASE() ORDER BY table_name,index_name,seq_in_index")
def ddl(t):
 r=subprocess.run([exe,'-u','root','--database=secure_lawyer_cloud','--batch','--raw','--skip-column-names','--execute','SHOW CREATE TABLE `'+t+'`'],capture_output=True,text=True,check=True)
 return r.stdout.split('\t',1)[1].strip()
ddls={t:ddl(t) for t in tables}
Path('tmp/database/schema.json').write_text(json.dumps(dict(tables=tables,columns=columns,fks=fks,indexes=indexes,ddl=ddls),indent=2),encoding='utf-8')
Path('output/database/create-tables.sql').write_text('-- Secure Lawyer Cloud: actual SHOW CREATE TABLE definitions.\n-- Schema only; contains no user records. For reference, not execution against your existing database.\n-- Definitions preserve database defaults, indexes and constraints.\n\n'+'\n\n'.join('-- TABLE: '+t+'\n'+ddls[t]+';' for t in tables)+'\n',encoding='utf-8')
print(json.dumps({'tables':len(tables),'columns':len(columns),'foreign_keys':len(fks),'relations':fks}))
