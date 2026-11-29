import fs from 'node:fs/promises';
import {PresentationFile,FileBlob} from '@oai/artifact-tool';
const p=await PresentationFile.importPptx(await FileBlob.load('tmp/revised-deck/candidate-v6.pptx'));
const b=await p.export({slide:p.slides.items[2],format:'png',scale:1});await fs.writeFile('tmp/revised-deck/problem-final.png',new Uint8Array(await b.arrayBuffer()));
