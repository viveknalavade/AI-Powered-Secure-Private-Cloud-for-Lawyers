'use strict';

async function mountCaseHistory(target,id,api,escape) {
  try {
    const events=await api(`/api/cases/${encodeURIComponent(id)}/history`,undefined,true);
    if(target.isConnected)target.innerHTML=`<h3>Case history</h3>${events.map(e=>`<article class="review-item"><strong>${escape(e.status.replaceAll('_',' '))}</strong><p>${escape(new Date(e.createdAt).toLocaleString())}</p>${e.note?`<p class="case-prose">${escape(e.note)}</p>`:''}</article>`).join('')||'<p>No recorded events.</p>'}`;
  }catch(error){if(target.isConnected)target.textContent=error.message;}
}
function createLawyerCaseWorkspace({root,api,nav,isCurrent,escape,notice,meetings}) {
  let page=0,status='';
  const statuses=['SUBMITTED','UNDER_REVIEW','AI_ANALYZED','ACCEPTED','REJECTED','MEETING_SCHEDULED','IN_PROGRESS','CLOSED'];
  async function run(fn){try{await fn();}catch(error){if(root.isConnected)notice(error.message,true);}}
  async function list(){
    const sequence=nav('lawyer-cases');root.innerHTML='<p role="status">Loading your case workspace…</p>';
    const [stats,result]=await Promise.all([api('/api/lawyer/case-stats',undefined,true),api(`/api/lawyer/cases?page=${page}&size=10${status?`&status=${status}`:''}`,undefined,true)]);
    if(!isCurrent(sequence))return;
    root.innerHTML=`<h2>Your case overview</h2><div class="case-stat-grid">${[['Total cases',stats.total],['Pending review',stats.pending],['Active cases',stats.active],['Completed',stats.completed],['Rejected',stats.rejected],['Clients',stats.clients]].map(([label,n])=>`<article class="case-stat"><span>${label}</span><strong>${n}</strong></article>`).join('')}</div>
      <section class="detail-panel" data-meeting-overview></section><div class="results-line"><h2>My cases</h2><select class="form-select" aria-label="Filter case status"><option value="">All statuses</option>${statuses.map(s=>`<option value="${s}" ${s===status?'selected':''}>${s.replaceAll('_',' ')}</option>`).join('')}</select></div>
      <div class="dashboard-columns"><div><div class="case-list">${result.items.map(c=>`<article class="detail-panel"><span class="case-status" data-status="${escape(c.status)}">${escape(c.status.replaceAll('_',' '))}</span><h3>${escape(c.title)}</h3><p>${escape(c.clientName)} · ${escape(c.category)}</p><p class="phase-hint">${escape(c.id)} · Submitted ${escape(new Date(c.createdAt).toLocaleString())}</p><button class="btn-outline" data-open="${escape(c.id)}">Review case →</button></article>`).join('')||'<div class="empty-state"><h3>No cases in this view</h3><p>Cases appear here when a client chooses you and submits their matter.</p></div>'}</div>
      <div class="pagination-bar"><button class="btn-outline" data-prev ${page===0?'disabled':''}>Previous</button><span>Page ${result.totalPages?page+1:0} of ${result.totalPages}</span><button class="btn-outline" data-next ${page+1>=result.totalPages?'disabled':''}>Next</button></div></div><aside class="dashboard-panel next-steps"><span class="eyebrow">FOCUS FOR TODAY</span><h2>A thoughtful review starts here.</h2><ol><li><strong>Review the full picture</strong><p>Open a case to read the client’s account and supporting evidence.</p></li><li><strong>Make your decision clear</strong><p>Start review, then accept or reject with a helpful note for your client.</p></li><li><strong>Keep a shared record</strong><p>Every decision appears in the case history for you and your client.</p></li></ol></aside></div><div class="dashboard-banner"><div><span class="eyebrow">PURPOSE IN EVERY CASE</span><h2>Good counsel begins<br>with a clear understanding.</h2></div><p>A considered review.<br>A confident next step.</p><span aria-hidden="true">⚖</span></div>`;
    mountMeetingOverview(root.querySelector('[data-meeting-overview]'),api,escape,()=>run(meetings));
    root.querySelector('select').onchange=e=>{status=e.target.value;page=0;run(list);};
    root.querySelector('[data-prev]').onclick=()=>{page--;run(list);};root.querySelector('[data-next]').onclick=()=>{page++;run(list);};
    root.querySelectorAll('[data-open]').forEach(b=>b.onclick=()=>run(()=>detail(b.dataset.open)));
  }
  async function detail(id){
    const sequence=nav('lawyer-cases');root.innerHTML='<p role="status">Loading case…</p>';
    const data=await api(`/api/lawyer/cases/${encodeURIComponent(id)}`,undefined,true);if(!isCurrent(sequence))return;
    const c=data.caseDetails,canDecide=['SUBMITTED','UNDER_REVIEW','AI_ANALYZED'].includes(c.status);
    root.innerHTML=`<button class="btn-outline" data-back>← My cases</button><div class="case-heading mt-4"><div><p class="eyebrow">${escape(c.id)}</p><h2>${escape(c.title)}</h2></div><span class="case-status" data-status="${escape(c.status)}">${escape(c.status.replaceAll('_',' '))}</span></div>
      <div class="detail-grid"><article class="detail-panel"><h3>Case description</h3><p class="case-prose">${escape(c.description)}</p><h3>Additional information</h3><p class="case-prose">${escape(c.additionalInformation||'Not provided')}</p></article><article class="detail-panel"><h3>Client and case details</h3><dl>${[['Client',data.clientName],['Email',data.clientEmail],['Phone',data.clientPhone],['Category',c.category],['Incident date',c.incidentDate||'Not provided'],['Location',c.location],['Submitted',new Date(c.createdAt).toLocaleString()],['Updated',new Date(c.updatedAt).toLocaleString()]].map(([label,value])=>`<dt>${label}</dt><dd>${escape(value)}</dd>`).join('')}</dl></article></div>
      <article class="detail-panel" data-ai-analysis></article><article class="detail-panel" data-case-rag></article><article class="detail-panel"><h3>Review decision</h3>${canDecide?`<form data-decision><label for="decision-note">Decision note (optional, visible to the client)</label><textarea class="form-control" id="decision-note" maxlength="2000" rows="3"></textarea><div class="detail-actions mt-3">${c.status==='SUBMITTED'?'<button class="btn-outline" type="button" data-action="START_REVIEW">Start review</button>':''}<button class="btn btn-primary" type="button" data-action="ACCEPT">Accept case</button><button class="btn-outline" type="button" data-action="REJECT">Reject case</button></div></form>`:`<p>This case has already been ${c.status==='REJECTED'?'rejected':'decided'}. Review decisions cannot be reversed here.</p>`}${c.status==='ACCEPTED'?'<p class="phase-hint mt-3">Case accepted. Use the Meetings section below to arrange your consultation.</p>':''}</article>
      <article class="detail-panel" data-case-meetings></article><article class="detail-panel" data-lawyer-documents></article><article class="detail-panel" data-case-history></article>`;
    mountCaseShortcuts(root);
    root.querySelector('[data-back]').onclick=()=>run(list);
    root.querySelectorAll('[data-action]').forEach(button=>button.onclick=async()=>{
      const buttons=[...root.querySelectorAll('[data-action]')];buttons.forEach(b=>b.disabled=true);
      try{await api(`/api/lawyer/cases/${encodeURIComponent(id)}/actions`,{action:button.dataset.action,version:data.version,note:root.querySelector('#decision-note').value},true);
        if(isCurrent(sequence)){await detail(id);notice('Case status updated. The client can see the new status.');}
      }catch(error){if(isCurrent(sequence))notice(`${error.message} Reopen the case to load its current state.`,true);}
      finally{buttons.forEach(b=>b.disabled=false);}
    });
    await Promise.all([mountMeetings(root.querySelector("[data-case-meetings]"),{api,escape,lawyer:true,caseId:id,caseStatus:c.status,onChange:()=>detail(id)}),mountCaseRag(root.querySelector("[data-case-rag]"),id,api,escape),mountCaseAnalysis(root.querySelector("[data-ai-analysis]"),id,api,escape,true,()=>detail(id)),mountDocuments(root.querySelector('[data-lawyer-documents]'),id,api,escape,false),mountCaseHistory(root.querySelector('[data-case-history]'),id,api,escape)]);
  }
  return {list,detail};
}
