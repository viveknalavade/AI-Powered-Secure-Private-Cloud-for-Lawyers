import fs from 'node:fs/promises';
import {FileBlob,SpreadsheetFile} from '@oai/artifact-tool';
const dir='C:/Users/Vivek/OneDrive/Desktop/lawyer/outputs/alternate_test_cases';
const path=`${dir}/ERPNext_Alternative_Test_Cases.xlsx`;
const w=await SpreadsheetFile.importXlsx(await FileBlob.load(path));
for(const [name,n] of [['Functional',25],['Integration',25],['System',15]]) {
 const s=w.worksheets.getItem(name);
 const expected=s.getRange(`N6:N${n}`).values;
 s.getRange(`O6:S${n}`).values=expected.map(([result])=>[
  `Sample: ${result}`,'Pass','Pass','Pass','Simulated results for illustration only; not executed in any browser.'
 ]);
 console.log((await w.inspect({kind:'table',range:`${name}!O6:S7`,tableMaxRows:2,tableMaxCols:5,maxChars:1600})).ndjson);
 const preview=await w.render({sheetName:name,range:'O5:S7',scale:1,format:'png'});
 await fs.writeFile(`${dir}/${name}_results_preview.png`,new Uint8Array(await preview.arrayBuffer()));
}
await (await SpreadsheetFile.exportXlsx(w)).save(path);
console.log('Sample results added for all 50 cases.');
