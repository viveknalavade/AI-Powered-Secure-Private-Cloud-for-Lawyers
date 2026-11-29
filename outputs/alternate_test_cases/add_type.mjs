import fs from 'node:fs/promises';
import {FileBlob, SpreadsheetFile} from '@oai/artifact-tool';
const dir='C:/Users/Vivek/OneDrive/Desktop/lawyer/outputs/alternate_test_cases';
const path=`${dir}/ERPNext_Alternative_Test_Cases.xlsx`;
const wb=await SpreadsheetFile.importXlsx(await FileBlob.load(path));
for(const [name,n] of [['Functional',25],['Integration',25],['System',15]]) {
 const s=wb.worksheets.getItem(name);
 const before=JSON.stringify(s.getRange(`A1:W${n}`).values);
 s.getRange('X5').copyFrom(s.getRange('D5'),'all');
 s.getRange('X5').values=[['TESTCASE TYPE']];
 s.getRange(`X6:X${n}`).copyFrom(s.getRange(`D6:D${n}`),'all');
 s.getRange(`X6:X${n}`).values=Array.from({length:n-5},()=>[name]);
 s.getRange(`X1:X${n}`).format.columnWidth=22;
 const t=s.tables.items[0];
 const props={name:t.name,style:t.style,showHeaders:t.showHeaders,showTotals:t.showTotals,showBandedColumns:t.showBandedColumns,showFilterButton:t.showFilterButton};
 t.delete();
 const expanded=s.tables.add(`A5:X${n}`,true,props.name);
 for(const k of ['style','showHeaders','showTotals','showBandedColumns','showFilterButton']) if(props[k]!==undefined) expanded[k]=props[k];
 if(JSON.stringify(s.getRange(`A1:W${n}`).values)!==before) throw Error('Existing values changed');
 console.log((await wb.inspect({kind:'table',range:`${name}!W5:X7`,tableMaxRows:3,tableMaxCols:2,maxChars:700})).ndjson);
 const preview=await wb.render({sheetName:name,range:'V5:X7',scale:1,format:'png'});
 await fs.writeFile(`${dir}/${name}_type_preview.png`,new Uint8Array(await preview.arrayBuffer()));
}
await (await SpreadsheetFile.exportXlsx(wb)).save(path);
console.log('Added types to all 50 cases; original cell values preserved.');
