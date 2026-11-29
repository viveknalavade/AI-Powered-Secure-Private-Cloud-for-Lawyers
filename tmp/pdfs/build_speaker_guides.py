from pathlib import Path
import json,re,collections,html,zipfile
from reportlab.platypus import SimpleDocTemplate,Paragraph,Spacer,PageBreak,Table,TableStyle,KeepTogether,Image
from reportlab.lib.styles import getSampleStyleSheet,ParagraphStyle
from reportlab.lib import colors
from reportlab.lib.enums import TA_LEFT
from reportlab.lib.pagesizes import A4
from pypdf import PdfReader
R=Path(__file__).resolve().parents[2];OUT=R/'output/pdf/presentation-speaker-guides';OUT.mkdir(parents=True,exist_ok=True)
S=json.loads((R/'tmp/database/schema.json').read_text())
styles=getSampleStyleSheet()
for name,size,leading,col in [('TitleX',27,32,'183D38'),('H1X',18,23,'183D38'),('H2X',13,17,'286E62'),('BodyX',10.5,15,'22332F'),('SmallX',8.7,12,'42534E'),('CodeX',7.8,10.4,'243D37')]:
 styles.add(ParagraphStyle(name,fontName='Helvetica',fontSize=size,leading=leading,textColor=colors.HexColor('#'+col),spaceAfter=8,keepWithNext=name.startswith('H')))
styles['CodeX'].fontName='Courier'
styles['CodeX'].spaceAfter=2
story=[];role=''
def p(t,style='BodyX'):story.append(Paragraph(html.escape(t).replace('\n','<br/>'),styles[style]))
def h(t):p(t,'H1X')
def sh(t):p(t,'H2X')
def say(t):
 story.append(Table([[Paragraph(html.escape(t).replace('\n','<br/>'),styles['BodyX'])]],colWidths=[475],style=TableStyle([('BACKGROUND',(0,0),(-1,-1),colors.HexColor('#EDF5F0')),('BOX',(0,0),(-1,-1),.5,colors.HexColor('#B8D0C3')),('LEFTPADDING',(0,0),(-1,-1),12),('RIGHTPADDING',(0,0),(-1,-1),12),('TOPPADDING',(0,0),(-1,-1),10),('BOTTOMPADDING',(0,0),(-1,-1),9)])));story.append(Spacer(1,9))
def bullets(items):
 for i,t in enumerate(items,1):p(str(i)+'. '+t)
def tab(rows,widths=[142,333],small=True):
 data=[[Paragraph(html.escape(str(v)).replace('\n','<br/>'),styles['SmallX' if small else 'BodyX']) for v in row] for row in rows]
 t=Table(data,colWidths=widths,repeatRows=1,hAlign='LEFT');t.setStyle(TableStyle([('BACKGROUND',(0,0),(-1,0),colors.HexColor('#DAEAE2')),('VALIGN',(0,0),(-1,-1),'TOP'),('GRID',(0,0),(-1,-1),.35,colors.HexColor('#CBD8D2')),('LEFTPADDING',(0,0),(-1,-1),7),('RIGHTPADDING',(0,0),(-1,-1),7),('TOPPADDING',(0,0),(-1,-1),7),('BOTTOMPADDING',(0,0),(-1,-1),7)]));story.append(t);story.append(Spacer(1,10))
def page():story.append(PageBreak())
def start(n,title,time):
 global story,role
 story=[];role=f'ROLE {n}';p('SECURE LAWYER CLOUD / LEX CLOUD','SmallX');p(title,'TitleX');p(f'{role}  |  Suggested speaking time: {time}','H2X')
 p('A rehearsal guide in simple spoken English. Read the shaded scripts naturally; use the reference sections to prepare for questions. Timings are suggestions, not a fixed presentation requirement.')
def footer(c,d):
 c.setStrokeColor(colors.HexColor('#CBD8D2'));c.line(48,43,547,43);c.setFont('Helvetica',8);c.setFillColor(colors.HexColor('#536963'));c.drawString(48,29,f'Secure Lawyer Cloud | {role} | Classroom presentation guide');c.drawRightString(547,29,str(d.page))
def save(name):
 path=OUT/name;SimpleDocTemplate(str(path),pagesize=A4,rightMargin=48,leftMargin=48,topMargin=43,bottomMargin=58,title=name.replace('_',' '),author='Secure Lawyer Cloud Project').build(story,onFirstPage=footer,onLaterPages=footer);print(name,len(PdfReader(path).pages),'pages')
def team():
 sh('The speaking order and handovers')
 tab([['Speaker','Responsibility'],['1 - Your friend','Introduce the app, user problems, implemented solutions and the time-saving objective. About 3 minutes.'],['2 - You / Vivek','Fictional marker story, client-to-lawyer app journey, summary, rejection, SQL joke and acceptance. About 5-6 minutes.'],['3 - Database presenter A','Why MySQL; data types; users, clients, lawyers, admins, legal_cases, documents, case_history, lawyer_reviews. About 5 minutes.'],['4 - Database presenter B','AI, meetings, notifications, audit/support tables; explain all relationships. About 5 minutes.'],['5 - Final presenter','Prioritized future scope, honest current boundaries and conclusion. About 2 minutes.']])
 p('Suggested total: 20-21 minutes plus questions. The database references are deliberately detailed: study them, but do not read every column aloud unless the teacher requests it. Replace speaker numbers with your teammates\' names.')
def sources():
 sh('What this guide is based on')
 p('Your supplied class.pptx (1).pdf: introduction/problem statements on pages 2-3 and future scope/conclusion on pages 10-11. The room-rental photos are presentation-style references only. Actual schema: the project\'s read-only MySQL export (16 tables, 165 columns, 17 FK constraints). Implementation evidence: README.md and docs/phase-3.md through docs/phase-14.md. The reference PDF\'s unrelated timeline/marketing pages and different architecture were not treated as implemented features. No private user records or credentials are included.','SmallX')

start(1,'Introduction, problems and solutions','3 minutes')
team();page();h('Your opening script')
say('Good morning, sir and everyone. Our project is Secure Lawyer Cloud, which we are presenting as Lex Cloud. It is a web application that connects clients with lawyers and keeps their case information, documents and next steps in one organized workspace.')
say('A lawyer first needs to understand what happened, who is involved and what evidence is available. When a case contains several long documents, finding these details manually can take time. At the same time, the lawyer must protect confidential information and manage several clients.')
say('Our application addresses this initial review problem. A client selects a lawyer, submits a case and adds supporting documents. The assigned lawyer can request an AI-generated summary containing the people involved, key facts, important dates and issues to review. This helps the lawyer understand the case faster and then decide whether to accept or reject it.')
say('The summary is an aid to initial review. It does not replace the original evidence or the lawyer\'s judgment. The lawyer can open the original documents and ask document-based questions to examine the relevant details.')
say('After acceptance, the lawyer and client can coordinate meetings and receive in-app updates. Separate client, lawyer and administrator roles help keep the responsibilities clear.')
sh('A natural handover to your story')
say('Instead of describing every screen, we will now explain the workflow using a small fictional classroom case. Vivek will show how a missing marker becomes a case in our application.')
page();h('Explain problems and what we resolved')
tab([['Problem','Our implemented response'],['Slow initial reading','AI case insights organize the narrative and supported document text into eight sections. Designed to reduce initial review effort; no measured percentage reduction is claimed.'],['Finding one fact inside files','Document Q&A retrieves relevant excerpts and returns source references. The assigned lawyer still checks the source.'],['Scattered case details','One case record links the selected client, lawyer, documents and history.'],['Confidential document handling','Uploaded evidence is encrypted; APIs check role and case ownership before access. Case narrative text itself is not claimed to be application-level encrypted.'],['Unclear case progress','Lawyer decisions appear in case history and private in-app notifications.'],['Coordination','Case-based online/offline meeting scheduling and client responses. Online meeting links are supported; embedded video calls are future scope.']])
sh('If asked about development challenges')
bullets(['Long narratives caused a MySQL row-size issue during early development. The project used TEXT for case descriptions and additional information.','Duplicate submissions and simultaneous decisions required retry keys, transactions, unique constraints, row locks and version checks.','Lawyer discovery and selection depend on professional approval and availability in the packaged demo flow. Prepare these accounts before class.','External AI requires private configuration and available quota. Provider failure is shown honestly; the app must not invent a summary.'])
page();h('Practice instructions for the team')
bullets(['Use the same project name throughout. Say Lex Cloud is the presentation name for the Secure Lawyer Cloud application.','Introduce the story as fictional. Tejas sir plays the client, your SQL teacher plays the lawyer, and Vivek plays the accused student. No teacher needs to act or reply for the script to work.','Use demo accounts and fictional documents. Never project API keys, passwords or real confidential records.','Rehearse transitions, not just individual speeches. Keep the app operator ready before each handover.','Explain completed features in present tense and proposed features in future tense. The current app is demonstrated locally, not as an already deployed production cloud.'])
sh('Questions you may receive')
tab([['Question','Simple answer'],['Does the lawyer stop reading files?','No. The summary supports initial triage and points to details; important evidence still needs human review.'],['How much time does it save?','We have not conducted a controlled timing study. Our design reduces the effort of finding and organizing initial facts.'],['Does AI accept the case?','No. The lawyer chooses Accept or Reject.'],['Why is this different from a folder?','A folder stores files. Our app connects files to cases, assigned participants, decisions, AI support and meeting updates.']]);sources();save('01_Introduction_Problems_and_Solutions.pdf')

start(2,'Your story: the missing marker and the SQL case','5-6 minutes')
h('Set up the scene before class')
bullets(['Use three fictional roles: Tejas sir is the client/complainant, SQL sir is the lawyer and Vivek is the accused student. Say "allegedly" because a complaint is not proof. The accused does not need an app account.','Prepare a verified, active lawyer account with availability enabled, and a separate demo client. Choose that lawyer before submitting each case. Prepare two separate cases to demonstrate rejection and acceptance.','Have a short typed PDF/DOCX statement ready. A photo or scanned document alone may not produce extractable text; OCR is not implemented.','Check the AI configuration in private before presenting. AI generation and RAG questions require explicit lawyer action/consent. Do not depend on a new provider response arriving instantly.','If necessary, use a genuinely saved result from rehearsal and say it was prepared earlier. Do not label the sample summary printed here as real model output.'])
sh('The story has two separate cases')
p('Case A: the fictional missing marker. Use it to show submission, evidence, summary and rejection. Case B: the deliberately silly "SQL is not needed" dispute. Use it to explain fit/expertise, acceptance and meetings. These are classroom demonstrations, not real legal claims or legal advice.')
page();h('Act 1 - The marker disappears')
sh('SHOW: the client sign-in / registration screen')
say('Sir, let us imagine a completely fictional case. Tejas sir is our client, you are the lawyer, and I am the student accused of taking a marker. Only for this presentation, sir - please do not add it to my attendance record!')
say('Tejas sir says that his marker was on the classroom desk and later it was missing. He believes I picked it up. In the app, that is an allegation entered by the client. The system should not automatically decide that I am guilty.')
sh('SHOW: Find lawyers and a professional profile')
say('First, Tejas sir registers as a client. He can browse lawyer profiles and compare specialization, experience, location and consultation details. For our demonstration, he selects your lawyer profile.')
say('The administrator has already checked the demo lawyer profile, and the lawyer is available. The administrator manages verification; they do not read private case files just because they are an admin.')
sh('SHOW: case submission form')
say('Now Tejas sir enters the case title, what happened, the incident date and location. He submits the case to the selected lawyer. Submission means the case has reached that lawyer - it does not mean the lawyer has accepted it.')
sh('Use these fictional form values')
tab([['Field','Example'],['Title','The missing classroom marker - fictional demo'],['Category','Use an available suitable category, or General if that option exists. Do not invent a dropdown option during the demo.'],['Date and location','Choose a past or current demo date; Classroom - SQL lecture room.'],['Description','During a fictional SQL lecture, Tejas sir left a blue marker on the front desk. Later the marker was missing. Tejas sir alleges that Vivek picked it up. Vivek says he borrowed it for another board and intended to return it. No independent evidence of dishonest intent has been established.'],['Additional information','Fictional classroom role-play only. Tejas sir wants the marker returned and the sequence of events clarified.']])
page();h('Act 2 - Evidence and the lawyer\'s first look')
sh('SHOW: open the submitted case, then its Documents area')
say('After submitting the case, the client opens it and uploads supporting documents from the document section. For our example, this is a typed statement explaining the missing marker. The file is linked to this case and stored encrypted.')
sh('SHOW: switch to the prepared lawyer session and open the assigned case')
say('Now you log in as the lawyer. You can see the cases assigned to you. You do not have to search through every client\'s files because this workspace already groups the case details and evidence together.')
sh('SHOW: AI case insights; request analysis or open the saved rehearsal result')
say('Suppose the case had many pages. You can request an AI summary to understand the initial story. It organizes who is involved, the key facts, important dates and issues that still need checking. It helps you decide where to focus your reading.')
say('For this example, the important point is not just "Vivek took a marker." It is that Tejas sir made an allegation, Vivek gives a different explanation, and the available material does not prove every disputed point. A useful summary should preserve that uncertainty.')
sh('Illustrative summary only - actual AI output can differ')
tab([['Insight section','What the example can illustrate'],['Case summary','A marker went missing; the parties disagree about whether it was borrowed or improperly taken.'],['Important dates','The incident date supplied in the fictional statement.'],['People / parties','Tejas sir: client; Vivek: accused student.'],['Key facts','Marker on desk; later missing; allegation and borrowing explanation.'],['Legal concerns','Facts and intent need professional review; no automatic guilt finding.'],['Key issues','Who took it, permission, intended return and available evidence.'],['Risk / priority','Avoid a definite conclusion without sufficient evidence.'],['Recommended next steps','Check the source statement, clarify the accounts and inspect further evidence.']])
page();h('Act 3 - Ask a question, then reject Case A')
sh('OPTIONAL SHOW: prepare document index, then document Q&A')
say('If you want one specific detail, you can ask: "What does the uploaded statement say about why Vivek picked up the marker?" Document Q&A retrieves relevant text and returns an answer with source excerpts. You can check that excerpt against the document.')
p('Keep this explanation short: RAG means retrieval-augmented generation. The app retrieves relevant document passages before asking the model to answer. RAG access is for the assigned lawyer. Client access to saved case insights is a different feature.')
sh('SHOW: Reject, with a professional fictional note')
say('After reviewing it, sir, you might say: "I teach SQL. This marker case is not the type of work I want to take on." Fair enough, sir - the marker can wait, but a missing semicolon cannot!')
p('Pause briefly. Then connect the joke to the real feature:')
say('In a real case, the lawyer decides based on suitability, expertise and capacity. Here you can reject the case and enter a reason. The client can see the decision and history. AI does not click Reject for you.')
p('Suggested demo note: "This fictional matter is outside the work I am taking on. I am declining the case after initial review." Do not claim rejection proves the complaint is false. Do not attempt to accept this same rejected case later; prepare the second case separately.')
page();h('Act 4 - The case that interests SQL sir')
sh('SHOW: a different, already submitted fictional case')
say('Now, sir, there is another case. Someone has announced, "SQL is not needed. We can manage everything in one Excel sheet." Suddenly, I think this case has your full attention!')
say('You might say, "The marker case was not for me. But this one? I will fight for it - with a proper JOIN!"')
p('Pause once. Do not ask the teacher to perform the line. Make the fictional nature explicit:')
say('Of course, this is only our classroom joke, not a real legal claim. The point is that a different case can be a better fit for a lawyer\'s expertise. The same app workflow supports that decision.')
sh('SHOW: Accept on Case B')
say('You review this separate case and choose Accept. The client can now see the accepted status. Acceptance means the lawyer agrees to take the case forward; it does not mean the case has been won.')
sh('SHOW: Meetings, then the client response and notification')
say('The lawyer can propose an online or offline meeting. The client can respond, and both sides receive the relevant in-app updates. The case, evidence, decision and meeting information stay connected.')
sh('Your closing line and database handover')
say('So our app helps the lawyer understand the initial case faster, inspect the evidence and decide the next step. It organizes the work; it does not replace legal judgment. And since this second case is about SQL, let us show the database that makes the whole workflow possible. Our next two teammates will explain the tables and their relationships.')
page();h('Your rehearsal cue card')
tab([['Cue','Say / do'],['1. Fictional roles','Tejas = client, SQL sir = lawyer, Vivek = accused.'],['2. Client journey','Register, find/select lawyer, submit case.'],['3. Evidence','Open the saved case and upload the typed statement.'],['4. Lawyer review','Open assigned case; request/open real saved AI insights.'],['5. Meaning','People, facts and uncertainty; lawyer checks originals.'],['6. Reject marker case','Professional reason; client sees decision.'],['7. Separate SQL case','One short joke; accept the different case.'],['8. Coordinate','Propose meeting, show response and notification.'],['9. Handover','"Let us show the SQL behind the story."']])
sh('If the demonstration does not cooperate')
bullets(['AI unavailable: say "The provider is unavailable right now; this is the saved result from our rehearsal" only if it really is saved. Otherwise explain the panel without fabricating output.','No lawyer selectable: check the prepared account is active, verified and available. Do this before class, not by changing database rules during the presentation.','Cannot see Upload: use the client account, open its submitted case and find the Documents section. The lawyer account is not the client upload role.','Wrong screen after switching accounts: use separate browser sessions or sign out and sign in deliberately. Refresh may lose an in-memory token; rehearse the exact session switching.','Do not call the fictional accused a registered criminal, and do not claim the summary removes the need to inspect original evidence.'])
sources();save('02_Vivek_Story_and_App_Demo.pdf')

# Every column receives an explicit purpose and a reason for its actual SQL type.
purpose={
'id':'Identifies this row independently of names or descriptions.', 'user_id':'Connects the role profile to its common login account.', 'account_role':'Ensures the profile links to a user with the matching role.',
'full_name':'Stores the display name.', 'email':'Stores the login/contact email; uniqueness prevents duplicate email accounts.', 'phone':'Stores a contact number including formatting such as a leading +; it is not a quantity for arithmetic.', 'password_hash':'Stores the BCrypt password hash, not the original password.', 'role':'Selects CLIENT, LAWYER or ADMIN for authorization.', 'active':'Records whether the account is enabled.', 'version':'Stores the entity revision used to detect conflicting updates.', 'token_version':'Stores an authentication revision so older tokens can be invalidated.',
'address':'Stores a written street/contact address.', 'city':'Stores the city for profile display/filtering.', 'state':'Stores the geographic state.', 'bar_registration_number':'Stores the professional registration identifier; it can contain letters and is unique here.', 'specialization':'Stores the lawyer\'s practice area used in discovery.', 'years_of_experience':'Stores a whole-number experience value; the CHECK limits it to 0 through 80.', 'profile_image_path':'A retained schema/entity field for a profile-image path. Do not present it as the currently active upload mechanism; profile_photo also exists.', 'languages':'Stores the profile\'s language text. This is not a separate normalized language relationship.', 'education':'Stores written qualifications.', 'professional_experience':'Stores the longer professional work description.', 'biography':'Stores the public profile introduction.', 'consultation_type':'Stores ONLINE, OFFLINE or BOTH.', 'verification_status':'Stores the administrator-verification state of the lawyer.', 'available':'Records whether the lawyer is available for new work.', 'consultation_fee':'Stores the consultation amount precisely, with two fractional digits.', 'profile_photo':'Stores profile image bytes; this is different from encrypted case-document files.',
'client_id':'Identifies the client profile participating in this record.', 'lawyer_id':'Identifies the lawyer profile participating in this record.', 'submission_key':'Identifies a client submission attempt so a retry need not create a duplicate case.', 'title':'Stores a concise case heading.', 'category':'Stores the case category text.', 'description':'Stores the client\'s longer case narrative.', 'incident_date':'Stores the incident calendar date when known.', 'location':'Stores where the incident occurred.', 'additional_information':'Stores optional extra narrative.', 'status':'Stores the workflow status of this row.', 'decision_note':'Stores the lawyer\'s client-visible explanation of the decision.',
'case_id':'Connects this record to its legal case.', 'uploaded_by':'Identifies the client profile that uploaded the evidence; its FK references clients, not users.', 'original_file_name':'Preserves the user-facing filename for display/download.', 'storage_name':'Stores an internal unique storage name, avoiding filename collisions.', 'media_type':'Stores the file content/MIME type.', 'file_size':'Stores the file size in bytes; the CHECK currently permits 1 through 5,242,880 bytes.', 'checksum':'Stores the SHA-256 digest as a fixed 64-character hexadecimal value for integrity checking.', 'nonce':'Stores the 12-byte AES-GCM nonce; it is not the encryption key.', 'key_id':'Identifies which externally configured encryption key is needed; the secret key itself is not stored here.', 'encryption_status':'Records the supported encryption scheme, restricted to AES_256_GCM.',
'actor_id':'Identifies the user who performed the recorded action.', 'note':'Stores optional context for a history event.', 'rating':'Stores a whole-number score; CHECK restricts it to 1 through 5.', 'comment':'Stores the written review.',
'request_key':'Identifies an operation attempt to coordinate retries or concurrent requests; its uniqueness scope depends on this table.', 'started_at':'Records when this operation started.', 'completed_at':'Records when this operation completed; NULL can mean it has not completed.', 'source_hash':'Stores a fixed-length digest of source inputs to detect changed/stale source content.', 'encrypted_result':'Stores the encrypted saved AI summary payload.', 'model':'Records which AI model produced the result.', 'embedding_model':'Identifies the embedding model used to create the retrieval index.', 'encrypted_index':'Stores the encrypted retrieval index for the case, including its retrieval data.', 'question_started_at':'Records a currently claimed question operation so overlapping work can be controlled.', 'question_key':'Identifies the question attempt; it does not store the question text or its answer.',
'starts_at':'Stores the planned meeting start time.', 'ends_at':'Stores the planned meeting end time; CHECK requires it to be after the start.', 'type':'Stores the allowed kind of meeting.', 'destination':'Stores the meeting location or online meeting URL.', 'notes':'Stores optional meeting details.', 'response_note':'Stores the client\'s response/rescheduling explanation.', 'recipient_id':'Identifies the user whose private inbox receives the notification.', 'meeting_id':'Stores an optional meeting reference value; no physical foreign key is declared for this column.', 'event_key':'Identifies a notification event; together with recipient_id it prevents duplicate delivery records.', 'message':'Stores the concise notification text.', 'read_at':'Stores when the notification was read; NULL means unread.',
'target_id':'Identifies the target of an administrative action. This table has no FK for target_id.', 'action':'Stores the kind of administrative action.', 'reason':'Stores the explanation supplied for the administrative action.', 'prefix':'Identifies a generated-ID family such as CA_.', 'next_value':'Stores the next numeric counter value for that prefix.',
'installed_rank':'Orders Flyway migration history rows and identifies each history entry.', 'script':'Stores the migration script filename/path.', 'installed_by':'Records the database user that applied a migration.', 'installed_on':'Records the migration application timestamp.', 'execution_time':'Records migration execution duration in milliseconds.', 'success':'Records whether the Flyway migration succeeded.', 'created_at':'Records when the row was created.', 'updated_at':'Records when the row was last updated.'}
overrides={('case_document_indexes','state'):'Stores the indexing job state: RUNNING, READY, EMPTY or FAILED. UI-derived states can differ from persisted states.',('case_summaries','state'):'Stores the summary job state: RUNNING, COMPLETE or FAILED.',('flyway_schema_history','version'):'Stores the migration version label, not an entity-lock counter. Version labels are textual and may contain separators.',('flyway_schema_history','description'):'Stores the migration description.',('flyway_schema_history','type'):'Stores the migration type.',('flyway_schema_history','checksum'):'Stores Flyway\'s integer migration checksum, not a SHA-256 document hash.',('notifications','type'):'Stores the notification event category.',('admin_activity','actor_id'):'Stores the acting administrator\'s user ID as audit data. Unlike case_history.actor_id, there is no declared FK here.',('admin_control','id'):'Identifies the single coordination row. CHECK requires id = 1; locking it serializes sensitive admin operations.'}
def reason(t,c,typ):
 if typ.startswith('varchar'):
  n=re.search(r'\d+',typ)[0]
  if c=='id' or c.endswith('_id') and c not in ['key_id']:return 'VARCHAR permits prefixed text IDs of changing length. The '+n+' is a chosen capacity, not a claim that every value has that length; FK types are kept compatible.'
  if c=='password_hash':return 'BCrypt is encoded as 60 characters. CHAR(60) could also work; VARCHAR(60) is the implemented choice, not a security requirement.'
  return f'VARCHAR({n}) stores variable-length text up to the chosen character limit. This limit is a schema/application design choice, not a mandatory universal length.'
 if typ.startswith('char'):return 'CHAR(64) fits a SHA-256 hexadecimal digest because its encoded length is always 64 characters.'
 if typ=='bigint':return 'BIGINT is an 8-byte whole number matching a Java Long-style counter/size. INT could hold current small values; BIGINT provides headroom, not a speed advantage.'
 if typ=='int':return 'INT is a 4-byte whole number; fractional values are not meaningful here and the expected range fits.'
 if typ.startswith('tinyint'):return 'TINYINT stores a small integer used as a Boolean by the app. The (1) does not itself restrict values to 0 and 1.'
 if typ.startswith('decimal'):return 'DECIMAL(10,2) represents exact decimal amounts: up to 8 digits before and 2 after the decimal point. FLOAT could introduce rounding error.'
 if typ.startswith('enum'):return 'ENUM restricts this value to the listed fixed labels. The application also validates allowed values.'
 if typ=='date':return 'DATE stores a calendar date without an unnecessary time of day.'
 if typ.startswith('datetime'):return 'DATETIME(6) stores date/time with microsecond precision; the column does not store a time-zone identifier.'
 if typ=='timestamp':return 'TIMESTAMP records an instant using MySQL session-time-zone conversion; CURRENT_TIMESTAMP supplies the insertion time here.'
 if typ=='text':return 'TEXT holds a longer narrative outside the fixed VARCHAR row budget. It also has a size limit; the app applies its own input limits.'
 if typ=='mediumblob':return 'MEDIUMBLOB stores binary bytes without text encoding/collation. Its database capacity does not imply equally large app uploads are allowed.'
 if typ.startswith('varbinary'):return 'VARBINARY(12) stores up to 12 raw bytes rather than characters. The encryption code supplies a 12-byte nonce.'
 raise ValueError((t,c,typ))
info={
'users':('Common identity and authentication','All three roles share names, email and password handling. A common parent avoids repeating credentials in separate role tables.','Tejas sir\'s fictional login belongs here; the accused student does not need an account.'),
'clients':('Client-specific profile','Separates optional client address/profile data from shared login identity.','Tejas sir\'s client profile links to his users row.'),
'lawyers':('Professional discovery and verification','Stores professional attributes needed for search and selection without adding lawyer-only columns to every user.','SQL sir plays the lawyer; practice specialization in the real app should describe legal work, not school subjects.'),
'admins':('Administrator role profile','Provides a separate role-specific identity linked to a genuine ADMIN user.','The demo admin verifies the prepared lawyer profile; it is not the lawyer\'s client.'),
'legal_cases':('The central case record','Connects one client to one selected lawyer and stores the narrative, location and current workflow state.','Marker case A and SQL joke case B are two distinct rows with different generated case IDs.'),
'documents':('Case evidence metadata','Connects files to a case and uploader; binary case evidence is encrypted in private file storage rather than stored directly in this row.','The typed marker statement produces a document row; the uploaded bytes are encrypted on disk.'),
'case_history':('Case event history','Preserves who changed a case and what happened, instead of losing all history when current status changes.','Rejecting the marker case adds an event linked to that case and the acting lawyer user.'),
'lawyer_reviews':('Case-linked review data','Models one review per case while enforcing that its reviewer and lawyer are actual case participants. Review submission is currently blocked until a completed-case workflow exists.','Do not submit a real review during the marker demonstration or claim acceptance alone qualifies for one.'),
'case_summaries':('Saved AI case insight state','Keeps the latest encrypted summary and generation state separate from the original human-entered case narrative.','One case has at most one current summary-state record, even if analysis is rerun.'),
'case_document_indexes':('Encrypted retrieval index','Keeps one case-level retrieval index for document Q&A and tracks concurrency/freshness; this is not a separate database index per document.','SQL sir asks what the marker statement says; the app retrieves source excerpts from this case\'s prepared index.'),
'meetings':('Case-linked scheduling','Records a schedule and the client\'s response without repeating client/lawyer identity that is already in the case.','After accepting case B, SQL sir proposes a meeting with Tejas sir.'),
'notifications':('Private notification inbox','Stores a recipient-specific event message and read state; separates the inbox from case/history records.','Tejas sir sees the case decision or meeting update. Every notification row in this schema has a case_id.'),
'admin_activity':('Administrative audit record','Stores administrative actor, target, action and reason; case-history events belong in a different table.','Approving the fictional lawyer is an admin action, not a legal case decision.'),
'admin_control':('Single-row administrative lock','Gives sensitive admin changes a shared row to lock so concurrent actions can be serialized.','Two admins changing account access do not bypass the shared coordination step.'),
'id_sequences':('Prefixed-ID allocation','Uses a locked counter per prefix to generate readable IDs transactionally rather than an unsafe MAX(id)+1 query.','A case can receive CA_001; a document DI_001. Actual demo IDs depend on existing counters.'),
'flyway_schema_history':('Migration bookkeeping','Flyway records which schema changes have run, so deployments apply versioned changes consistently.','This is framework metadata, not a client-facing feature and not a case history table.')}
FK=collections.defaultdict(list)
for r in S['fks']:FK[(r[0],r[-1])].append(r)
IDX=collections.defaultdict(list)
for t,n,non,seq,col in S['indexes']:IDX[(t,n,non)].append((int(seq),col))
def concepts():
 page();h('Why create a relational database?')
 say('The application needs persistent records that remain connected after logout. MySQL lets us store the client once, store each case separately and join related records when needed. Foreign keys check valid links, unique constraints prevent duplicates, and transactions keep multi-step changes consistent.')
 tab([['Concept','Explain it simply'],['Table / row / column','A table stores one kind of record; a row is one instance; a column describes an attribute.'],['Primary key','Uniquely identifies a row and cannot be NULL. It need not be numeric.'],['Foreign key','Requires a non-null reference to match an existing referenced key. It does not by itself authorize a user to read that row.'],['UNIQUE','Prevents duplicate key combinations. In MySQL, nullable unique columns can still contain multiple NULL values.'],['NOT NULL / DEFAULT','NOT NULL requires a value. DEFAULT provides a value when omitted, not a substitute for every explicitly invalid value.'],['CHECK','Validates a condition such as rating between 1 and 5; modern MySQL 8 supports enforced checks.'],['INDEX / KEY','An access structure that helps relevant lookups/sorts. It costs storage and extra write work; it does not guarantee every query is faster.'],['Transaction','A group of changes committed or rolled back together, such as a case decision and its history event.'],['Normalization','Separating identities, cases and documents reduces repeated values and update inconsistencies. Do not claim a formally proven normal form for every column; languages is stored as profile text.']])
 page();h('Data types: why these choices?')
 tab([['Question','Answer to rehearse'],['Why VARCHAR(32) for an ID?','The app generates prefixed text such as CA_001, which can grow to CA_1000. VARCHAR handles variable lengths; 32 is reserved capacity. CHAR(32) is possible but would be fixed-width. Numeric surrogate keys would also be valid in a different design.'],['Is VARCHAR always better than CHAR?','No. Our checksum/source_hash uses CHAR(64) because hexadecimal SHA-256 output is fixed length. VARCHAR is suitable for variable-length names, email and prefixed IDs.'],['Why VARCHAR for phone?','A phone number is an identifier, not a quantity. Text preserves a leading + and zeros.'],['Why BIGINT for version rather than INT?','It matches the Java Long revision design and provides a larger range. INT would be enough for today\'s small counts. BIGINT is a design choice, not a guarantee of better performance.'],['How does version work?','An update can require the previously read revision. If another update changed it, the old write is rejected or retried rather than silently overwriting newer data. It is not a table-row count.'],['Why TEXT for narrative?','Long case descriptions need a different storage budget than short labels; the project encountered row-size pressure and used TEXT for narratives. App validation still sets length limits.'],['Why DECIMAL for money?','It preserves exact decimal amounts. DECIMAL(10,2) allows 8 digits before and 2 after the decimal point.'],['Why BLOB and VARBINARY?','They hold bytes, not text. Encrypted summary/index payloads and profile photos are binary. nonce holds 12 bytes.'],['Are all exact limits compulsory?','No. VARCHAR(120), VARCHAR(500) and similar limits are chosen field capacities aligned with app validation. Changing them requires a considered schema/API change.']])
 sh('SQL syntax that the teacher may point at')
 p('ENGINE=InnoDB selects a transactional MySQL engine with foreign-key support. DEFAULT CHARSET=utf8mb4 allows full Unicode character storage. COLLATE=utf8mb4_0900_ai_ci controls text comparison/sorting: ai means accent-insensitive and ci means case-insensitive. It is not encryption. The ID CHECK uses regexp_like(..., \'c\') for case-sensitive matching, so it can enforce uppercase prefixes independently of the default collation.')
 p("Example: ^ADI_[0-9]{3,}$ means start of value, literal ADI_, at least three digits, then end of value. In regex the underscore is literal. The _utf8mb4 prefix before an SQL string declares its character set. CHECK limits valid IDs; it does not generate them.")
 p('An ordinary composite index such as (created_at, id) supports ordering/range access beginning with created_at and a stable ID tie-breaker. It is not two separate indexes. A composite FK such as (case_id, client_id, lawyer_id) checks the tuple together.')
def table_section(t):
 page();title,why,example=info[t];h(t);sh(title);say(why);p('Story connection: '+example)
 cols=[c for c in S['columns'] if c[0]==t]
 p(f'{len(cols)} columns. Read the purpose aloud first; use the following rows as your teacher-question reference. A literal NULL default in this export can also mean no explicit default was recorded; consult the exact DDL below for that distinction.','SmallX')
 rows=[['Column and actual SQL definition','What it stores, and why this type']]
 for _,c,typ,nullable,key,default in cols:
  meaning=overrides.get((t,c),purpose.get(c))
  assert meaning,(t,c)
  fk=any(r[1]==c for (ct,_),rs in FK.items() if ct==t for r in rs)
  tags=('PK; ' if key=='PRI' else '')+('FK member; ' if fk else '')+('NULL allowed' if nullable=='YES' else 'NOT NULL')
  dtype=typ if not typ.startswith('enum') else 'ENUM (values in DDL)'
  rows.append([f'{c}\n{dtype}\n{tags}',meaning+' '+reason(t,c,typ)])
 tab(rows,[151,324]);sh('Keys and indexes - one by one')
 for (ct,n,non),parts in IDX.items():
  if ct!=t:continue
  fields=', '.join(v for _,v in sorted(parts));unique=str(non)=='0'
  if n=='PRIMARY':whykey='Uniquely identifies each row and enforces a non-null key.'
  elif unique:whykey='Prevents duplicate combinations of these values.'
  else:whykey='Supports lookups, ordering or FK-related access beginning with these indexed columns; actual query benefit depends on the query and optimizer.'
  key_why={
   'uk_users_id_role':'Provides the composite referenced key for profile FKs. id is already unique; the tuple lets a profile enforce the matching role as well.',
   'uk_case_participants':'Provides the referenced participant tuple for a review. The case ID is already unique, but the review must also match its client and lawyer.',
   'uk_case_submission':'Prevents the same client/submission-key pair from creating duplicate case records when a request is retried.',
   'uq_meeting_request':'Prevents duplicate meeting creation for the same case and request key.',
   'uq_notification_event':'Allows only one notification for this event per recipient; another recipient can still receive the same event.',
   'idx_lawyers_discovery':'Supports filtering beginning with specialization and then city. It is not automatically equally useful for city-only searches.',
   'idx_users_role_active':'Supports account queries filtering by role and active state.',
   'idx_lawyers_verification':'Supports lookup/filtering by professional verification status.',
   'idx_case_client_date':'Supports retrieving one client\'s cases in creation order with an ID tie-breaker.',
   'idx_case_lawyer_status':'Supports one lawyer\'s cases filtered by status and creation time.',
   'idx_history_case':'Supports a case\'s chronological history with an ID tie-breaker.',
   'idx_document_case':'Supports listing documents for one case in creation order.',
   'idx_review_lawyer_date':'Supports retrieving reviews for one lawyer ordered by date.',
   'ix_meeting_time':'Supports time-based meeting queries. End time after start is enforced by a separate CHECK, not by this index.',
   'ix_notification_inbox':'Supports one recipient\'s inbox ordering by creation time and ID.',
   'ix_notification_unread':'Supports recipient/read-state queries, including unread entries with NULL read_at.',
   'ix_admin_activity_time':'Supports chronological audit listing with id as a stable tie-breaker.',
   'flyway_schema_history_s_idx':'Supports Flyway operations that inspect migration success state.'}
  p(f'{n}: ({fields}). '+key_why.get(n,whykey),'SmallX')
 sh('Foreign keys - exact target and deletion behavior')
 found=False
 for (ct,n),rs in FK.items():
  if ct!=t:continue
  found=True;p(n+': ('+', '.join(r[1] for r in rs)+') references '+rs[0][2]+'('+', '.join(r[3] for r in rs)+'). ON DELETE '+rs[0][4]+'. '+('Deleting the parent deletes matching child notification rows; this is not permission to delete through the app.' if rs[0][4]=='CASCADE' else 'The database blocks deleting a referenced parent while these child records exist.'),'SmallX')
 if not found:p('No foreign-key constraint is declared on this table. Application references or coordination logic can still exist; do not draw a physical FK solely from an *_id column name.','SmallX')
 if t=='id_sequences':p('prefix uses CHARACTER SET ascii and COLLATE ascii_bin: these short generated prefixes use ASCII, and binary collation keeps comparisons exact/case-sensitive. This column overrides the table\'s default utf8mb4 settings. The positive-counter CHECK prevents zero/negative next values.','SmallX')
 if t=='notifications':p('Correction to the earlier presentation: case_id is NOT NULL. Only meeting_id is optional, and meeting_id is not an FK. event_key uniqueness is per recipient, not global.','SmallX')
 sh('CHECK rules and exact CREATE TABLE reference')
 p('The SQL below is the real schema definition, not a proposed redesign. Explain each CHECK by reading its condition: allowed labels, range, fixed role or ID format. Constraints named fk_ validate references; ck_ validate values. An allowed status in SQL does not prove the app exposes every transition.','SmallX')
 sql=[Paragraph(html.escape(line),styles['CodeX']) for line in S['ddl'][t].splitlines()]
 story.append(KeepTogether(sql))
def relations():
 page();h('All relationships - how to explain them')
 say('We describe maximum relationship types as 1:1, 1:M, M:1 and M:N. One client can have many cases, and many cases can belong to one lawyer. Some related records may not exist yet: for example a summary before it is generated. We explain that optionality in words.')
 tab([['Type','Use this example'],['1:1','users to its matching role profile. UNIQUE(user_id) stops a second profile of the same type. A non-client user has no client profile.'],['1:M','clients to legal_cases. One client can submit several different cases. A newly registered client may have none yet.'],['M:1','legal_cases to lawyers. Each case has one assigned lawyer, but a lawyer can have many cases.'],['M:N','clients and lawyers across cases. The legal_cases table implements the association with client_id and lawyer_id; no direct many-to-many FK exists.']])
 p('There are 17 constraints, not 22 relationships. Composite FKs contribute multiple column mappings to the export but still count as one constraint. Every FK column in this schema is NOT NULL; optionality here mainly means a parent can have no child row. notifications.meeting_id is nullable and has no declared FK.')
 page();h('The 17 enforced FK relationships')
 rows=[['Parent -> child','Type and reason']]
 unique_sets=collections.defaultdict(list)
 for (t,n,non),parts in IDX.items():
  if str(non)=='0':unique_sets[t].append(set(c for _,c in parts))
 for (ct,n),rs in FK.items():
  fs=set(r[1] for r in rs);one=any(v<=fs for v in unique_sets[ct]);card='1:1' if one else '1:M'
  rows.append([rs[0][2]+' -> '+ct,card+'; child columns: '+', '.join(r[1] for r in rs)+'. '+('Child reference is unique or is its primary key.' if one else 'Several child rows may reference the same parent.')])
 tab(rows,[185,290])
 page();h('Explain the connected picture')
 img=R/'output/presentation/diagrams/database-connections.png'
 if img.exists():story.append(Image(str(img),width=475,height=267.2))
 bullets(['Start at users. Point to the three matching role profiles and explain the composite user_id/account_role link.','Point to legal_cases. One client submits many cases; one lawyer receives many cases. Each case has one of each.','Move to the case children. Documents, history, meetings and notifications are 1:M; current summary, retrieval index and case review are 1:1.','Explain the additional links: uploader to clients, history actor to users, notification recipient to users, and review participants to clients/lawyers.','Explain the four support tables without FKs. Audit ID fields are application references, not enforced relations.','Conclude: the case ID ties the workflow together; transactions and ownership checks make those links useful safely.'])
 sh('Questions that expose common diagram mistakes')
 tab([['Question','Correct answer'],['Is notifications.case_id optional?','No. It is NOT NULL and an FK in this actual schema. meeting_id is optional but has no declared FK.'],['Does every user have all three profiles?','No. It has its matching role profile in the normal application flow.'],['Are uploaded_by and actor_id the same parent?','No. documents.uploaded_by references clients. case_history.actor_id references users.'],['Is every AI response stored?','Saved case insights are encrypted in case_summaries. RAG questions and answers are not persisted; the encrypted index is stored.'],['One summary forever?','One current summary-state row per case. A rerun updates its state/result, rather than adding a history of summary rows.'],['Do review FKs check only case_id?','No. The case-participant FK checks case_id, client_id and lawyer_id together.'],['Does encryption prove a document is genuine?','No. Encryption protects confidentiality and authenticated encryption checks integrity; it does not prove the claim in a document is true.']])

start(3,'Database part 1: identity, cases and evidence','5 minutes speaking + detailed study reference')
p('Your eight tables: users, clients, lawyers, admins, legal_cases, documents, case_history and lawyer_reviews. The guide explains every one of their columns and includes exact DDL. Keep SQL visible for questions, but summarize the design during the main presentation.')
say('Our story needs persistent data. Tejas sir\'s login goes into users, his client profile into clients, and each complaint into legal_cases. We keep documents and case history in separate tables because a case can have many of each.')
concepts()
for t in ['users','clients','lawyers','admins','legal_cases','documents','case_history','lawyer_reviews']:table_section(t)
page();h('Your five-minute spoken route')
bullets(['Explain why a relational database fits the connected records.','Explain users plus matching profiles as one group; highlight VARCHAR prefixed IDs and UNIQUE email/user_id.','Use two fictional cases to explain legal_cases and its client/lawyer FKs.','Use the uploaded statement to explain documents, encrypted files, checksum and uploader.','Use the rejection action to explain current status versus history.','Briefly explain the review schema and its current blocked workflow. Save column-by-column detail for teacher questions.'])
say('These tables cover identity, case records and evidence. My teammate will now explain the AI records, coordination and support tables, and then connect the whole database through its relationships.')
sources();save('03_Database_Identity_Cases_and_Evidence.pdf')

start(4,'Database part 2: AI, coordination and relationships','5 minutes speaking + detailed study reference')
p('Your eight tables: case_summaries, case_document_indexes, meetings, notifications, admin_activity, admin_control, id_sequences and flyway_schema_history. All their columns, keys and definitions follow, then all 17 FK relationships.')
say('The case is our central record. Around it, we store AI generation state, meetings and notifications. Separate system tables record admin actions, coordinate sensitive changes, generate IDs and track schema migrations.')
sh('Definitions to keep straight')
p('An AI document index is stored retrieval data; it is different from a MySQL INDEX used to speed queries. case_summaries.version is a BIGINT revision, while flyway_schema_history.version is a VARCHAR migration label. notifications.case_id is required. Meeting participants come through the case, not separate meeting client/lawyer columns.')
for t in ['case_summaries','case_document_indexes','meetings','notifications','admin_activity','admin_control','id_sequences','flyway_schema_history']:table_section(t)
relations();page();h('Your five-minute spoken route')
bullets(['Explain one summary-state record and one retrieval-index record per case. Distinguish saved insights from transient document Q&A.','Explain meetings and notification inbox rows using accepted case B.','Group the four support tables by their purpose: audit, lock, ID counter and migration history.','Explain 1:1, 1:M and M:1 with one example each.','Explain clients/lawyers as M:N through cases. Then point to the complete diagram and the FK reference for details.'])
say('Our database keeps related records consistent while separating their responsibilities. With the current implementation explained, our final speaker will describe the next improvements and conclude the presentation.')
sources();save('04_Database_AI_Coordination_and_Relationships.pdf')

start(5,'Future scope and conclusion','2 minutes')
h('Future scope - your spoken script')
say('Our current application demonstrates lawyer discovery, case submission, secure document handling, AI-assisted review and meeting coordination. Our future work focuses on making this workflow more complete and easier to use.')
say('First, we want to add a proper completed-case workflow and then enable reviews only for eligible completed cases. Second, we want to investigate document and professional-credential verification through trusted sources. Uploading a file or encrypting it alone does not prove that it is authentic.')
say('Third, we want to improve the quality and coverage of AI support, including evaluation of summaries and possible OCR for scanned documents. Fourth, we want to prepare for production deployment with secure hosting, backup and recovery, and stronger account recovery and authentication.')
say('Further possibilities include mobile apps, digital signatures, payments and integrated video consultations. These require additional engineering and service integration, so we are presenting them as future features.')
sh('Conclusion - about 40 seconds')
say('To conclude, Secure Lawyer Cloud brings the client, lawyer and case information into one organized workflow. It helps the lawyer get an initial understanding of a case, find relevant document information and decide the next step. MySQL keeps the records connected, access checks restrict private information, and encrypted storage protects uploaded evidence. AI supports the lawyer; the final professional judgment remains human. Thank you. We are ready for your questions.')
page();h('Know the difference: working versus planned')
tab([['Already demonstrated','Future / not yet implemented'],['AI case insights and lawyer document Q&A','Improved evaluations, OCR and broader AI support; no claim that existing output is always correct.'],['Administrator lawyer-profile verification','Trusted-source verification of documents and credentials; no current DigiLocker integration.'],['Responsive browser dashboards','Dedicated Android/iOS apps.'],['Online/offline meeting scheduling and URLs','Embedded video consultation.'],['Encrypted evidence, JWT and role/case checks','Production deployment, stronger account recovery/authentication and operational backup readiness.'],['Review table and participant constraints','Completed-case workflow and eligible review submission.'],['Consultation fee in profile','Payment gateway and payment transaction workflow.'],['Local application demonstration','An operated production cloud service with tested capacity and availability commitments.']])
sh('If asked, "What will you build first?"')
say('We would first complete the case lifecycle, then enable eligible reviews. In parallel, we would validate AI quality and prepare the security and recovery operations needed before hosting real confidential case data.')
sh('If asked, "Have you solved lawyer time completely?"')
say('No. We address the initial effort of collecting and locating case facts. We have not measured a guaranteed time saving, and important evidence still requires professional review.')
page();h('Short alternative if time is running out')
say('Our next steps are a completed-case workflow, trusted document verification and production readiness. Our project already demonstrates how client submissions, lawyer review, encrypted evidence and AI assistance can work together. It supports faster initial understanding while keeping the decision with the lawyer. Thank you.')
sh('Team accuracy checklist')
bullets(['Call the marker and SQL stories fictional. Do not present them as real legal complaints.','Say "designed to reduce initial review effort," not a made-up time-saving percentage.','Do not say the lawyer never needs to read original evidence.','Say the lawyer triggers AI and chooses Accept or Reject. A submission is not acceptance; acceptance is not a win.','Do not claim every field in MySQL is encrypted. Uploaded evidence and saved AI/index payloads are encrypted; other records have access controls.','Keep future features separate from working features. A SQL CHECK allowing CLOSED is not a working case-closing API.','For relationships, use 1:1, 1:M, M:1 and M:N, with optionality explained in words.','Correct the earlier PPT claim if it appears: notifications.case_id is NOT NULL; meeting_id is nullable and has no physical FK.'])
sources();save('05_Future_Scope_and_Conclusion.pdf')

# Coverage check: no actual column or table is silently omitted from the study guides.
a=PdfReader(OUT/'03_Database_Identity_Cases_and_Evidence.pdf');b=PdfReader(OUT/'04_Database_AI_Coordination_and_Relationships.pdf')
text='\n'.join(p.extract_text() for r in [a,b] for p in r.pages)
for t,c,*_ in S['columns']:assert c in text,(t,c)
for t in S['tables']:assert t in text,t
assert len(S['columns'])==165 and len(FK)==17
with zipfile.ZipFile(OUT.parent/'Five_Speaker_Guides.zip','w',zipfile.ZIP_DEFLATED) as z:
 for f in sorted(OUT.glob('*.pdf')):z.write(f,f.name)
print('Verified 16 tables, 165 columns and 17 FK constraints; five PDFs packaged.')
