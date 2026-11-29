import json
for name in ['01_Conceptual-ER-Diagram','02_Database-ER-Diagram']:
 p='tmp/revised-deck/'+name+'.json';data=json.load(open(p,encoding='utf-8'))
 for n in data:
  if any(ord(c)>127 for c in n['text']):print(ascii(n['text']))
