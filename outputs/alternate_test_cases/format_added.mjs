import fs from 'node:fs/promises';
import {FileBlob,SpreadsheetFile} from '@oai/artifact-tool';
const dir='C:/Users/Vivek/OneDrive/Desktop/lawyer/outputs/alternate_test_cases';
const path=`${dir}/ERPNext_Alternative_Test_Cases.xlsx`;
const w=await SpreadsheetFile.importXlsx(await FileBlob.load(path));
for(const [name,start,end] of [['Functional',26,29],['Integration',26,29],['System',16,17]]) {
 const s=w.worksheets.getItem(name);
 const r=s.getRange(`A${start}:X${end}`);
 r.format.font={name:'Arial',size:11,color:'#202B38'};
 r.format.wrapText=true;
 r.format.verticalAlignment='top';
 r.format.rowHeight=170;
 for(let row=start;row<=end;row++) s.getRange(`A${row}:X${row}`).format.fill=row%2===0?'#F0F4F8':'#FFFFFF';
 s.getRange(`O${start}:W${end}`).format.fill='#FFF8E7';
 const preview=await w.render({sheetName:name,range:`J${start}:N${start+1}`,scale:1,format:'png'});
 await fs.writeFile(`${dir}/${name}_added_preview.png`,new Uint8Array(await preview.arrayBuffer()));
}
await (await SpreadsheetFile.exportXlsx(w)).save(path);
