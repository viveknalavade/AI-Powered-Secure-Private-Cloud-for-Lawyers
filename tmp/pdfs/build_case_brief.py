from pathlib import Path
from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer, Table, TableStyle
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib import colors
from reportlab.lib.enums import TA_LEFT
from pypdf import PdfReader
out=Path('output/pdf/jessica-lal-historical-case-brief.pdf')
styles=getSampleStyleSheet()
styles.add(ParagraphStyle(name='BodyCustom',fontName='Helvetica',fontSize=10,leading=14,spaceAfter=8,textColor=colors.HexColor('#24352e')))
styles.add(ParagraphStyle(name='LabelCustom',fontName='Helvetica-Bold',fontSize=11,leading=15,spaceBefore=10,spaceAfter=5,textColor=colors.HexColor('#294c3e')))
styles.add(ParagraphStyle(name='SmallCustom',fontSize=8,leading=11,textColor=colors.HexColor('#56645e')))
story=[]
def para(text,style='BodyCustom'): story.append(Paragraph(text,styles[style]))
para('HISTORICAL EXAMPLE / APP TESTING ONLY','SmallCustom')
para('Jessica Lal case', 'Title')
para('Case-entry brief and document checklist','Heading2')
para('Prepared for a demonstration of case submission and document upload. This is an original educational summary, not an FIR, affidavit, certified judgment, witness statement, or client instruction.')
for label,value in [('Case title','Jessica Lal murder case - historical study'),('Category','Criminal Law'),('Incident date','30 April 1999 (night of 29-30 April)'),('Location','Qutub Colonnade / Tamarind Cafe, Mehrauli, New Delhi'),('Reference','Sidhartha Vashisht @ Manu Sharma v. State (NCT of Delhi), Criminal Appeal No. 179 of 2007 and connected appeals')]:
 para('<b>'+label+':</b> '+value)
para('Case description','LabelCustom')
para('Jessica Lal was shot during a party after drinks were refused. The Supreme Court judgment describes the incident, police investigation and evidence. The trial court acquitted the accused in 2006; the Delhi High Court reversed that result and convicted Manu Sharma. The Supreme Court dismissed the appeals on 19 April 2010. This submission is a historical study, not a new complaint or a claim to represent anyone involved.')
para('Additional information to enter','LabelCustom')
para('Purpose: test lawyer selection, case submission, encrypted upload and document summarization. Requested assistance: explain the published judgment and organize its chronology and evidentiary issues. No new witness account, private evidence, authorization from a party, or present-day legal remedy is asserted. The court outcome is described as of the cited judgment; later developments are outside this brief.')
para('Documents and availability','LabelCustom')
for line in [
'<b>Included:</b> this clearly labelled educational case brief.',
'<b>Public reference:</b> the official Supreme Court judgment linked below. Obtain it separately if you need the original source document.',
'<b>Not supplied:</b> original FIR, medical/post-mortem reports, forensic reports, witness statements, seizure records or certified trial records. Do not upload invented versions of these as evidence.'
]: para(line)
para('Source','LabelCustom')
para('<link href="https://api.sci.gov.in/jonew/judis/36237.pdf" color="#215eaa">Supreme Court of India - official judgment PDF</link><br/>https://api.sci.gov.in/jonew/judis/36237.pdf','SmallCustom')
para('Read the opening factual narrative and final disposition together. A copy of this brief is not a certified copy of the judgment.','SmallCustom')
def footer(canvas,doc):
 canvas.setStrokeColor(colors.HexColor('#d8dfda'));canvas.line(42,39,553,39)
 canvas.setFont('Helvetica',8);canvas.setFillColor(colors.HexColor('#56645e'));canvas.drawString(42,26,'EDUCATIONAL SUMMARY | No official seal or signature');canvas.drawRightString(553,26,str(doc.page))
SimpleDocTemplate(str(out),pagesize=(595,842),rightMargin=42,leftMargin=42,topMargin=35,bottomMargin=50).build(story,onFirstPage=footer,onLaterPages=footer)
r=PdfReader(out);print({'pages':len(r.pages),'bytes':out.stat().st_size});assert len(r.pages)==1
