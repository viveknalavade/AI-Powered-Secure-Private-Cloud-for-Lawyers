from pathlib import Path
from html import escape
from reportlab.platypus import SimpleDocTemplate,Paragraph,Spacer,PageBreak,KeepTogether,HRFlowable
from reportlab.lib.styles import getSampleStyleSheet,ParagraphStyle
from reportlab.lib import colors
from reportlab.lib.enums import TA_LEFT
from reportlab.lib.pagesizes import A4
from pypdf import PdfReader
from speaking_content import slides
out='output/pdf/Lex-Core-Presentation-Speaking-Guide.pdf'
styles=getSampleStyleSheet()
styles.add(ParagraphStyle(name='Main',fontName='Helvetica-Bold',fontSize=27,leading=32,textColor=colors.HexColor('#245D9E'),spaceAfter=15))
styles.add(ParagraphStyle(name='SectionX',fontName='Helvetica-Bold',fontSize=16,leading=20,textColor=colors.HexColor('#245D9E'),spaceAfter=9))
styles.add(ParagraphStyle(name='BodyX',fontName='Helvetica',fontSize=11.1,leading=15.2,spaceAfter=8))
styles.add(ParagraphStyle(name='CueX',fontName='Helvetica-Bold',fontSize=10,leading=13,textColor=colors.HexColor('#3C6774'),spaceAfter=8))
styles.add(ParagraphStyle(name='NoteX',fontName='Helvetica',fontSize=9.6,leading=13,textColor=colors.HexColor('#526171'),spaceAfter=7))
story=[]
def para(t,style='BodyX'):return Paragraph(escape(t),styles[style])
def add(t,style='BodyX'):story.append(para(t,style))
def block(title,text):
 story.append(KeepTogether([para(title,'CueX'),para(text)]))
add('LEX CORE\nPresentation speaking guide'.replace('\n',' '),'Main')
add('Simple English scripts for your latest 33-slide PPT','SectionX')
add('Use this as rehearsal notes. Learn the meaning and the cue words, then speak naturally. You do not need to repeat every sentence exactly.')
block('Your project in one sentence','LEX CORE connects clients and lawyers, organizes legal cases and protected documents, and uses optional AI to support initial case review.')
block('How to practise','Read one slide script aloud once. Hide the script and explain it using only its memory cue. Practise again while pointing at the PPT. Keep your sentences short and pause between ideas.')
block('Suggested timing','Aim for about 15-18 minutes for the full deck, excluding audience questions. Spend 30-45 seconds on the main ideas, about 20 seconds per table, and only a few seconds on each funny slide. Add 2-3 minutes if you perform the live marker-case demo. If your teacher gives a shorter limit, reduce examples rather than rushing your speech.')
block('Suggested team split','Presenter 1: slides 1-3. Presenter 2: slides 4-9 and the app example. Presenter 3: slides 10-18. Presenter 4: slides 19-26. Presenter 5: slides 27-33. Adjust names and speaking time to your team. The presenter who built a feature should answer its detailed questions.')
block('Use an honest, confident tone','Call implemented features "we use" or "our app supports". Call future features "we plan to add". Do not claim that AI is always correct, all data is encrypted, or the app is already deployed on a production private cloud.')
add('Guide map: slide scripts on pages 2-18; marker story on page 19; database and AI viva answers on pages 20-22; last-minute revision on page 23.','NoteX')
add('Based on Lex-Core-QA-Updated.pptx. Numbering follows the actual slide order; the old printed footer on the final slide still reads 31.','NoteX')
story.append(PageBreak())
for i,row in enumerate(slides):
 n,title,cue,script,delivery,transition=row
 items=[para(f'Slide {n:02d}  |  {title}','SectionX'),para('REMEMBER: '+cue,'CueX'),para('WHAT TO SAY','CueX'),para(script),para('HOW TO DELIVER: '+delivery,'NoteX'),para('NEXT: '+transition,'NoteX')]
 story.append(KeepTogether(items))
 if i%2==0 and i<len(slides)-1:story.extend([Spacer(1,13),HRFlowable(width='100%',thickness=.6,color=colors.HexColor('#D5DFEA')),Spacer(1,17)])
 else:story.append(PageBreak())
add('The marker-case classroom story','Main')
add('Use after slide 9, or while demonstrating the app. About 2-3 minutes.','CueX')
block('1. Set up the example','"Let us imagine a fictional classroom case. Tejas sir is the client, our other sir is the lawyer, and I am accused of taking the marker. For the demonstration, please assume the marker has become very valuable!"')
block('2. Client registration and selection','"Tejas sir registers as a client. He can browse eligible lawyer profiles and filter by specialization or experience. He chooses a verified, available lawyer. The app keeps professional approval and availability as separate checks."')
block('3. Submit the case','"He enters the title, description, location and relevant facts, then submits the case to the selected lawyer. He can upload a supported document as evidence through the case document feature. Our system links that document to this specific case."')
block('4. Lawyer review and AI','"Now lawyer sir opens the case. He can review the submitted facts and request an AI summary. The summary may organize the people involved, important events and points needing review. It helps him decide where to begin, but he still checks the original information. If the AI provider is not available, the ordinary case and document workflow remains separate."')
block('5. Accept or reject, with the SQL joke','"Sir may decide this marker case is outside his interest or expertise and reject it. But if the next fictional case says SQL is not needed, our SQL teacher may immediately say: I will fight for this one! In the real app, the lawyer makes an acceptance or rejection decision and the client can track the status."')
block('6. Finish with the real benefit','"The main benefit is organized initial review and clear coordination. The app brings the case details, evidence, decision and meetings together. It does not automatically decide who is guilty."')
add('Demo preparation: use fictional accounts and files; prepare the client and lawyer logins; verify the lawyer is approved and available; upload a supported text-readable file; confirm AI configuration if you plan to show AI. Do not change real cases for the joke.','NoteX')
story.append(PageBreak())
add('Database viva: types and columns','Main')
qas1=[
('Why VARCHAR(12) for IDs?','Our IDs contain letters, underscores and digits, for example UI_001. VARCHAR supports these readable, variable-length values. Twelve is the current maximum allowed length, not the current length of every ID. The generator and all related columns must respect that limit.'),
('Why not CHAR or a smaller VARCHAR?','CHAR suits truly fixed-length values. Our numeric suffix can grow, so VARCHAR is suitable. A smaller maximum could work only if it covers every allowed ID. Twelve is a design limit, not a magic number or a guaranteed performance improvement.'),
('Why BIGINT for phone instead of INT?','Our current design stores 10-digit Indian mobile numbers without +91. They exceed the maximum of a signed INT, 2,147,483,647, and also exceed an unsigned INT for typical Indian mobile numbers. BIGINT holds them. It does not validate the number by itself. VARCHAR would be more flexible for country codes and leading zeros.'),
('Why is email VARCHAR(254)?','It provides room for long email addresses. Most users need much less. We do not require every email to be 254 characters long, and choosing 100 would reject any longer address. The application still needs email validation.'),
('Why INT for experience and DECIMAL for fees?','Experience is a whole-number count. DECIMAL(10,2) stores up to ten decimal digits in total, including two after the decimal point, so it is appropriate for exact fee values. FLOAT can introduce rounding differences.'),
('Why VARCHAR(2000) or VARCHAR(4000)?','Education, biography and professional experience need more room than a name or city. These limits allow descriptive text while keeping a cap. They do not mean every record contains that many characters.'),
('What do NOT NULL, DEFAULT and NULL mean?','NOT NULL requires a value. DEFAULT supplies a value when a column is omitted. NULL means no value is present; it is different from zero or an empty string. A DEFAULT alone does not automatically prevent NULL unless the schema says NOT NULL.')]
for q,a in qas1:block(q,a)
story.append(PageBreak())
add('Database viva: keys and relationships','Main')
qas2=[
('What are primary, foreign and unique keys?','A primary key identifies a row uniquely and cannot be NULL. A foreign key checks a reference to an allowed parent key. A unique constraint prevents duplicate non-NULL key values; MySQL normally permits multiple NULL values in a nullable unique column.'),
('Give one-to-one and one-to-many examples.','A user has at most one profile of its matching role because the profile user_id is unique. One client can have many legal_cases rows. Looking from a case back to its client is many-to-one. These describe the same relationship in opposite directions.'),
('Where is many-to-many?','Clients and lawyers are connected through legal_cases. One client can have cases with several lawyers across different records, and one lawyer can have cases for several clients. Each individual case still refers to one client and one lawyer.'),
('Why separate users from clients and lawyers?','Common identity and login fields stay in users. Role-specific profile information stays in its own table. This reduces duplication and keeps professional fields out of ordinary client records. The composite account-role FK checks both the user ID and the correct role.'),
('Why BIGINT version?','The application uses a version counter for optimistic locking. If two users update the same row from the same old version, a stale update can be rejected. BIGINT matches the large Java Long counter used here. INT could be sufficient for many workloads; BIGINT is not required merely because the value is a whole number.'),
('Why indexes, checks and InnoDB?','Indexes help suitable searches and sorting. CHECK constraints reject values that violate a rule, such as an ID format. InnoDB supports transactions and foreign keys. An index is not the same as a foreign key or a CHECK constraint.'),
('Why not manually insert migration history?','Flyway records applied migrations itself. A manually added success row could falsely tell the system that a migration ran. Use migration scripts for schema changes and inspect history with SELECT.'),
('Does every _id column have a foreign key?','No. Read the declared constraints. For example, admin_activity actor and target references are not declared foreign keys. The full diagram also lists links that are not drawn as lines.')]
for q,a in qas2:block(q,a)
story.append(PageBreak())
add('App, AI and security viva','Main')
qas3=[
('What is RAG, in simple words?','RAG means Retrieval-Augmented Generation. For a question, the system retrieves relevant document passages and supplies context to the model. The answer can be checked against those excerpts. Retrieval improves grounding but does not guarantee a correct answer.'),
('Does AI accept cases or decide guilt?','No. AI helps organize information and answer document questions. The lawyer checks the evidence and makes the decision. The user-interface status records that human decision.'),
('Is everything encrypted?','No. Evidence files and the saved AI summary/index payloads are encrypted. Structured case information still relies on application access controls. Passwords use BCrypt hashing, which is different from reversible encryption.'),
('What if the AI key or provider fails?','AI requests can fail or be unavailable. Case submission, records and ordinary document management are separate functions. Do not pretend a fallback response is a successful live AI result; explain the provider issue honestly.'),
('Why can a client not select a registered lawyer?','Registration alone is not enough. The lawyer must pass the application approval checks and enable availability. Approval and availability are separate states.'),
('What makes your app unique?','The UNIQUE KEY slide is a joke. Our project focus is the combination of case workflow, protected evidence, role checks and AI-assisted review. We have not proved that the market has no similar app, and should not claim exclusivity without a feature comparison.'),
('What have you completed and what is planned?','Explain the implemented workflow, encryption, role checks, local MySQL and optional AI. Mobile apps, OCR expansion, integrated video/payments and production deployment are planned work. Describe only features you can demonstrate or verify.'),
('What if you do not know an answer?','Say: "I have not verified that detail, so I do not want to give an incorrect answer. In our implementation, the part I can confirm is..." Explain the known part and offer to check the rest.')]
for q,a in qas3:block(q,a)
story.append(PageBreak())
add('Last-minute revision card','Main')
block('The entire flow','Client registers -> chooses an eligible lawyer -> submits a case -> uploads evidence -> lawyer reviews and requests AI help if configured -> lawyer accepts or rejects -> client tracks updates -> meetings support coordination.')
block('Five lines worth memorising','1. LEX CORE organizes legal case work in one place.\n2. The frontend sends requests to our Spring Boot backend.\n3. MySQL stores linked records; evidence files are encrypted separately.\n4. Our database has 16 tables and 17 foreign-key constraints.\n5. AI assists the review; the lawyer makes the decision.')
block('The table explanation formula','For every table say: "This table stores... Its primary key is... It connects to... We keep it separate because..." Then point to one meaningful example. Do not read every SQL line aloud unless asked.')
block('Simple pronunciations','SQL: "S-Q-L" or "sequel". VARCHAR: "var-char". BIGINT: "big-int". RAG: "rag". JWT: "J-W-T". JPA: "J-P-A". BCrypt: "bee-crypt". Flyway: "fly-way".')
block('Before entering the classroom','Open the latest PPT. Start the app and confirm MySQL is available. Prepare separate fictional client/lawyer logins. Check approval and availability. Keep the example file ready. Test the final video in Slide Show with the classroom audio setup. Keep a backup of the PPT and a static preview.')
block('Delivery habits','Look at the audience after each main point. Point at a diagram while explaining the relationship. Speak slower for new terms. If you forget a line, use the memory cue rather than starting again. Keep jokes brief and return to the project. Let the teacher finish the question before answering.')
add('Source and scope','SectionX')
add('Prepared from the 33-slide Lex-Core-QA-Updated presentation, the project schema excerpts and the verified implementation context from this project. This is a speaking guide, not a claim of measured performance or a competitor study. Fictional classroom examples are for demonstration only.','NoteX')
def footer(c,d):
 c.setStrokeColor(colors.HexColor('#D5DFEA'));c.line(43,40,552,40)
 c.setFont('Helvetica',8);c.setFillColor(colors.HexColor('#526171'));c.drawString(43,27,'LEX CORE  |  Speak clearly. Explain the meaning.');c.drawRightString(552,27,str(d.page))
doc=SimpleDocTemplate(out,pagesize=A4,rightMargin=43,leftMargin=43,topMargin=43,bottomMargin=53)
doc.build(story,onFirstPage=footer,onLaterPages=footer)
r=PdfReader(out)
assert len(r.pages)==23,len(r.pages)
text='\n'.join(x.extract_text() for x in r.pages)
for n in range(1,34):assert f'Slide {n:02d}' in text,n
assert 'marker-case classroom story' in text
print(f'Created {out}: {len(r.pages)} pages, all 33 slides covered.')
