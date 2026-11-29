from pathlib import Path
p=Path('tmp/revised-deck/add_qa.py');s=p.read_text().replace('for node in list(ids)[-2:]:\n ids.remove(node);ids.insert(len(ids)-1,node)','anchor=list(ids)[30]\nfor node in list(ids)[-2:]:\n ids.remove(node);ids.insert(list(ids).index(anchor),node)');p.write_text(s,encoding='utf-8')
