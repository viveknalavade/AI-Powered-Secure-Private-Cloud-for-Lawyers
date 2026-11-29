from pathlib import Path
p=Path('tmp/revised-deck/build.mjs')
s=p.read_text(encoding='utf-8')
start=s.index("s=add('','Original architecture artwork")
end=s.index('async function er(',start)
architecture=r"""s=add('System architecture','Updated to the actual project stack. Layer arrangement and color coding follow the original architecture. This is the current local deployment; cloud hosting, payment and SMS integrations are future work. AI requires configured provider credentials.');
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
box(1130,304,235,409,'#F4F8FF','#428BE6');label('ENCRYPTED\nSTORAGE',1140,329,215,65,27,'#164B90',true);tx(s,'Local protected files\n\nAES-256-GCM evidence\n\nVerified downloads\n\nCase access checks\n\nMetadata in MySQL',1148,421,204,252,21,'Arial');
shape(s,'line',1100,380,29,1,'none','#344B62',2);shape(s,'line',1100,549,29,1,'none','#344B62',2);shape(s,'line',1100,670,29,1,'none','#344B62',2);
box(270,734,850,49,'#F1F3F6','#929BA8');label('SUPPORT: Flyway migrations  |  Maven build  |  External meeting links',282,746,824,29,22);
"""
s=s[:start]+architecture+s[end:]
start=s.index("s=add('','Original future-scope slide")
end=s.index("await fs.writeFile(dir+'/manifest.json'",start)
ending=r"""s=add('Future scope','These are proposed extensions, not claims of completed functionality. Current role checks, encrypted uploads, summaries and RAG are already implemented. Evaluate accuracy, privacy, consent and production security before deployment.');
const future=[['Mobile access','Dedicated Android and iOS applications.'],['Scanned-document support','OCR and multilingual text extraction.'],['Digital verification','Credential checks and document-signing integrations.'],['Integrated consultations','Video appointments and payment processing.'],['Better AI evaluation','Measure summary accuracy and source relevance.'],['Production deployment','Cloud hosting, backups, monitoring and load testing.']];
future.forEach((v,i)=>point(s,i+1,v[0],v[1],i<3?75:750,195+(i%3)*175,620));
s=add('Conclusion','Summarizes implemented capabilities without claiming measured time savings or that AI replaces legal judgment. This is a local project demonstration; AI provider access is optional and configuration-dependent.');
const conclusions=[['One organized legal workspace','Clients submit cases; lawyers review and manage them.'],['Less effort in initial review','AI summaries highlight facts before a deeper reading.'],['Protected case information','Encrypted documents and controlled access safeguard files.'],['Clear coordination','Case status, meetings and notifications keep users informed.']];
conclusions.forEach((v,i)=>point(s,i+1,v[0],v[1],90,173+i*124,1250));
tx(s,'AI assists the review. The lawyer makes the decision.',155,708,1160,56,33,'Georgia',BLUE,true,'center');
s=add('','AI-generated humorous closing illustration. The prayer is a student presentation joke, not a promise about marks. Generated with the built-in image generation tool.');manifest.at(-1).title='Ganpati Bappa: presentation prayer';await photo(s,root+'/output/presentation/revised/closing-images/Ganpati-Darshan.png');
s=add('','AI-generated friendly rivalry meme. KANVAS 8.5 is the score supplied by the user; LEX CORE 10/10 is an aspirational joke, not a verified assessment result. No real person is depicted being stepped on.');manifest.at(-1).title='Friendly rivalry: next stop 10/10';await photo(s,root+'/output/presentation/revised/closing-images/Leaderboard.png');
"""
s=s[:start]+ending+s[end:]
s=s.replace("dir+'/candidate.pptx'","dir+'/candidate-v2.pptx'").replace("dir+'/render'","dir+'/render-v2'").replace("dir+'/render/'","dir+'/render-v2/'").replace("dir+'/manifest.json'","dir+'/manifest-v2.json'")
Path('tmp/revised-deck/build-v2.mjs').write_text(s,encoding='utf-8')
f=Path('tmp/revised-deck/finalize.mjs').read_text(encoding='utf-8').replace('candidate.pptx','candidate-v2.pptx').replace('Lex-Core-Revised-Presentation.pptx','Lex-Core-Final-Presentation.pptx').replace('explicitTotalSlideCount:28','explicitTotalSlideCount:30').replace('validation-final.json','validation-v2.json')
Path('tmp/revised-deck/finalize-v2.mjs').write_text(f,encoding='utf-8')
