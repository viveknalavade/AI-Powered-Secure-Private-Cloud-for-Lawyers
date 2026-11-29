import fs from 'node:fs/promises';
import {FileBlob,SpreadsheetFile} from '@oai/artifact-tool';
const dir='C:/Users/Vivek/OneDrive/Desktop/lawyer/outputs/alternate_test_cases';
const path=`${dir}/ERPNext_Alternative_Test_Cases.xlsx`;
const w=await SpreadsheetFile.importXlsx(await FileBlob.load(path));
for(const [name,n,prefix] of [['Functional',25,'FUNC'],['Integration',25,'INT'],['System',15,'SYS']]) {
 const s=w.worksheets.getItem(name);
 s.getRange(`G6:I${n}`).values=Array.from({length:n-5},(_,i)=>['B01','R1.0',`${prefix}-${String(i+1).padStart(3,'0')}`]);
 s.getRange('G2').values=[['Build B01 and release R1.0 are sample values. Requirement numbers are sample identifiers. Synthetic test data must be created before execution.']];
 console.log((await w.inspect({kind:'table',range:`${name}!G5:I7`,tableMaxRows:3,tableMaxCols:3,maxChars:800})).ndjson);
 const preview=await w.render({sheetName:name,range:'G5:I7',scale:1,format:'png'});
 await fs.writeFile(`${dir}/${name}_build_preview.png`,new Uint8Array(await preview.arrayBuffer()));
}
await (await SpreadsheetFile.exportXlsx(w)).save(path);
console.log('Build, release and unique requirement identifiers populated for 50 cases.');
