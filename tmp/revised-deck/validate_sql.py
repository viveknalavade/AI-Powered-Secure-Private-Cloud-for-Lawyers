import subprocess,os
from pathlib import Path
sql=Path('output/presentation/revised/Illustrative-Database-Examples.sql').read_text().replace('lexcore_presentation_demo','secure_lawyer_cloud_phase2_test_ppt20260921')
r=subprocess.run([r'C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe','-u','root','--batch'],input=sql+'\nSELECT COUNT(*) AS tables_created FROM information_schema.tables WHERE table_schema=DATABASE();',capture_output=True,text=True)
print(r.stdout);print(r.stderr);raise SystemExit(r.returncode)
