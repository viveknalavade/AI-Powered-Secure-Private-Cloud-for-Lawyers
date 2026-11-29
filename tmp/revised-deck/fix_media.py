from pathlib import Path
p=Path('tmp/revised-deck/embed_video.py');s=p.read_text();s=s.replace("p.save('tmp/revised-deck/candidate-v4.pptx')","for el in movie._element.iter():\n for key,val in list(el.attrib.items()):\n  if key.endswith('}id') and val=='': del el.attrib[key]\np.save('tmp/revised-deck/candidate-v4.pptx')");p.write_text(s)
