from pathlib import Path
p=Path('tmp/pdfs/build_table_photo_guide.py');s=p.read_text();s=s.replace(" add('One sentence to remember','H2X');add(info[t][1])", " # Avoid repeating the table purpose at the end of every section.")
s=s.replace("if t=='lawyers':add('For the exact question", "if t=='lawyers':story.append(KeepTogether([para('For the exact question")
s=s.replace("varying descriptions.')", "varying descriptions.')]))")
p.write_text(s)
