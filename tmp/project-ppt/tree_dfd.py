from pathlib import Path
from xml.sax.saxutils import escape
import math
from reportlab.pdfgen import canvas
from reportlab.lib.colors import HexColor
R=Path(__file__).resolve().parents[2]; O=R/'output/presentation/diagrams'; W,H=1920,1080
c=canvas.Canvas(str(R/'tmp/project-ppt/tree-dfd-render.pdf'),pagesize=(W,H))
bg='#0D101B'; panel='#171F30'; white='#F2F3FC'; teal='#63E0DA'; muted='#A9B7CC'; border='#35445F'
c.setFillColor(HexColor(bg));c.rect(0,0,W,H,fill=1,stroke=0)
svg=[f'<svg xmlns="http://www.w3.org/2000/svg" width="1920" height="1080" viewBox="0 0 1920 1080"><rect width="1920" height="1080" fill="{bg}"/>']
def text(x,y,t,size=26,color=white,bold=False,center=False):
 c.setFillColor(HexColor(color));c.setFont('Helvetica-Bold' if bold else 'Helvetica',size)
 (c.drawCentredString if center else c.drawString)(x,H-y-size,t)
 svg.append(f'<text x="{x}" y="{y+size}" fill="{color}" font-family="Arial,sans-serif" font-size="{size}" font-weight="{700 if bold else 400}" text-anchor="{"middle" if center else "start"}">{escape(t)}</text>')
def rect(x,y,w,h,round=False,stroke=border):
 c.setFillColor(HexColor(panel));c.setStrokeColor(HexColor(stroke));c.setLineWidth(2)
 if round:c.roundRect(x,H-y-h,w,h,20,fill=1,stroke=1)
 else:c.rect(x,H-y-h,w,h,fill=1,stroke=1)
 svg.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{20 if round else 0}" fill="{panel}" stroke="{stroke}" stroke-width="2"/>')
def triangle(tip,prev):
 x,y=tip;dx=x-prev[0];dy=y-prev[1];n=math.hypot(dx,dy);dx/=n;dy/=n
 pts=[(x,y),(x-14*dx+6*dy,y-14*dy-6*dx),(x-14*dx-6*dy,y-14*dy+6*dx)]
 p=c.beginPath();p.moveTo(pts[0][0],H-pts[0][1])
 for a,b in pts[1:]:p.lineTo(a,H-b)
 p.close();c.setFillColor(HexColor(teal));c.drawPath(p,fill=1,stroke=0)
 svg.append('<polygon points="'+' '.join(f'{a},{b}' for a,b in pts)+f'" fill="{teal}"/>')
def branch(pts):
 c.setStrokeColor(HexColor(teal));c.setLineWidth(2.5)
 for (x,y),(a,b) in zip(pts,pts[1:]):c.line(x,H-y,a,H-b)
 svg.append('<polyline points="'+' '.join(f'{a},{b}' for a,b in pts)+f'" fill="none" stroke="{teal}" stroke-width="2.5"/>')
 triangle(pts[-1],pts[-2]);triangle(pts[0],pts[1])
text(80,42,'Data flow diagram',46,bold=True)
text(80,109,'Level 0 / Context diagram in tree order',25,muted)
rect(630,190,660,130,True,teal)
text(960,216,'0. Secure Lawyer Cloud',38,bold=True,center=True)
text(960,267,'One application process',24,muted,center=True)
actors=[('CLIENT',260,715,400,['Case details and evidence'],['Lawyer profiles, case status,','meetings and saved insights']),('LAWYER',725,885,460,['Decisions, AI requests','and meeting proposals'],['Assigned cases, evidence,','AI results and client responses']),('ADMIN',1195,1035,460,['Verification decisions','and account actions'],['Profiles and administrative','activity records']),('AI PROVIDER',1660,1205,400,['Generated responses'],['Permitted case/document','text and questions'])]
for name,cx,port,elbow,up,down in actors:
 branch([(port,320),(port,elbow),(cx,elbow),(cx,570)])
 rect(cx-200,570,400,76)
 text(cx,590,name,30,bold=True,center=True)
 text(cx-178,691,'TO THE APP',19,teal,True)
 for i,t in enumerate(up):text(cx-178,726+i*31,t,23)
 text(cx-178,814,'FROM THE APP',19,teal,True)
 for i,t in enumerate(down):text(cx-178,849+i*31,t,23)
text(80,978,'Each branch represents two-way data exchange with the app; directions are listed beneath each entity.',22,muted)
text(80,1022,'AI calls require explicit lawyer initiation and private configuration. The lawyer makes the case decision.',21,teal)
svg.append('</svg>');(O/'dfd-tree-order.svg').write_text('\n'.join(svg),encoding='utf-8');c.save()
print('Tree-layout context diagram created.')
