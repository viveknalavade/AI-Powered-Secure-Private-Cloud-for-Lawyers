from pathlib import Path
p=Path('tmp/revised-deck/prepare.py');s=p.read_text().replace("if 'enum(' in line.lower():line=line[:line.lower().index('enum(')]+'ENUM (...) NOT NULL'", "line=re.sub(r'\\benum\\b','ENUM',line)")
p.write_text(s)
