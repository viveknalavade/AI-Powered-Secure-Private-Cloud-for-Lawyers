from pathlib import Path
p=Path('tmp/table-images/build.py');s=p.read_text();s=s.replace("n=(len(wrapped)+1)//2;chunks=[wrapped[:n],wrapped[n:]]","n=(len(wrapped)+1)//2\n  while wrapped[n].startswith('      '):n-=1\n  chunks=[wrapped[:n],wrapped[n:]]");p.write_text(s)
