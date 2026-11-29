from pathlib import Path
from reportlab.pdfgen import canvas
from reportlab.platypus import Paragraph
from reportlab.lib.styles import ParagraphStyle
from reportlab.lib.enums import TA_JUSTIFY
from reportlab.lib import colors
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
import pdfplumber
for name,file in [('Arial','arial.ttf'),('Arial-Bold','arialbd.ttf')]:
 pdfmetrics.registerFont(TTFont(name,'C:/Windows/Fonts/'+file))
pdfmetrics.registerFontFamily('Arial',normal='Arial',bold='Arial-Bold')
W,H=595.32001,841.92004
out='output/pdf/Yash-Kumdale-Resume-Java-SQL-Manual-Testing.pdf'
c=canvas.Canvas(out,pagesize=(W,H));c.setTitle('Yash Kumdale - Java, SQL and Manual Testing')
purple=colors.HexColor('#8051A7');ink=colors.HexColor('#222222')
def text(t,x,y,size=10.5,bold=False,color=ink):
 c.setFont('Arial-Bold' if bold else 'Arial',size);c.setFillColor(color);c.drawString(x,H-y-size,t)
def center(t,y,size=11,bold=False,color=ink):
 c.setFont('Arial-Bold' if bold else 'Arial',size);c.setFillColor(color);c.drawCentredString(W/2,H-y-size,t)
def para(t,x,y,w=519,size=10.5,leading=13.4):
 p=Paragraph(t,ParagraphStyle('p',fontName='Arial',fontSize=size,leading=leading,textColor=ink))
 _,h=p.wrap(w,800);p.drawOn(c,x,H-y-h);return y+h
def section(title,y):
 c.setStrokeColor(purple);c.setLineWidth(.6);c.line(28,H-y,W-28,H-y)
 text(title,38,y+3,13,True,purple);return y+23
center('YASH KUMDALE',35,28,True,purple)
center('Pune, Maharashtra',69,11)
center('9702830755, yashkumdale79@gmail.com',84,11)
center('LinkedIn - Yash Kumdale',99,11)
c.linkURL('mailto:yashkumdale79@gmail.com',(290,H-98,430,H-84),relative=0)
y=section('SUMMARY',120)
y=para('Computer Science student with knowledge of Java, SQL and manual testing fundamentals. Academic project experience with Spring Boot, MySQL and AI-assisted case review. Familiar with STLC, test-case design and defect reporting. A collaborative learner with strong communication, problem-solving and presentation skills, seeking opportunities in software development or quality assurance.',38,y)
y=section('EDUCATION',y+9)
y=para('<b>B.Tech (CSE)</b>, Nutan College of Engineering And Research (CGPA: 7)<br/><b>XII (H.S.C)</b>, Amrita Vidyalayam, Nigdi, Pune<br/><b>X (S.S.C)</b>, Amrita Vidyalayam, Nigdi, Pune',38,y,leading=15)
y=section('PROJECTS',y+8)
y=para('<b>LEX CORE | AI-Assisted Legal Case Management System</b>',38,y,size=11,leading=14)
y=para('<b>Tech Stack:</b> Java, Spring Boot, REST APIs, JWT, MySQL, Hibernate/JPA, Flyway, HTML, CSS, JavaScript, Bootstrap, Gemini/OpenAI APIs, RAG',38,y+3,size=10.2,leading=13)
bullets=[
 '<b>Java and backend:</b> Built an academic team application with client, lawyer and admin roles, covering lawyer discovery, case submission, accept/reject decisions, documents, meetings and notifications.',
 '<b>SQL and database:</b> Used 16 MySQL tables and 17 foreign-key constraints to connect accounts, profiles and case records; applied primary/unique keys, checks, indexes and Flyway migrations for data integrity.',
 '<b>AI and RAG:</b> Integrated optional case summaries and Retrieval-Augmented Generation for document Q&amp;A with source excerpts, supporting lawyer review and human decision-making.',
 '<b>Security:</b> Used JWT authentication, BCrypt password hashing, role/ownership checks and AES-256-GCM encryption for evidence files and saved AI payloads.',
 '<b>Manual testing focus:</b> Functional, integration, smoke and regression checks for registration/login, lawyer selection, case decisions, uploads, permissions and notifications; positive/negative test cases, expected-versus-actual results, defect reporting and retesting.'
]
for b in bullets:
 y=para('&#8226; '+b,38,y+4,size=10.1,leading=12.8)
y=section('SKILLS',y+10)
y=para('<b>Languages:</b> Java, SQL. &nbsp;&nbsp; <b>Databases:</b> MySQL.',40,y)
y=para('<b>Manual Testing:</b> STLC, test scenarios and test cases, defect reporting, integration testing, smoke testing, regression testing, retesting; familiarity with Agile, Jira and AI-assisted testing / testing AI features.',40,y+3,size=10.1,leading=13)
left='<b>Soft Skills:</b> Innovative thinking, effective team management, adaptability, quick learning and strong problem-solving abilities.'
right='<b>Tools:</b> GitHub, VS Code, Visual Studio.<br/><b>Web Technologies:</b> HTML, CSS.<br/><b>Additional Skills:</b> Data structures, OOP, logical reasoning, software development.'
yl=para(left,40,y+6,w=235,size=10.1,leading=13)
yr=para(right,291,y+6,w=265,size=10.1,leading=13)
y=max(yl,yr)+9
c.setStrokeColor(purple);c.line(32,H-y,563,H-y)
text('ADDITIONAL INFORMATION',40,y+11,12.5,True,purple)
text('COURSES',291,y+11,12.5,True,purple)
left='&#8226; <b>Association:</b> IEEE Club Vice-President<br/>&#8226; <b>Languages:</b> English, Hindi.<br/>&#8226; <b>Extracurricular activities:</b> Organised and participated in NSS events<br/>&#8226; <b>Interests:</b> Web development, software development, artificial intelligence'
yl=para(left,44,y+30,w=230,size=10,leading=13.1)
yr=para('&#8226; Java<br/>&#8226; SQL<br/>&#8226; Relational Databases Certification',296,y+30,w=260,size=10,leading=13.1)
text('ACHIEVEMENTS',291,yr+3,12.5,True,purple)
yr=para('&#8226; <b>IEEE Club Vice-President</b><br/>&#8226; <b>State - Football player</b>',296,yr+22,w=260,size=10,leading=13.1)
bottom=max(yl,yr)
c.line(280,H-y-3,280,H-bottom-3)
assert bottom<815,bottom
c.save()
with pdfplumber.open(out) as p:
 assert len(p.pages)==1
 t=p.pages[0].extract_text()
 for required in ['LEX CORE','Java','SQL','STLC','Jira','RAG','regression','integration','smoke','Flyway']:assert required in t,required
 for forbidden in ['BookMyShow','Profanity Detector','Nested Deep Learning']:assert forbidden not in t
 for word in p.pages[0].extract_words():assert word['x0']>=25 and word['x1']<575,word
print('Created one-page resume. Bottom:',bottom)
