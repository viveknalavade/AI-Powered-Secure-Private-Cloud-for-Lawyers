from pathlib import Path
p=Path('tmp/er-diagrams/build.py');s=p.read_text().replace('((1100,717),(985,655))','((1460,717),(1510,551))').replace("attr(910,624,'status')","attr(1510,520,'status')").replace('encrypted_result  MEDIUMBLOB','key_id  VARCHAR(32)').replace('encrypted_index  MEDIUMBLOB','key_id  VARCHAR(32)');p.write_text(s)
