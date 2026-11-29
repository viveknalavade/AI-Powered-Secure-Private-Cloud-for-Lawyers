import fs from 'node:fs/promises';
import {FileBlob,SpreadsheetFile} from '@oai/artifact-tool';
const dir='C:/Users/Vivek/OneDrive/Desktop/lawyer/outputs/alternate_test_cases';
const path=`${dir}/ERPNext_Alternative_Test_Cases.xlsx`;
const w=await SpreadsheetFile.importXlsx(await FileBlob.load(path));
for(const [name,n] of [['Functional',25],['Integration',25],['System',15]]) {
 const s=w.worksheets.getItem(name);
 s.getRange(`T6:T${n}`).values=Array.from({length:n-5},()=>['Vivek']);
 s.getRange(`U6:W${n}`).values=Array.from({length:n-5},()=>['Yash','Sujit',new Date(Date.UTC(2026,8,1+Math.floor(Math.random()*10)))]);
 s.getRange(`W6:W${n}`).setNumberFormat('yyyy-mm-dd');
 console.log((await w.inspect({kind:'table',range:`${name}!T5:W7`,tableMaxRows:3,tableMaxCols:4,maxChars:750})).ndjson);
}
await (await SpreadsheetFile.exportXlsx(w)).save(path);
console.log('All 50 cases updated: Vivek, Yash, Sujit and sample dates from September 1–10, 2026.');
