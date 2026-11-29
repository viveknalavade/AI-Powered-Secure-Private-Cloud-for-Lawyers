import json
from PIL import Image
n=json.load(open('tmp/revised-deck/02_Database-ER-Diagram.json'))
print([x for x in n if x['tag']=='path'][:3])
for i in [5,6,19]:
 im=Image.open(f'tmp/revised-deck/render/{i:02}.png');print(i,im.size)
