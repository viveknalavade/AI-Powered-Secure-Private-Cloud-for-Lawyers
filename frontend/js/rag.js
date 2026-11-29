'use strict';

async function mountCaseRag(target,id,api,escape) {
  const path=`/api/cases/${encodeURIComponent(id)}/rag`;
  let view,busy=false;
  target.innerHTML=`<div class="rag-heading"><div><span class="eyebrow">YOUR EVIDENCE, WITH CONTEXT</span><h3>Ask your documents</h3><p>Find a detail, trace a date, or understand an agreement — with excerpts you can check.</p></div><span class="case-status" data-rag-state>Loading</span></div>
    <p class="phase-hint">Answers use up to five matching excerpts from this case. They may miss relevant details; verify them against the original documents. Scanned pages and images need OCR, which is not available yet.</p>
    <div class="rag-controls"><label><input type="checkbox" data-rag-consent> I agree to send extracted document text and my questions to Google Gemini. Free-tier content may be used to improve Google products; use synthetic documents for this project.</label>
    <div class="detail-actions"><button type="button" class="btn-outline" data-rag-index disabled>Prepare documents</button><button type="button" class="btn-outline" data-rag-refresh>Refresh status</button></div></div>
    <p role="status" aria-live="polite" data-rag-message>Checking document readiness…</p><details data-rag-coverage hidden><summary>Document coverage</summary><div></div></details>
    <form data-rag-form><label for="rag-question-${escape(id)}">What would you like to find?</label><textarea id="rag-question-${escape(id)}" class="form-control" rows="3" maxlength="1000" required placeholder="For example: When must the deposit be returned?" data-rag-question></textarea><div class="detail-actions mt-3"><button class="btn btn-primary" data-rag-ask disabled>Ask a question →</button><button type="button" class="btn-outline" data-rag-clear>Clear answer</button></div></form><div data-rag-answer aria-live="polite"></div>`;
  const q=s=>target.querySelector(s),message=q('[data-rag-message]'),consent=q('[data-rag-consent]');
  function controls(){
    q('[data-rag-index]').disabled=busy||!consent.checked||!view?.configured||view?.state==='RUNNING';
    q('[data-rag-ask]').disabled=busy||!consent.checked||!view?.configured||view?.state!=='READY'||view.stale;
    q('[data-rag-refresh]').disabled=busy;consent.disabled=busy;q('[data-rag-question]').disabled=busy;
  }
  function render(){
    q('[data-rag-state]').textContent=view.stale?'Needs update':({NOT_READY:'Not prepared',READY:'Ready to ask',EMPTY:'No readable text',RUNNING:'Preparing…',FAILED:'Preparation failed',INTERRUPTED:'Interrupted'})[view.state]||view.state;
    q('[data-rag-index]').textContent=view.state==='NOT_READY'?'Prepare documents':'Rebuild document index';
    message.textContent=!view.configured?'The operator needs to enable Gemini document Q&A.':view.stale?'New evidence is available. Rebuild the index before asking another question.':view.state==='READY'?`${view.segments} searchable segments. Ask one question at a time.`:view.state==='EMPTY'?'No readable text was found. Upload a text-based PDF or DOCX, then rebuild.':view.state==='RUNNING'?'Documents are being prepared. Refresh status shortly.':'Prepare documents once, then ask questions about the indexed text.';
    const coverage=q('[data-rag-coverage]');coverage.hidden=!view.sources.length;coverage.querySelector('div').innerHTML=view.sources.map(s=>`<p><strong>${escape(s.name)}</strong> · ${escape(s.documentId)}<br>${escape(s.coverage)}</p>`).join('');controls();
  }
  async function refresh(){view=await api(path,undefined,true);if(target.isConnected)render();}
  consent.onchange=controls;
  q('[data-rag-refresh]').onclick=async()=>{busy=true;controls();try{q('[data-rag-answer]').replaceChildren();await refresh();}catch(e){message.textContent=e.message;}finally{busy=false;controls();}};
  q('[data-rag-index]').onclick=async()=>{busy=true;controls();q('[data-rag-answer]').replaceChildren();message.textContent='Preparing and encrypting document segments. This can take up to two minutes…';try{view=await api(path+'/index',{requestKey:crypto.randomUUID(),consent:consent.checked},true);if(target.isConnected)render();}catch(e){const error=e.message;try{await refresh();}catch{}message.textContent=error;}finally{busy=false;controls();}};
  q('[data-rag-clear]').onclick=()=>{q('[data-rag-answer]').replaceChildren();q('[data-rag-question]').value='';};
  q('[data-rag-form]').onsubmit=async e=>{
    e.preventDefault();if(busy||q('[data-rag-ask]').disabled)return;
    busy=true;controls();q('[data-rag-answer]').replaceChildren();message.textContent='Finding relevant excerpts and checking the answer…';
    try{
      const result=await api(path+'/ask',{question:q('[data-rag-question]').value.trim(),requestKey:crypto.randomUUID(),consent:consent.checked},true);
      if(!target.isConnected)return;
      q('[data-rag-answer]').innerHTML=`<article class="rag-answer"><span class="eyebrow">${result.insufficientEvidence?'MORE EVIDENCE NEEDED':'ANSWER WITH SOURCES'}</span><p class="case-prose">${escape(result.answer)}</p>${result.sources.length?'<h4>Check the evidence</h4>':''}${result.sources.map(s=>`<details class="rag-source" open><summary>${escape(s.name)} · Segment ${s.segment} · ${escape(s.id)}</summary><blockquote class="case-prose">${escape(s.quote)}</blockquote><p class="phase-hint">Find ${escape(s.documentId)} in the Documents section below to download the original. Segment numbers identify extracted text, not page numbers.</p></details>`).join('')}<p class="phase-hint">AI-assisted · ${escape(result.model)} · Professional review required. This answer is not saved and clears when you leave the case.</p></article>`;
      message.textContent='Answer ready. Review the quoted evidence below.';
    }catch(e){const error=e.message;try{await refresh();}catch{}message.textContent=error;}finally{busy=false;controls();}
  };
  try{await refresh();}catch(e){message.textContent=e.message;controls();}
}
