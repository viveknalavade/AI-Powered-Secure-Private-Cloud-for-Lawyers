from pathlib import Path
p=Path('tmp/revised-deck/build.mjs')
s=p.read_text(encoding='utf-8')
old="if(n.tag==='path'){const nums=a.d.match(/-?\\d+(?:\\.\\d+)?/g).map(Number);const xs=nums.filter((_,i)=>i%2===0),ys=nums.filter((_,i)=>i%2===1);shape(s,'rect',Math.min(...xs)*sc,Math.min(...ys)*sc,(Math.max(...xs)-Math.min(...xs))*sc,(Math.max(...ys)-Math.min(...ys))*sc,fill)}"
new="if(n.tag==='path'){const m=a.d.match(/^M([0-9.]+),([0-9.]+) H([0-9.]+)/);const bottom=a.d.match(/ V([0-9.]+)/);if(m&&bottom)shape(s,'rect',(Number(m[1])-8)*sc,Number(m[2])*sc,(Number(m[3])-Number(m[1])+16)*sc,(Number(bottom[1])-Number(m[2]))*sc,fill)}"
assert old in s
s=s.replace(old,new).replace('A case workspace, not scattered files','One connected case workspace')
p.write_text(s,encoding='utf-8')
