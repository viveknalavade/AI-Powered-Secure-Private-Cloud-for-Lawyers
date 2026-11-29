'use strict';

function createCaseWorkspace({root,api,nav,isCurrent,escape,notice,directory}) {
  const drafts = new Map();
  const categories = ['Criminal Law','Family Law','Corporate Law','Property Law','Cyber Law','Civil Law','Constitutional Law','Tax Law','Intellectual Property','Employment Law','Other'];
  const date = value => value ? escape(new Date(value).toLocaleString()) : 'Not provided';
  const multiline = value => `<p class="case-prose">${escape(value || 'Not provided')}</p>`;
  let page=0;
  async function list() {
    const sequence=nav('cases');
    root.innerHTML='<p role="status">Loading your cases…</p>';
    const result=await api(`/api/client/cases?page=${page}&size=10`,undefined,true);
    if(!isCurrent(sequence))return;
    root.innerHTML=`<div class="case-heading"><div><p class="eyebrow">YOUR PRIVATE CASE RECORDS</p><h2>My cases</h2><p>${result.total} submitted case${result.total===1?'':'s'}</p></div><button class="btn btn-primary" data-new-case>Find a lawyer</button></div>
      ${result.items.length?`<div class="case-list">${result.items.map(c=>`<article class="detail-panel"><div class="case-heading"><span class="case-status">${escape(c.status.replaceAll('_',' '))}</span><span>${escape(c.id)}</span></div><h3>${escape(c.title)}</h3><p>${escape(c.lawyerName)} · ${escape(c.specialization)}</p><p class="phase-hint">Submitted ${date(c.createdAt)}<br>Updated ${date(c.updatedAt)}</p><p class="phase-hint" data-meeting-summary="${escape(c.id)}">Checking meetings…</p><button class="btn-outline" data-case="${escape(c.id)}">Open case →</button></article>`).join('')}</div>`:'<div class="empty-state"><h3>Your first case starts with the right lawyer.</h3><p>Choose an registered lawyer, describe your matter, and track the submitted case here.</p></div>'}
      <div class="pagination-bar"><button class="btn-outline" data-prev ${page===0?'disabled':''}>Previous</button><span>Page ${result.totalPages?page+1:0} of ${result.totalPages}</span><button class="btn-outline" data-next ${page+1>=result.totalPages?'disabled':''}>Next</button></div>`;
    root.querySelectorAll('[data-meeting-summary]').forEach(async target=>{try{const m=await api(`/api/meetings?upcoming=true&caseId=${encodeURIComponent(target.dataset.meetingSummary)}`,undefined,true);if(target.isConnected)target.textContent=m.total?`Next meeting: ${new Date(m.items[0].startsAt).toLocaleString()} · ${m.items[0].status.replaceAll('_',' ')}`:'No upcoming meetings';}catch(e){if(target.isConnected)target.textContent=e.message;}});
    root.querySelector('[data-new-case]').onclick=()=>run(directory);
    root.querySelectorAll('[data-case]').forEach(b=>b.onclick=()=>run(()=>detail(b.dataset.case)));
    root.querySelector('[data-prev]').onclick=()=>{page--;run(list);};
    root.querySelector('[data-next]').onclick=()=>{page++;run(list);};
  }
  async function run(action) {try{await action();}catch(error){if(root.isConnected)notice(error.message,true);}}
  function renderDetail(c,created=false) {
    root.innerHTML=`${created?'<div class="inline-notice" role="status">Your case has been submitted to the selected lawyer. Submission does not mean the lawyer has accepted the case.</div>':''}<button class="btn-outline" data-back-cases>← My cases</button>
      <div class="case-heading mt-4"><div><p class="eyebrow">${escape(c.id)}</p><h2>${escape(c.title)}</h2></div><span class="case-status">${escape(c.status.replaceAll('_',' '))}</span></div>
      <div class="detail-grid"><article class="detail-panel"><h3>Case description</h3>${multiline(c.description)}<h3>Additional information</h3>${multiline(c.additionalInformation)}</article>
      <article class="detail-panel"><h3>Case details</h3><dl><dt>Selected lawyer</dt><dd>${escape(c.lawyerName)} · ${escape(c.lawyerId)}</dd><dt>Specialization</dt><dd>${escape(c.specialization)}</dd><dt>Category</dt><dd>${escape(c.category)}</dd><dt>Incident date</dt><dd>${escape(c.incidentDate||'Not provided')}</dd><dt>Location</dt><dd>${escape(c.location)}</dd><dt>Submitted</dt><dd>${date(c.createdAt)}</dd><dt>Last updated</dt><dd>${date(c.updatedAt)}</dd></dl></article></div>
      <article class="detail-panel" data-ai-analysis></article><article class="detail-panel" data-case-meetings></article><article class="detail-panel" data-case-documents></article><article class="detail-panel" data-case-history></article>`;
    mountCaseShortcuts(root);
    root.querySelector('[data-back-cases]').onclick=()=>run(list);
    mountMeetings(root.querySelector("[data-case-meetings]"),{api,escape,lawyer:false,caseId:c.id,caseStatus:c.status,onChange:()=>detail(c.id)});
    mountCaseAnalysis(root.querySelector("[data-ai-analysis]"),c.id,api,escape);
    mountDocuments(root.querySelector('[data-case-documents]'),c.id,api,escape);
    mountCaseHistory(root.querySelector('[data-case-history]'),c.id,api,escape);
  }
  async function detail(id) {
    const sequence=nav('cases');root.innerHTML='<p role="status">Loading case…</p>';
    const c=await api(`/api/client/cases/${encodeURIComponent(id)}`,undefined,true);
    if(isCurrent(sequence))renderDetail(c);
  }
  async function submit(lawyerId) {
    const sequence=nav('submit');root.innerHTML='<p role="status">Checking selected lawyer…</p>';
    const p=await api(`/api/lawyers/${encodeURIComponent(lawyerId)}`,undefined,true);
    if(!isCurrent(sequence))return;
    if(!drafts.has(p.id))drafts.set(p.id,{submissionKey:crypto.randomUUID(),title:'',category:categories.includes(p.specialization)?p.specialization:'Other',description:'',incidentDate:'',location:'',additionalInformation:''});
    const draft=drafts.get(p.id);
    const input=(label,name,type,max,required=false)=>`<div><label for="case-${name}">${label}</label><input class="form-control" id="case-${name}" name="${name}" type="${type}" value="${escape(draft[name])}" ${max?`maxlength="${max}"`:''} ${required?'required':''}></div>`;
    const area=(label,name,max,required=false)=>`<div class="wide"><label for="case-${name}">${label}</label><textarea class="form-control" id="case-${name}" name="${name}" rows="${name==='description'?7:4}" maxlength="${max}" ${required?'required minlength="20"':''}>${escape(draft[name])}</textarea></div>`;
    root.innerHTML=`<form class="profile-editor" data-case-form><p class="eyebrow">A CLEAR FIRST STEP</p><h2>Submit your case</h2><div class="selected-lawyer"><span class="verified">✓ SELECTED LAWYER</span><h3>${escape(p.fullName)}</h3><p>${escape(p.specialization)} · ${escape(p.id)}</p><button class="btn-outline" type="button" data-change>Change lawyer</button></div>
      <div class="editor-grid">${input('Case title','title','text',200,true)}<div><label for="case-category">Case category</label><select class="form-select" id="case-category" name="category" required>${categories.map(c=>`<option ${draft.category===c?'selected':''}>${escape(c)}</option>`).join('')}</select></div>
      ${area('Case description','description',15000,true)}${input('Incident date (optional)','incidentDate','date',null)}${input('Location','location','text',300,true)}${area('Additional information (optional)','additionalInformation',5000)}</div>
      <div class="detail-panel mt-4"><h3>Documents / evidence</h3><p>After submitting these details, add multiple evidence files securely from your case page. Files are encrypted before storage.</p></div>
      <p class="phase-hint">Submitting assigns this case to ${escape(p.fullName)} for their later review. Acceptance is a separate step. Unsubmitted details are kept only on this page and are lost when you refresh or sign out.</p>
      <button class="btn btn-primary" type="submit">Submit case to ${escape(p.fullName)}</button><p class="phase-hint">If your connection is interrupted, retry the same submission or check My Cases before starting another.</p></form>`;
    const form=root.querySelector('[data-case-form]');
    const today=new Date();form.elements.incidentDate.max=`${today.getFullYear()}-${String(today.getMonth()+1).padStart(2,'0')}-${String(today.getDate()).padStart(2,'0')}`;
    form.oninput=()=>Object.assign(draft,Object.fromEntries(new FormData(form)));
    root.querySelector('[data-change]').onclick=()=>run(directory);
    form.onsubmit=async event=>{
      event.preventDefault(); const button=form.querySelector('[type="submit"]');if(button.disabled)return;
      Object.assign(draft,Object.fromEntries(new FormData(form)));button.disabled=true;button.textContent='Submitting…';
      try {
        const c=await api('/api/client/cases',{...draft,lawyerId:p.id,incidentDate:draft.incidentDate||null},true);
        drafts.delete(p.id);
        if(isCurrent(sequence)){nav('cases');renderDetail(c,true);}
      } catch(error) {if(isCurrent(sequence))notice(error.message,true);}
      finally {button.disabled=false;button.textContent=`Submit case to ${p.fullName}`;}
    };
  }
  return {list,submit,detail};
}


