'use strict';
async function mountCaseAnalysis(target,id,api,escape,lawyer=false,onCompleted) {
  if(!target)return;
  target.innerHTML='<p role="status">Loading AI case insights…</p>';
  try{
    const data=await api(`/api/cases/${encodeURIComponent(id)}/ai`,undefined,true);
    if(!target.isConnected)return;
    const result=data.result, insights=result?.insights;
    const list=(title,items)=>`<section class="insight-section"><h4>${title}</h4>${items.length?`<ul>${items.map(v=>`<li>${escape(v)}</li>`).join('')}</ul>`:'<p>No information identified in the supplied material.</p>'}</section>`;
    target.innerHTML=`<div class="panel-title"><div><p class="eyebrow">A CLEARER PICTURE</p><h3>AI case insights</h3></div><span class="ai-label">${result?'AI generated':'AI assistance'}</span></div>
      ${data.provider==='Google Gemini'?'<p class="inline-notice">Gemini free-tier testing: use synthetic cases only. Google may use free-tier content to improve its products. Free access has usage limits.</p>':''}<p class="ai-disclaimer">A starting point for professional review. AI can miss or misinterpret details. It does not predict court outcomes or replace your lawyer’s judgment.</p>
      ${!data.configured?'<p class="inline-notice">AI is not enabled yet. The platform operator needs to configure the provider before a new analysis can run.</p>':''}
      ${data.state==='RUNNING'?'<p class="inline-notice" role="status">An analysis is running. Refresh its status shortly.</p>':''}
      ${['FAILED','INTERRUPTED'].includes(data.state)?`<p class="inline-notice">The latest attempt ${data.state==='FAILED'?'failed':'was interrupted'}. ${result?'The previous successful result is shown below.':'No result was saved.'}</p>`:''}
      ${data.stale?'<p class="inline-notice discovery-error">New evidence has been added since this result. Ask the assigned lawyer to re-run analysis before relying on it.</p>':''}
      ${insights?`<p class="phase-hint">${escape(data.id)} · ${escape(data.model)} · Generated ${escape(new Date(data.completedAt).toLocaleString())}</p><section class="insight-summary"><h4>Case summary</h4><p class="case-prose">${escape(insights.caseSummary)}</p></section>
        <div class="insight-grid">${list('Important dates',insights.importantDates)}${list('People / parties involved',insights.peopleParties)}${list('Key facts',insights.keyFacts)}${list('Legal concerns',insights.legalConcerns)}${list('Key issues',insights.keyIssues)}<section class="insight-section"><h4>Risk / priority assessment</h4><span class="priority-badge" data-priority="${escape(insights.riskPriority.level)}">${escape(insights.riskPriority.level)}</span><p>${escape(insights.riskPriority.rationale)}</p></section>${list('Recommended next steps',insights.recommendedNextSteps)}</div>
        <details class="ai-coverage"><summary>Sources and reading limitations</summary><p>CASE: submitted narrative, category, location and incident date. Document labels refer to the evidence below. AI source references still need manual verification.</p>${result.sources.map(s=>`<p><strong>${escape(s.id)} · ${escape(s.name)}</strong><br>${escape(s.coverage)}</p>`).join('')||'<p>No documents were attached to this analysis.</p>'}</details>`:'<div class="ai-empty"><h4>A useful first read, guided by your lawyer.</h4><p>No analysis has been generated yet. The assigned lawyer can run it using the case description and readable evidence.</p></div>'}
      ${lawyer&&!data.canRun?'<p class="phase-hint">Saved insights remain available. New analysis is disabled for closed or rejected cases.</p>':''}<div class="ai-actions">${lawyer&&data.canRun&&data.configured&&data.state!=='RUNNING'?`<label class="ai-consent"><input type="checkbox" data-ai-consent> I authorize sending this case description and extracted evidence text to ${escape(data.provider)} for AI processing. The result is visible to this client.</label><button class="btn btn-primary" data-ai-run disabled>${result?'Re-run analysis':'Run AI analysis'}</button>`:''}<button class="btn-outline" data-ai-refresh>Refresh analysis status</button></div><p class="phase-hint">PDF and DOCX text are supported. Images, handwriting and scanned pages need manual review. Long documents may be partially read; check source coverage.</p><p data-ai-message role="status"></p>`;
    target.querySelector('[data-ai-refresh]').onclick=()=>mountCaseAnalysis(target,id,api,escape,lawyer,onCompleted);
    const button=target.querySelector('[data-ai-run]');
    if(button){target.querySelector('[data-ai-consent]').onchange=e=>button.disabled=!e.target.checked;
      button.onclick=async()=>{button.disabled=true;target.querySelector('[data-ai-consent]').disabled=true;target.querySelector('[data-ai-refresh]').disabled=true;button.textContent='Analyzing case…';
        try{await api(`/api/cases/${encodeURIComponent(id)}/ai/analyze`,{requestKey:crypto.randomUUID(),consent:true},true);if(target.isConnected){if(onCompleted)await onCompleted();else await mountCaseAnalysis(target,id,api,escape,lawyer);}}
        catch(error){if(target.isConnected){target.querySelector('[data-ai-message]').textContent=error.message+' Refresh analysis status before retrying.';target.querySelector('[data-ai-refresh]').disabled=false;button.textContent='Check status before retrying';}}
      };
    }
  }catch(error){if(target.isConnected){target.replaceChildren();const p=document.createElement('p');p.textContent=error.message;const button=document.createElement('button');button.className='btn-outline';button.textContent='Retry loading AI insights';button.onclick=()=>mountCaseAnalysis(target,id,api,escape,lawyer,onCompleted);target.append(p,button);}}
}
