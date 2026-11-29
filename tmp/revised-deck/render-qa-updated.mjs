import fs from 'node:fs/promises';
import {PresentationFile,FileBlob} from '@oai/artifact-tool';
const p=await PresentationFile.importPptx(await FileBlob.load('tmp/revised-deck/candidate-v8.pptx'));
for(const n of [31]){const b=await p.export({slide:p.slides.items[n],format:'png',scale:1});await fs.writeFile('tmp/revised-deck/qa-updated-'+n+'.png',new Uint8Array(await b.arrayBuffer()));}

