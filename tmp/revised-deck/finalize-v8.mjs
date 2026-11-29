import fs from 'node:fs/promises';
import {createHash} from 'node:crypto';
import {pathToFileURL} from 'node:url';
const root='C:/Users/Vivek/OneDrive/Desktop/lawyer';
const skill='C:/Users/Vivek/.codex/plugins/cache/openai-primary-runtime/presentations/26.904.11930/skills/presentations';
const source='C:/Users/Vivek/Downloads/Kanvas-Project-With-Video (1).pptx';
const {finalizePresentation}=await import(pathToFileURL(skill+'/container_tools/artifact_tool_utils.mjs'));
const result=await finalizePresentation({
 workspaceDir:root,
 candidatePath:root+'/tmp/revised-deck/candidate-v8.pptx',
 finalPath:root+'/output/presentation/revised/Lex-Core-QA-Updated.pptx',
 pythonExecutable:'C:/Users/Vivek/.cache/codex-runtimes/codex-primary-runtime/dependencies/python/python.exe',
 integrityValidatorPath:skill+'/container_tools/inspect_presentation_package_integrity.py',
 layoutValidatorPath:skill+'/container_tools/inspect_presentation_layout_geometry.py',
 explicitTotalSlideCount:33,
 requiredNativeTableOwnerSlides:[],
 requiredNativeChartOwnerSlides:[],
 layoutArgs:['--expected-slide-size-emu','13716000,7715250','--validate-bullet-geometry','--validate-heading-fit'],
 fontPolicy:{basis:'design',families:['Impact','Georgia','Arial','Consolas']},
 verifyArtifactToolImport:true,
 receiptPath:root+'/tmp/revised-deck/validation-qa-updated.json'
});
console.log(JSON.stringify(result,null,2));


