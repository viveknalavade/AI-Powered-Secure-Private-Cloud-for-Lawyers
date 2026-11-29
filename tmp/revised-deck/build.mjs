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
s=add('','Original architecture artwork retained unchanged from source PDF page 4 at the user’s explicit request. Important implementation distinction: this artwork labels React/Django and proposed external services. The current project uses HTML/CSS/JavaScript, Spring Boot 3, MySQL 8 and encrypted local file storage. Payment, SMS/email delivery, managed high availability and private-cloud deployment are not asserted as completed features.');manifest.at(-1).title='System architecture (preserved)';await photo(s,dir+'/source-04.png');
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
await er('01_Conceptual-ER-Diagram','ER diagram: core relationships');await er('02_Database-ER-Diagram','ER diagram: all tables');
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
s=add('','Original future-scope slide preserved from source PDF page 10. These are proposed extensions. Existing basic dashboards and external meeting links should not be described as future-only; this slide’s analytics/video items refer to richer reporting and integrated video.');manifest.at(-1).title='Future scope (preserved)';await photo(s,dir+'/source-10.png');
s=add('','Original conclusion preserved from source PDF page 11. Explain the local implementation accurately; avoid claiming verified production cloud deployment or measured accuracy/time-saving results.');manifest.at(-1).title='Conclusion (preserved)';await photo(s,dir+'/source-11.png');
await fs.writeFile(dir+'/manifest.json',JSON.stringify(manifest,null,2));
await (await PresentationFile.exportPptx(p)).save(dir+'/candidate.pptx');
await fs.mkdir(dir+'/render',{recursive:true});
for(let i=0;i<p.slides.items.length;i++){const slide=p.slides.items[i];const blob=await p.export({slide,format:'png',scale:1});await fs.writeFile(dir+'/render/'+String(i+1).padStart(2,'0')+'.png',new Uint8Array(await blob.arrayBuffer()));}
console.log('Exported '+p.slides.items.length+' slides.');

