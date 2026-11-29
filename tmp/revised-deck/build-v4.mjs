import fs from 'node:fs/promises';
import {Presentation,PresentationFile} from '@oai/artifact-tool';
const root='C:/Users/Vivek/OneDrive/Desktop/lawyer';const dir=root+'/tmp/revised-deck';
const p=Presentation.create({slideSize:{width:1440,height:810}});
const BG='#F4F6FA',BLUE='#428BE6',INK='#222831',MUTED='#536472';
let pageNo=0;const manifest=[];
function tx(s,text,x,y,w,h,size=28,font='Georgia',color=INK,bold=false,align='left'){
 const z=s.shapes.add({geometry:'textbox',position:{left:x,top:y,width:w,height:h},fill:'none',line:{fill:'none',width:0}});z.text=text;z.text.style={typeface:font,fontSize:size,color,bold,alignment:align,verticalAlignment:'top',autoFit:'none',wrap:'none',insets:{top:0,bottom:0,left:0,right:0}};return z;
}
function shape(s,g,x,y,w,h,fill,stroke='none',width=0,extra={}){return s.shapes.add({geometry:g,position:{left:x,top:y,width:w,height:h,...extra},fill,line:{fill:stroke,width}})}
function add(title,notes=''){const s=p.slides.add();s.background.fill=BG;pageNo++;manifest.push({number:pageNo,title});if(title){tx(s,title.toUpperCase(),70,38,1300,77,58,'Impact',BLUE);tx(s,String(pageNo).padStart(2,'0'),1340,772,45,25,17,'Arial',MUTED,false,'right');}s.speakerNotes.textFrame.setText(notes);return s;}
async function photo(s,file,x=0,y=0,w=1440,h=810){s.images.add({blob:new Uint8Array(await fs.readFile(file)),contentType:'image/png',position:{left:x,top:y,width:w,height:h},fit:'contain'});}
function subtitle(s,text){tx(s,text,73,122,1300,40,25,'Arial',MUTED);}
function point(s,num,title,body,x,y,w=600){tx(s,String(num).padStart(2,'0'),x,y,55,45,29,'Arial',BLUE,true);tx(s,title,x+65,y,w-65,42,29,'Georgia',INK,true);if(body)tx(s,body,x+65,y+45,w-65,64,23,'Georgia',MUTED);}
let s=add('', 'Original title slide preserved visually from page 1 of class.pptx (2).pdf, including its original wording.');manifest.at(-1).title='Original title';await photo(s,dir+'/source-01.png');
s=add('Introduction','The 12 keyword prompts correspond one-to-one with the original introduction. Expand them verbally using the source page 2. Points 10 and 11 are future plans, not implemented verification integrations.');
const intro=['Confidential legal information','Multiple cases, one workspace','Lengthy document review','Case selection and client meetings','A secure, organized platform','AI summaries and key facts','RAG document question answering','Protected files and authorized access','Acceptance and meeting coordination','Future: digital document verification','Future: verified lawyer credentials','Secure, organized and faster review'];
intro.forEach((v,i)=>point(s,i+1,v,null,i<6?80:755,185+(i%6)*88,615));
s=add('Problem statements','The open right-hand area is reserved for the user’s photo from source page 3. Problems relate to the implemented application. Digital document verification is a future proposal. No claim is made that all competing products lack AI.');
const probs=[['Slow initial case review','Long documents delay the first understanding.'],['Scattered facts and evidence','Case details need one organized workspace.'],['Difficult document search','Finding one relevant passage takes effort.'],['Sensitive client information','Files need encryption and controlled access.'],['Unclear case decisions','Clients need visible status and decision notes.'],['Meeting coordination','Both parties need a clear appointment workflow.']];
probs.forEach((v,i)=>{tx(s,String(i+1)+'. '+v[0],75,160+i*96,750,38,28,'Georgia',INK,true);tx(s,v[1],104,199+i*96,730,35,23,'Georgia',MUTED)});
// Deliberately empty space for the user's photo, matching the requested reserved region.
tx(s,'Photo space',965,720,330,30,18,'Arial','#8B96A4',false,'center');
s=add('System architecture','Updated to the actual project stack. Layer arrangement and color coding follow the original architecture. This is the current local deployment; cloud hosting, payment and SMS integrations are future work. AI requires configured provider credentials.');
function box(x,y,w,h,fill,stroke){shape(s,'roundRect',x,y,w,h,fill,stroke,1.4);}
function label(t,x,y,w,h=32,size=22,color=INK,bold=false){tx(s,t,x,y,w,h,size,'Arial',color,bold,'center');}
function down(x,y,h=16){shape(s,'downArrow',x-7,y,14,h,'#344B62');}
box(75,135,1025,62,'#FFFFFF','#4476CC');label('USERS',90,155,105,30,23,'#5932A2',true);label('CLIENTS',235,155,210);label('LAWYERS',530,155,210);label('ADMINISTRATOR',825,155,230);
down(355,198);down(650,198);down(945,198);
box(75,215,1025,72,'#EEF4FE','#428BE6');label('PRESENTATION\nLAYER',89,230,170,48,21,'#164B90',true);label('HTML5 + CSS3 + JavaScript + Bootstrap 5',285,225,785,30,27,'#183C66',true);label('Browser dashboards and Fetch API',285,258,785,26,21);
down(590,288,14);
box(75,304,1025,144,'#F2F8F0','#4B8750');label('APPLICATION\nLAYER',85,326,160,58,21,'#2C652C',true);label('Java 21 + Spring Boot REST API',267,313,810,34,27,'#2C652C',true);
['Authentication\nand roles','Case\nmanagement','Document\nmanagement','Meeting\nscheduling','In-app\nnotifications'].forEach((t,i)=>{box(265+i*163,356,151,75,'#FFFFFF','#78A87B');label(t,271+i*163,372,139,54,21);});
down(335,449,13);down(865,449,13);
box(75,464,480,140,'#FFF6EC','#DA8E3A');label('SECURITY LAYER',95,475,440,30,24,'#AA5B13',true);tx(s,'AES-256-GCM document encryption\nJWT + BCrypt password hashes\nRole and case-ownership checks',101,516,437,80,22,'Arial');
box(575,464,525,140,'#F6F1FF','#8151BD');label('AI PROCESSING LAYER',589,475,498,30,24,'#6832A1',true);tx(s,'Case summaries and extracted insights\nRAG document Q&A with source excerpts\nGemini / OpenAI provider integration',599,516,480,80,22,'Arial');
down(335,605,13);down(865,605,13);
box(75,620,1025,93,'#FFF1F4','#D35F80');label('DATA LAYER',90,648,170,30,22,'#B8365B',true);label('MySQL 8 + Spring Data JPA / Hibernate',270,630,800,30,26,'#A52D51',true);label('16 tables: users, role profiles, cases, documents, summaries, meetings and more',270,672,800,27,20);
box(1130,304,235,409,'#F4F8FF','#428BE6');label('ENCRYPTED\nSTORAGE',1140,329,215,65,27,'#164B90',true);tx(s,'Local protected files\n\nEncrypted evidence\n\nVerified downloads\n\nCase access checks\n\nMetadata in MySQL',1148,421,204,252,21,'Arial');
shape(s,'line',1100,380,29,1,'none','#344B62',2);shape(s,'line',1100,549,29,1,'none','#344B62',2);shape(s,'line',1100,670,29,1,'none','#344B62',2);
box(270,734,850,49,'#F1F3F6','#929BA8');label('SUPPORT: Flyway migrations  |  Maven build  |  External meeting links',282,746,824,29,22);
async function er(name,title){const s=add('', 'ER diagram verified against the V12 schema: 16 tables, 17 foreign-key constraints. Maximum cardinalities are shown as 1 and M; parents may have no corresponding child records. Additional FKs are explicitly described on the table diagram. Selected attributes only. No invented case_assignment, payments or consultation_request tables.');manifest.at(-1).title=title;
 const nodes=JSON.parse(await fs.readFile(dir+'/'+name+'.json','utf8'));const sc=.5625;
 for(const n of nodes){const a=n.attrs;const v=k=>Number(a[k]||0)*sc;let fill=a.fill||'none';if(n.tag==='rect'&&Number(a.width)===2560)continue;
 if(n.tag==='rect')shape(s,'rect',v('x'),v('y'),v('width'),v('height'),fill,a.stroke||'none',Number(a['stroke-width']||0)*sc);
 if(n.tag==='ellipse')shape(s,'ellipse',v('cx')-v('rx'),v('cy')-v('ry'),v('rx')*2,v('ry')*2,fill,a.stroke||'none',Number(a['stroke-width']||0)*sc);
 if(n.tag==='polygon'){let pts=a.points.split(' ').map(z=>z.split(',').map(Number));let xs=pts.map(z=>z[0]),ys=pts.map(z=>z[1]);shape(s,'diamond',Math.min(...xs)*sc,Math.min(...ys)*sc,(Math.max(...xs)-Math.min(...xs))*sc,(Math.max(...ys)-Math.min(...ys))*sc,fill,a.stroke,Number(a['stroke-width']||2)*sc)}
 if(n.tag==='path'){const m=a.d.match(/^M([0-9.]+),([0-9.]+) H([0-9.]+)/);const bottom=a.d.match(/ V([0-9.]+)/);if(m&&bottom)shape(s,'rect',(Number(m[1])-8)*sc,Number(m[2])*sc,(Number(m[3])-Number(m[1])+16)*sc,(Number(bottom[1])-Number(m[2]))*sc,fill)}
 const pts=n.tag==='polyline'?a.points.split(' ').map(z=>z.split(',').map(Number)):n.tag==='line'?[[Number(a.x1),Number(a.y1)],[Number(a.x2),Number(a.y2)]]:[];
 for(let i=1;i<pts.length;i++){let [x1,y1]=pts[i-1],[x2,y2]=pts[i];shape(s,'line',Math.min(x1,x2)*sc,Math.min(y1,y2)*sc,Math.max(.1,Math.abs(x2-x1)*sc),Math.max(.1,Math.abs(y2-y1)*sc),'none',a.stroke||'#526779',Number(a['stroke-width']||2)*sc,{verticalFlip:(x2-x1)*(y2-y1)<0})}
 if(n.tag==='text'){let size=Number(a['font-size']||28)*sc;let w=n.text.length*size*.70+16;let x=v('x');const anchor=a['text-anchor'];if(anchor==='middle')x-=w/2;if(anchor==='end')x-=w;let font='Arial',color=a.fill||INK;if(Number(a.y)===62){font='Impact';color=BLUE;size=37;w=1350;x=45;}tx(s,n.text,x,v('y')-size*.90,w,size*1.5,size,font,color,a['font-weight']==='700',anchor==='middle'?'center':anchor==='end'?'right':'left');}
 }
}
s=add('ER diagram: core relationships','Maximum cardinalities: users to each matching role profile 1:1; clients and lawyers to cases 1:M; cases to documents and meetings 1:M; cases to summary and review 1:1. Related child records can be absent. Selected attributes, as in the prior diagram.');
function wire(x1,y1,x2,y2){shape(s,'line',Math.min(x1,x2),Math.min(y1,y2),Math.max(.1,Math.abs(x2-x1)),Math.max(.1,Math.abs(y2-y1)),'none','#6A8091',1.6);}
function entity(t,x,y,w=230){shape(s,'rect',x-w/2,y-26,w,52,'#E7F2FA','#24658A',2);tx(s,t,x-w/2+5,y-14,w-10,32,23,'Arial',INK,true,'center');}
function oval(t,x,y,w=170){shape(s,'ellipse',x-w/2,y-17,w,34,'#FFFFFF','#8298A7',1.2);tx(s,t,x-w/2,y-10,w,26,17,'Arial',INK,false,'center');}
function diamond(t,x,y,w=128){shape(s,'diamond',x-w/2,y-30,w,60,'#E1F0E3','#558464',1.6);tx(s,t,x-w/2,y-10,w,26,18,'Arial',INK,true,'center');}
function count(t,x,y){shape(s,'rect',x-14,y-13,28,27,BG);tx(s,t,x-14,y-12,28,28,21,'Arial',INK,true,'center');}
// Every relationship has its own horizontal or vertical lane.
wire(720,174,720,217);wire(350,217,1090,217);wire(350,217,350,274);wire(1090,217,1090,274);
wire(350,326,350,437);wire(350,437,605,437);wire(1090,326,1090,437);wire(835,437,1090,437);
wire(720,463,720,511);wire(195,511,1245,511);
for(const x of [195,545,895,1245])wire(x,511,x,634);
// Attribute connections occupy only the outside or the interior open space.
wire(605,148,530,148);wire(835,148,942,148);wire(942,124,942,165);wire(942,124,975,124);wire(942,165,975,165);
wire(235,300,218,300);wire(218,281,218,323);wire(208,281,218,281);wire(208,323,218,323);wire(1205,300,1220,300);wire(1220,281,1220,323);wire(1220,281,1232,281);wire(1220,323,1232,323);
wire(645,411,645,375);wire(795,411,795,375);
for(const x of [195,545,895,1245]){wire(x,686,x,699);wire(x-85,699,x+80,699);wire(x-85,699,x-85,713);wire(x+80,699,x+80,713);}
entity('users',720,148);oval('id (PK)',445,148);oval('email',1060,124);oval('phone',1060,165);
diamond('Profile',350,217);diamond('Profile',1090,217);count('1',735,193);count('1',365,258);count('1',1105,258);
entity('clients',350,300);entity('lawyers',1090,300);oval('id (PK)',118,281,180);oval('city',118,323,180);oval('id (PK)',1325,281,185);oval('specialization',1325,323,185);
diamond('Submits',460,437);diamond('Assigned',980,437);count('1',365,351);count('1',1105,351);count('M',577,421);count('M',863,421);
entity('legal_cases',720,437);oval('id (PK)',645,358,140);oval('status',795,358,140);count('1',739,488);
const children=[['documents',195,'Contains','id (PK), file name','M'],['meetings',545,'Schedules','id (PK), starts_at','M'],['case_summaries',895,'Summary','id (PK), state','1'],['lawyer_reviews',1245,'Reviewed','id (PK), rating','1']];
for(const [name,x,rel,attr,c] of children){diamond(rel,x,563);count(c,x+20,611);entity(name,x,660,255);oval('id (PK)',x-85,730,120);oval(attr.split(', ')[1],x+80,730,180);}
tx(s,'Rectangle: entity   |   Oval: selected attributes   |   Diamond: relationship   |   1 = one, M = many',75,774,1275,25,17,'Arial',MUTED);
await er('02_Database-ER-Diagram','ER diagram: all tables');
s=add('Key features','Implemented features described from project source. Frontend: HTML/CSS/JavaScript. Backend: Spring Boot. Database: MySQL. AI is optional and requires configured provider access.');
const features=[['Role-based workspaces','Separate client, lawyer and administrator access.'],['Lawyer discovery','Search profiles by practice area and experience.'],['Case submission and decisions','Submit, review, accept or reject with a reason.'],['Encrypted evidence','Upload and download protected case documents.'],['AI case insights','Organize key facts, people, dates and issues.'],['Document Q&A','Ask questions and inspect retrieved excerpts.'],['Meetings and notifications','Coordinate appointments and receive case updates.'],['Verification and audit','Manage professional approval and admin actions.']];
features.forEach((v,i)=>point(s,i+1,v[0],v[1],i<4?75:750,170+(i%4)*140,620));
s=add('How our project is different','Comparison is against a basic file-sharing workflow, not a researched claim that every competing legal product lacks these capabilities. No measured time-saving percentage is claimed.');
const diffs=[['One connected case workspace','Connects participants, evidence, decisions and meetings.'],['AI assistance with source context','Summaries and retrieved excerpts support initial review.'],['The lawyer makes the decision','Acceptance and rejection remain human choices.'],['Privacy within the workflow','Role and ownership checks protect case access.']];
diffs.forEach((v,i)=>point(s,i+1,v[0],v[1],90,170+i*140,1260));
s=add('AI-assisted case review','Adapted to the user’s project from the friend’s analyzer-engine reference. Summary generation and document Q&A are different features. Q&A retrieves source passages; saved case insights have their own encrypted state. Human review remains required.');
subtitle(s,'From case information to a lawyer’s informed decision');
const steps=[['1. Case inputs','Client narrative and\nsupported document text'],['2. AI case insights','Key facts, parties, dates\nand issues to review'],['3. Lawyer review','Check original evidence;\naccept or reject'],['4. Document indexing','Prepare the encrypted\nretrieval index'],['5. RAG questions','Retrieve relevant passages\nfor a case question'],['6. Source checking','Read the answer alongside\nits source excerpts']];
steps.forEach((v,i)=>{let x=75+(i%3)*455,y=i<3?225:485;shape(s,'rect',x,y,395,170,'#FFFFFF','#9AB8DA',2);tx(s,v[0],x+22,y+25,355,40,29,'Georgia',BLUE,true);tx(s,v[1],x+22,y+80,355, 72,24);if(i%3<2)shape(s,'rightArrow',x+405,y+65,40, 35,BLUE);});
tx(s,'AI supports review. It does not decide guilt, guarantee correctness or accept a case.',75,721,1300,42,27,'Georgia',INK,true);
s=add('Database creation','Real schema contains 16 tables and 17 foreign-key constraints. Flyway owns versioned schema migration. Example INSERTs in this deck use fictional data and the separately supplied SQL file, with @now and a test-only @demo_hash. No production data was exported.');
subtitle(s,'MySQL 8 • Schema managed through Flyway migrations');
shape(s,'rect',75,275,865,180,'#FFFFFF');tx(s,'CREATE DATABASE secure_lawyer_cloud\n  CHARACTER SET utf8mb4\n  COLLATE utf8mb4_0900_ai_ci;',100,309,825,130,27,'Consolas','#147D9B',true);
tx(s,'16',1080,220,200,100, 80,'Arial',BLUE,true);tx(s,'database tables',1010,326,320,44,29,'Georgia');tx(s,'17',1080,428,200,100,80,'Arial',BLUE,true);tx(s,'foreign-key constraints',985,535,385,44,29,'Georgia');
tx(s,'Start: .\\backend\\start.ps1',75,640,1200,45,30,'Consolas',INK,true);tx(s,'Slide inserts use fictional records. Full DDL and sample setup are included in the companion SQL file.',75,709,1280,62,23,'Georgia',MUTED);
const tables=JSON.parse(await fs.readFile(dir+'/tables.json','utf8'));
for(const t of tables){s=add(t.table+' table',t.notes+' Source: project SHOW CREATE TABLE export after V12. @now and @demo_hash are setup variables from the companion SQL.');
 tx(s,'SCHEMA EXCERPT',75,140,620,44,29,'Georgia',INK,true);tx(s,t.table==='flyway_schema_history'?'FRAMEWORK HISTORY QUERY':'SAMPLE DATA INSERT',755,140,620,44,29,'Georgia',INK,true);
 for(const [code,x] of [[t.create,75],[t.insert,755]]){const lines=code.split('\n');let size=Math.min(23,Math.floor(490/(lines.length*1.14)));const maxLen=Math.max(...lines.map(l=>l.length));size=Math.min(size,Math.floor(606/(maxLen*.60)));size=Math.max(17,size);shape(s,'rect',x,205,610,505,'#FFFFFF');for(let i=0;i<lines.length;i++)tx(s,lines[i],x+14,223+i*size*1.14,590,size*1.25,size,'Consolas',lines[i].trim().startsWith('--')?MUTED:lines[i].includes('CREATE TABLE')||lines[i].includes('INSERT INTO')||lines[i].includes('SELECT ')?'#147D9B':INK);}
 tx(s,t.caption,75,726,1290,34,25,'Georgia','#28676A',true);tx(s,'Selected columns; full DDL in companion SQL. Fictional data only. @now / @demo_hash are setup variables.',75,773,1250,22,16,'Arial',MUTED);
}
s=add('Future scope','These are proposed extensions, not claims of completed functionality. Current role checks, encrypted uploads, summaries and RAG are already implemented. Evaluate accuracy, privacy, consent and production security before deployment.');
const future=[['Mobile access','Dedicated Android and iOS applications.'],['Scanned-document support','OCR and multilingual text extraction.'],['Digital verification','Credential checks and document-signing integrations.'],['Integrated consultations','Video appointments and payment processing.'],['Better AI evaluation','Measure summary accuracy and source relevance.'],['Production deployment','Cloud hosting, backups, monitoring and load testing.']];
future.forEach((v,i)=>point(s,i+1,v[0],v[1],i<3?75:750,195+(i%3)*175,620));
s=add('Conclusion','Summarizes implemented capabilities without claiming measured time savings or that AI replaces legal judgment. This is a local project demonstration; AI provider access is optional and configuration-dependent.');
const conclusions=[['One organized legal workspace','Clients submit cases; lawyers review and manage them.'],['Less effort in initial review','AI summaries highlight facts before a deeper reading.'],['Protected case information','Encrypted documents and controlled access safeguard files.'],['Clear coordination','Case status, meetings and notifications keep users informed.']];
conclusions.forEach((v,i)=>point(s,i+1,v[0],v[1],90,173+i*124,1250));
tx(s,'AI assists the review. The lawyer makes the decision.',155,708,1160,56,33,'Georgia',BLUE,true,'center');
s=add('','AI-generated humorous closing illustration. The prayer is a student presentation joke, not a promise about marks. Generated with the built-in image generation tool.');manifest.at(-1).title='Ganpati Bappa: presentation prayer';await photo(s,root+'/output/presentation/revised/closing-images/Ganpati-Darshan-v2.png');
s=add('','AI-generated friendly rivalry meme. KANVAS 8.5 is the score supplied by the user; LEX CORE winning is an aspirational joke, not a verified assessment result. No real person is depicted being stepped on.');manifest.at(-1).title='Friendly rivalry: Lex Core';await photo(s,root+'/output/presentation/revised/closing-images/Leaderboard-v2.png');
s=add('Thank you','User-supplied video IMG_1325.MP4 is embedded in this slide. Click the video in PowerPoint slideshow mode to play.');await photo(s,dir+'/video-poster.png',160,140,1120,630);
await fs.writeFile(dir+'/manifest-v2.json',JSON.stringify(manifest,null,2));
await (await PresentationFile.exportPptx(p)).save(dir+'/candidate-v4-base.pptx');
await fs.mkdir(dir+'/render-v4',{recursive:true});
for(let i=0;i<p.slides.items.length;i++){const slide=p.slides.items[i];const blob=await p.export({slide,format:'png',scale:1});await fs.writeFile(dir+'/render-v4/'+String(i+1).padStart(2,'0')+'.png',new Uint8Array(await blob.arrayBuffer()));}
console.log('Exported '+p.slides.items.length+' slides.');



