import fs from 'node:fs/promises';
import {createHash} from 'node:crypto';
import {pathToFileURL} from 'node:url';
const root='C:/Users/Vivek/OneDrive/Desktop/lawyer';
const skill='C:/Users/Vivek/.codex/plugins/cache/openai-primary-runtime/presentations/26.904.11930/skills/presentations';
const source='C:/Users/Vivek/Downloads/Kanvas-Project-With-Video (1).pptx';
const {finalizePresentation}=await import(pathToFileURL(skill+'/container_tools/artifact_tool_utils.mjs'));
const result=await finalizePresentation({
 workspaceDir:root,
 candidatePath:root+'/tmp/project-ppt/candidate.pptx',
 finalPath:root+'/output/presentation/Secure-Lawyer-Cloud-Final.pptx',
 pythonExecutable:'C:/Users/Vivek/.cache/codex-runtimes/codex-primary-runtime/dependencies/python/python.exe',
 integrityValidatorPath:skill+'/container_tools/inspect_presentation_package_integrity.py',
 layoutValidatorPath:skill+'/container_tools/inspect_presentation_layout_geometry.py',
 explicitTotalSlideCount:28,
 requiredNativeTableOwnerSlides:[11,12,13,14,15,16,17,19,20,21,22,23],
 requiredNativeChartOwnerSlides:[],
 layoutArgs:['--expected-slide-size-emu','12192000,6858000','--validate-bullet-geometry','--validate-heading-fit',...[11,12,13,14,15,16,17,19,20,21,22,23].flatMap(n=>['--require-native-table-slide',String(n)])],
 fontPolicy:{basis:'reference',families:['Arial'],referencePath:source,referenceSha256:createHash('sha256').update(await fs.readFile(source)).digest('hex')},
 verifyArtifactToolImport:true,
 receiptPath:root+'/tmp/project-ppt/validation-final.json'
});
console.log(JSON.stringify(result,null,2));
