from pathlib import Path
import shutil, zipfile
root=Path(__file__).resolve().parents[2]
out=root/'output/presentation/diagrams';out.mkdir(exist_ok=True)
names={7:'relationship-types',8:'er-accounts-and-cases',9:'dfd-context',10:'dfd-main-processes',18:'architecture-and-rag',22:'er-remaining-relationships'}
for n,name in names.items():shutil.copy2(root/f'tmp/project-ppt/delivery-render/slide-{n}.png',out/f'{name}.png')
# Reuse the earlier complete, schema-based vector diagram; simplify endpoint labels.
source=(root/'tmp/database/ppt/build.py').read_text()
source=source[:source.index("done('database-connections')")]+"done('database-connections')\npdf.save()\n"
source=source.replace("out=Path('output/database/ppt');tmp=Path('tmp/database/ppt')","out=Path('output/presentation/diagrams');tmp=Path('tmp/project-ppt')")
source=source.replace("Main foreign-key paths. 1 = one record; 0..1 = optional single record; 0..N = zero or many records.","Main FK paths. 1 = one; M = many. Maximum counts are shown; child records may be absent.")
source=source.replace('0..1','1').replace('0..N','M')
# Keep the endpoint cardinality beside its vertical connector, never over it.
source=source.replace('text(x,680,card,23,True,center=True,w=235)', 'text(x+133,680,card,23,True,w=45)')
source=source.replace('16 physical tables. Account profile links are composite keys. Column details and exact constraints are in the database reference.','16 tables. Each user has its matching role profile. Profile FKs use user_id + account_role; see the PPT notes for exact SQL.')
exec(compile(source,'complete-schema-diagram','exec'),{})
guide='''Secure Lawyer Cloud — diagram notes

1:1 = one-to-one. A client profile belongs to one user; user_id is unique.
1:M = one-to-many. One client can submit many cases.
M:1 = many-to-one. Many cases can belong to one lawyer.
M:N = many-to-many. Clients and lawyers are connected through legal_cases.

These are maximum relationship types. A new client may have no cases, and a summary or review may not exist yet. Each account has its matching role profile.

database-connections.png and .svg show all 16 physical tables and the main FK paths. Secondary links are identified beneath the diagram. The ER reference image and PPT notes cover all 17 constraints.
The DFD context shows the whole application. The process map is a selected-flow overview, with additional AI and case-context flows stated in its footer.

Use the Notes pane in PowerPoint for explanations and complete CREATE TABLE definitions. Source: the project's exported MySQL schema and phase guides. All dashboard screenshots use synthetic test data.
'''
(out/'README.txt').write_text(guide,encoding='utf-8')
print('Diagram images, SVG and explanation prepared.')
