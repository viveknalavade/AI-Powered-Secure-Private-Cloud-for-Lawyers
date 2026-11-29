const {chromium}=require('C:/Users/Vivek/.cache/codex-runtimes/codex-primary-runtime/dependencies/node/node_modules/playwright');
const fs=require('fs');const path=require('path');
(async()=>{
const browser=await chromium.launch({executablePath:'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',headless:true});
const page=await browser.newPage({viewport:{width:1920,height:1080},deviceScaleFactor:2});
const manifest=JSON.parse(fs.readFileSync('tmp/table-images/manifest.json','utf8'));
const checks=[];
for(const item of manifest){
 await page.goto('file:///'+path.resolve('tmp/table-images/'+item.name+'.html').replaceAll('\\','/'));
 await page.evaluate(()=>document.fonts.ready);
 const report=await page.evaluate(()=>{
  for(const pre of document.querySelectorAll('pre')){
   let size=parseFloat(getComputedStyle(pre).fontSize);
   while(pre.scrollWidth>pre.clientWidth+1 && size>17){size--;pre.style.fontSize=size+'px'}
  }
  return {overflows:[...document.querySelectorAll('pre,.notes,.code')].filter(e=>{const r=e.getBoundingClientRect();return r.right>1830||r.bottom>1010||e.scrollWidth>e.clientWidth+2}).map(e=>({tag:e.tagName,bounds:e.getBoundingClientRect().toJSON(),scroll:e.scrollWidth,width:e.clientWidth})),fonts:[...document.querySelectorAll('pre')].map(e=>getComputedStyle(e).fontSize)};
 });
 checks.push({name:item.name,...report});
 await page.screenshot({path:'output/database/table-images/'+item.name+'.png'});
}
fs.writeFileSync('tmp/table-images/layout-checks.json',JSON.stringify(checks,null,2));
await browser.close();console.log(JSON.stringify(checks));
})().catch(e=>{console.error(e);process.exit(1)});
