'use strict';

async function mountPhase4(account, container, api) {
  const root = container.querySelector('[data-phase4]');
  const home = container.querySelector('[data-account-home]');
  const selected = new Map();
  let chosen = null;
  let filters = {}, page = 0, queuePage = 0, queueStatus = 'PENDING_VERIFICATION';
  let requestSequence = 0,notificationWorkspace;
  const escape = value => String(value ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  const text = value => escape(value || 'Not provided');
  const money = value => value == null ? 'Fee on consultation' : new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR',maximumFractionDigits:2}).format(value);
  const rating = p => p.averageRating == null ? 'No reviews yet' : `★ ${Number(p.averageRating).toFixed(1)} · ${p.reviewCount} review${p.reviewCount === 1 ? '' : 's'}`;
  const photo = p => `<div class="avatar">${p.hasPhoto ? `<img alt="${escape(p.fullName)}" src="/api/lawyers/${encodeURIComponent(p.id)}/photo">` : escape(p.fullName.split(/\s+/).slice(0,2).map(n=>n[0]).join(''))}</div>`;
  const specializations = ['Criminal Law','Family Law','Corporate Law','Property Law','Cyber Law','Civil Law','Constitutional Law','Tax Law','Intellectual Property','Employment Law'];
  const notice = (message, error = false) => {
    let element = root.querySelector('[data-notice]');
    if (!element) { element = document.createElement('div'); element.dataset.notice = ''; element.setAttribute('role','status'); root.prepend(element); }
    element.className = `inline-notice${error ? ' discovery-error' : ''}`; element.textContent = message;
  };
  async function guarded(action) { try { await action(); } catch(error) { notice(error.message, true); } }
  function nav(view) {
    requestSequence++;
    notificationWorkspace?.refresh();
    const breadcrumb=container.querySelector('.workspace-topbar b');
    if(breadcrumb)breadcrumb.textContent='/ '+({'admin-overview':'Platform overview','admin-users':'User management','admin-activity':'Administrative activity',verify:'Lawyer verification',dashboard:'Overview',meetings:'Meetings',notifications:'Notifications','lawyer-cases':'Case overview',directory:'Find lawyers',cases:'My cases',submit:'New case',compare:'Compare lawyers',edit:'Professional profile',account:'My account'}[view]||'Workspace');
    home.hidden = view !== 'account'; root.hidden = view === 'account';
    if(account.role==='ADMIN'){const titles={'admin-overview':['Platform overview.','Monitor registrations, professional verification and case activity.'],'admin-users':['Manage accounts.','Find users and control account access.'],'admin-activity':['Administrative activity.','A record of account and verification changes.'],verify:['Review lawyer profiles.','Review professional credentials and update verification badges.'],account:['Administrator account.','Your account details.']};const [title,intro]=titles[view]||titles['admin-overview'];container.querySelector('h1').textContent=title;container.querySelector('.intro-text').textContent=intro;}
    if(account.role==='CLIENT') {
      const headings={notifications:['Your updates.','Case decisions and meeting responses, at a glance.'],meetings:['Your meetings.','Confirm a time, view the details, or request a change.'],dashboard:[`Welcome, ${account.fullName}.`,'A little clarity for your next legal step.'],cases:['Your case workspace.','View the details and current status of your submitted cases.'],submit:['Tell us about your case.','Describe your matter for your selected lawyer.'],account:['Your account.','Your registered account details.'],compare:['Compare your options.','Review professional profiles side by side.']};
      const [heading,intro]=headings[view]||['Find your legal partner.','Browse registered lawyers and choose the expertise that fits your needs.'];
      container.querySelector('h1').textContent=heading;
      container.querySelector('.intro-text').textContent=intro;
      container.querySelector('h1').focus();
    }
    for (const button of container.querySelectorAll('[data-view]')) {const current=button.dataset.view===view;button.classList.toggle('active',current);if(current)button.setAttribute('aria-current','page');else button.removeAttribute('aria-current');}
    container.querySelector('h1').focus({preventScroll:true});
    return requestSequence;
  }
  const dashboard = () => mountClientDashboard({root,api,nav,isCurrent:s=>s===requestSequence && root.isConnected,escape,account,directory,cases,notice,meetings,dashboardLawyers});
  const cases = account.role==='CLIENT' ? createCaseWorkspace({root,api,nav,isCurrent:sequence=>sequence===requestSequence && root.isConnected,escape,notice,directory}) : null;
  const lawyerCases=account.role==='LAWYER'?createLawyerCaseWorkspace({root,api,nav,isCurrent:s=>s===requestSequence && root.isConnected,escape,notice,meetings}):null;
  const adminWorkspace=account.role==='ADMIN'?createAdminWorkspace({root,api,escape,nav,isCurrent:s=>s===requestSequence&&root.isConnected,verify}):null;
  async function meetings(){nav('meetings');root.innerHTML='<section class="detail-panel" data-meeting-workspace></section>';await mountMeetings(root.querySelector('[data-meeting-workspace]'),{api,escape,lawyer:account.role==='LAWYER'});}
  if(account.role!=='ADMIN'){window.stopNotificationUpdates?.();notificationWorkspace=createNotificationWorkspace({container,root,api,escape,nav,openCase:id=>account.role==='CLIENT'?cases.detail(id):lawyerCases.detail(id),openMeetings:async id=>{nav('meetings');root.innerHTML='<section class="detail-panel" data-meeting-workspace></section>';await mountMeetings(root.querySelector('[data-meeting-workspace]'),{api,escape,lawyer:account.role==='LAWYER',caseId:id,initialUpcoming:false});}});window.stopNotificationUpdates=notificationWorkspace.stop;}
  function toggleComparison(p,checked) {
    if(checked && selected.size >= 3) { notice('Compare up to three lawyers at a time.',true); return false; }
    if(checked) selected.set(p.id,p); else selected.delete(p.id);
    const button=container.querySelector('[data-view="compare"]');
    if(button) button.textContent=`Compare lawyers${selected.size ? ` (${selected.size})` : ''}`;
    return true;
  }
  function options(values, current, first) {
    return (first ? `<option value="">${escape(first)}</option>` : '') + values.map(v => `<option value="${escape(v)}" ${current===v?'selected':''}>${escape(v.replaceAll('_',' '))}</option>`).join('');
  }
  function field(label,name,value,type='text',extra='') {
    return `<div><label for="profile-${name}">${escape(label)}</label><input class="form-control" id="profile-${name}" name="${name}" type="${type}" value="${escape(value)}" ${extra}></div>`;
  }
  function area(label,name,value,max) { return `<div class="wide"><label for="profile-${name}">${label}</label><textarea class="form-control" id="profile-${name}" name="${name}" rows="3" maxlength="${max}">${escape(value)}</textarea></div>`; }
  const verificationLabel=p=>p.verificationStatus==='VERIFIED'?'✓ VERIFIED PROFILE':p.verificationStatus==='REJECTED'?'VERIFICATION NOT APPROVED':'VERIFICATION PENDING';
  function lawyerCard(p) { return `<article class="lawyer-card" data-card="${escape(p.id)}"><div class="lawyer-card-top">${photo(p)}<div><h2>${escape(p.fullName)}</h2><span class="verified">${verificationLabel(p)}</span></div></div><div class="specialization">${escape(p.specialization)}</div><div class="lawyer-meta"><span>${p.yearsOfExperience} years of experience</span><span>${text([p.city,p.state].filter(Boolean).join(', '))}</span></div><p class="lawyer-bio">${text(p.biography)}</p><div class="lawyer-meta"><span>${text(p.languages)}</span><span>${escape(p.consultationType.replaceAll('_',' '))}</span></div><div class="card-rating">${rating(p)}</div><div class="lawyer-meta"><span class="availability ${p.available?'open':''}">${p.available?'Available now':'Availability not confirmed'}</span><span>${money(p.consultationFee)}</span></div><div class="card-bottom"><button class="btn-outline" data-profile="${escape(p.id)}">View profile ↗</button><button class="btn btn-primary" data-submit-case="${escape(p.id)}" >Select lawyer</button><label class="compare-toggle"><input type="checkbox" data-compare="${escape(p.id)}" ${selected.has(p.id)?'checked':''}> Compare</label></div></article>`; }
  function bindLawyerCards(target,items) {
    for(const button of target.querySelectorAll('[data-profile]'))button.onclick=()=>guarded(()=>detail(button.dataset.profile));
    for(const button of target.querySelectorAll('[data-submit-case]'))button.onclick=()=>guarded(()=>cases.submit(button.dataset.submitCase));
    for(const input of target.querySelectorAll('[data-compare]'))input.onchange=()=>{if(!toggleComparison(items.find(p=>p.id===input.dataset.compare),input.checked))input.checked=false;};
  }
  async function dashboardLawyers(target,sequence) {
    const current=()=>sequence===requestSequence && target.isConnected;
    target.innerHTML='<p role="status">Loading lawyers…</p>';
    try {
      const result=await api('/api/lawyers?page=0&size=4&sort=MOST_RELEVANT',undefined,true);
      if(!current())return;
      target.innerHTML=`<div class="panel-title"><h2>Find your lawyer</h2><button class="text-action" data-browse>View all lawyers →</button></div><p>Browse profiles below. Select a lawyer to describe your case.</p><form class="directory-toolbar" data-home-search><div class="search-line"><input class="form-control" name="q" aria-label="Search lawyers by name or specialization" placeholder="Search by name, specialization, or biography…" maxlength="100"><button class="btn btn-primary" type="submit">Find lawyers</button></div><div class="filter-grid"><div><label for="home-specialization">Specialization</label><select class="form-select" id="home-specialization" name="specialization">${options(specializations,'','All specializations')}</select></div><div><label for="home-experience">Minimum experience</label><select class="form-select" id="home-experience" name="minExperience"><option value="">Any experience</option><option value="5">5+ years</option><option value="10">10+ years</option><option value="15">15+ years</option></select></div></div></form><p class="phase-hint">Showing ${result.items.length} of ${result.total} registered profiles. View all for more filters and comparisons.</p><div class="lawyer-grid">${result.items.length?result.items.map(lawyerCard).join(''):'<div class="empty-state"><h3>No lawyers registered yet</h3><p>Registered lawyers appear here automatically. Refresh to check for new profiles.</p></div>'}</div><button class="btn-outline mt-3" data-refresh>Refresh lawyer list</button>`;
      target.querySelector('[data-home-search]').onsubmit=event=>{event.preventDefault();filters=Object.fromEntries([...new FormData(event.target)].filter(([,value])=>value!==''));page=0;guarded(directory);};
      target.querySelector('[data-browse]').onclick=()=>{filters={};page=0;guarded(directory);};
      target.querySelector('[data-refresh]').onclick=()=>dashboardLawyers(target,sequence);
      bindLawyerCards(target,result.items);
    } catch(error) {
      if(!current())return;
      target.innerHTML=`<div class="inline-notice discovery-error" role="status">${escape(error.message)}</div><button class="btn-outline" data-retry>Retry lawyer list</button>`;
      target.querySelector('[data-retry]').onclick=()=>dashboardLawyers(target,sequence);
    }
  }
  async function directory() {
    nav('directory'); const sequence=++requestSequence;
    root.innerHTML='<p class="phase-hint" role="status">Finding registered lawyers…</p>';
    const params=new URLSearchParams({...filters,page,size:8});
    const result=await api(`/api/lawyers?${params}`,undefined,true);
    if(sequence!==requestSequence) return;
    root.innerHTML=`<form class="directory-toolbar" data-filters><div class="search-line"><input class="form-control" name="q" aria-label="Search lawyers" placeholder="Search name, expertise, or biography…" maxlength="100" value="${escape(filters.q)}"><button class="btn btn-primary">Search</button><button class="btn-outline" type="button" data-reset>Reset</button></div><div class="filter-grid">
      <div><label for="filter-specialization">Specialization</label><select id="filter-specialization" class="form-select" name="specialization">${options(specializations,filters.specialization,'All specializations')}</select></div>
      <div><label for="filter-location">Location</label><input id="filter-location" class="form-control" name="location" placeholder="City or state" maxlength="100" value="${escape(filters.location)}"></div>
      <div><label for="filter-experience">Minimum experience</label><select id="filter-experience" class="form-select" name="minExperience"><option value="">Any experience</option>${[5,10,15,20].map(n=>`<option value="${n}" ${filters.minExperience===String(n)?'selected':''}>${n}+ years</option>`).join('')}</select></div>
      <div><label for="filter-rating">Minimum rating</label><select id="filter-rating" class="form-select" name="minRating"><option value="">Any rating</option>${[3,4,4.5].map(n=>`<option value="${n}" ${filters.minRating===String(n)?'selected':''}>${n}+ stars</option>`).join('')}</select></div>
      <div><label for="filter-available">Availability</label><select id="filter-available" class="form-select" name="available"><option value="">Any availability</option><option value="true" ${filters.available==='true'?'selected':''}>Available now</option><option value="false" ${filters.available==='false'?'selected':''}>Availability not confirmed</option></select></div>
      <div><label for="filter-mode">Consultation</label><select id="filter-mode" class="form-select" name="consultationType">${options(['ONLINE','OFFLINE','BOTH'],filters.consultationType,'Any consultation')}</select></div>
      </div></form><div class="results-line"><span>${result.total} registered lawyer${result.total===1?'':'s'} · ${selected.size} selected for comparison</span><select class="form-select" aria-label="Sort lawyers" data-sort>${options(['MOST_RELEVANT','HIGHEST_RATED','MOST_EXPERIENCED'],filters.sort||'MOST_RELEVANT')}<option disabled>Most cases · available after case management</option></select></div>
      <div class="lawyer-grid">${result.items.length ? result.items.map(lawyerCard).join('') : '<div class="empty-state"><h2>No lawyers to display</h2><p>Clear your filters to see all registered profiles. If the list is still empty, no active lawyer accounts match your search.</p></div>'}</div>
      <div class="pagination-bar"><button class="btn-outline" data-prev ${page===0?'disabled':''}>← Previous</button><span>Page ${result.totalPages ? page+1:0} of ${result.totalPages}</span><button class="btn-outline" data-next ${page+1>=result.totalPages?'disabled':''}>Next →</button></div>`;
    root.querySelector('[data-filters]').addEventListener('submit',event=>{event.preventDefault(); const sort=filters.sort; filters=Object.fromEntries([...new FormData(event.target)].filter(([,v])=>v!==''));if(sort)filters.sort=sort;page=0;guarded(directory);});
    if(chosen) notice(`Selected lawyer: ${chosen.fullName}. Choose their profile to submit a case.`);
    root.querySelector('[data-reset]').onclick=()=>{filters={};page=0;guarded(directory);};
    root.querySelector('[data-sort]').onchange=event=>{filters.sort=event.target.value;page=0;guarded(directory);};
    root.querySelector('[data-prev]').onclick=()=>{page--;guarded(directory);};root.querySelector('[data-next]').onclick=()=>{page++;guarded(directory);};
    for(const button of root.querySelectorAll('[data-profile]')) button.onclick=()=>guarded(()=>detail(button.dataset.profile));
    for(const button of root.querySelectorAll('[data-submit-case]')) button.onclick=()=>guarded(()=>cases.submit(button.dataset.submitCase));
    for(const input of root.querySelectorAll('[data-compare]')) input.onchange=()=>{if(!toggleComparison(result.items.find(p=>p.id===input.dataset.compare),input.checked))input.checked=false;};
  }
  async function detail(id) {
    nav('directory');const sequence=++requestSequence;
    root.innerHTML='<p role="status" class="phase-hint">Loading profile…</p>';
    const p=await api(`/api/lawyers/${encodeURIComponent(id)}`,undefined,true);
    if(sequence!==requestSequence)return;
    root.innerHTML=`<button class="btn-outline mt-4" data-back>← Back to lawyers</button><div class="detail-hero">${photo(p)}<div><span class="verified">${verificationLabel(p)}</span><h2>${escape(p.fullName)}</h2><div class="specialization">${escape(p.specialization)}</div><div class="lawyer-meta mt-2"><span>${p.yearsOfExperience} years of experience</span><span>${text(p.city)}</span><span>${rating(p)}</span></div></div></div><div class="detail-grid"><div><article class="detail-panel"><h3>About this lawyer</h3><p>${text(p.biography)}</p><h3>Education</h3><p>${text(p.education)}</p><h3>Professional experience</h3><p>${text(p.professionalExperience)}</p></article><article class="detail-panel"><h3>Client reviews</h3><p>Reviews are limited to clients with a completed case. Case completion and review submission will become available in later phases.</p><div data-reviews></div></article></div><div><article class="detail-panel"><h3>Consultation details</h3><dl><dt>Availability</dt><dd>${p.available?'Available for consultation':'Availability not confirmed'}</dd><dt>Consultation mode</dt><dd>${escape(p.consultationType)}</dd><dt>Consultation fee</dt><dd>${money(p.consultationFee)}</dd><dt>Office address</dt><dd>${text([p.address,p.city,p.state].filter(Boolean).join(', '))}</dd><dt>Languages</dt><dd>${text(p.languages)}</dd><dt>Bar / licence number</dt><dd>${text(p.barRegistrationNumber)}</dd><dt>Lawyer ID</dt><dd>${escape(p.id)}</dd></dl><div class="detail-actions"><button class="btn btn-primary" data-choose >Choose this lawyer</button><button class="btn-outline" data-add-compare>${selected.has(p.id)?'Remove comparison':'Add to comparison'}</button></div><p class="phase-hint">Choose this lawyer to describe and submit your case. Case totals and completed-case statistics will follow the case review workflow.</p></article><p class="phase-hint">Verification status reflects administrator review. Registration alone does not verify credentials. Submitting a case is a request; the lawyer must accept it.</p></div></div>`;
    root.querySelector('[data-back]').onclick=()=>guarded(directory);
    root.querySelector('[data-choose]').onclick=()=>{chosen=p;guarded(()=>cases.submit(p.id));};
    root.querySelector('[data-add-compare]').onclick=event=>{if(toggleComparison(p,!selected.has(p.id)))event.target.textContent=selected.has(p.id)?'Remove comparison':'Add to comparison';};
    await showReviews(p.id,0);
  }
  async function showReviews(id,reviewPage) {
    const target=root.querySelector('[data-reviews]');
    const result=await api(`/api/lawyers/${encodeURIComponent(id)}/reviews?page=${reviewPage}`,undefined,true);
    if(!target.isConnected)return;
    target.innerHTML=result.items.length ? result.items.map(r=>`<article class="review-item"><span class="card-rating">${r.rating} / 5 · Verified client</span><p>${escape(r.comment)}</p><time>${escape(new Date(r.createdAt).toLocaleDateString())}</time></article>`).join(''):'<p>No reviews yet.</p>';
    if(result.totalPages>1){target.insertAdjacentHTML('beforeend',`<div class="pagination-bar"><button class="btn-outline" data-rprev ${reviewPage===0?'disabled':''}>Previous</button><span>${reviewPage+1} / ${result.totalPages}</span><button class="btn-outline" data-rnext ${reviewPage+1>=result.totalPages?'disabled':''}>Next</button></div>`);target.querySelector('[data-rprev]').onclick=()=>guarded(()=>showReviews(id,reviewPage-1));target.querySelector('[data-rnext]').onclick=()=>guarded(()=>showReviews(id,reviewPage+1));}
  }
  async function compare() {
    nav('compare');const sequence=++requestSequence;
    if(!selected.size){root.innerHTML='<div class="empty-state mt-4"><h2>Your comparison is empty</h2><p>Select up to three lawyers from the directory to compare their expertise, availability, and consultation fees.</p></div>';return;}
    const profiles=[];
    for(const id of selected.keys()){try{profiles.push(await api(`/api/lawyers/${encodeURIComponent(id)}`,undefined,true));}catch(error){if(error.status===404)selected.delete(id);else throw error;}}
    if(sequence!==requestSequence)return;
    if(!profiles.length){await compare();return;}
    const rows=[['Specialization',p=>p.specialization],['Experience',p=>`${p.yearsOfExperience} years`],['Location',p=>[p.city,p.state].filter(Boolean).join(', ')],['Languages',p=>p.languages],['Consultation',p=>p.consultationType],['Fee',p=>money(p.consultationFee)],['Availability',p=>p.available?'Available':'Availability not confirmed'],['Rating',rating],['Education',p=>p.education]];
    root.innerHTML=`<div class="compare-table-wrap"><table class="compare-table"><thead><tr><th>Compare expertise</th>${profiles.map(p=>`<th>${escape(p.fullName)}</th>`).join('')}</tr></thead><tbody>${rows.map(([label,value])=>`<tr><th>${label}</th>${profiles.map(p=>`<td>${text(value(p))}</td>`).join('')}</tr>`).join('')}<tr><th>Profile</th>${profiles.map(p=>`<td><button class="btn-outline" data-profile="${escape(p.id)}">View profile</button><button class="btn-outline mt-2" data-remove="${escape(p.id)}">Remove</button></td>`).join('')}</tr></tbody></table></div><p class="phase-hint">Up to three registered profiles. Selection stays only in this browser session.</p>`;
    root.querySelectorAll('[data-profile]').forEach(b=>b.onclick=()=>guarded(()=>detail(b.dataset.profile)));
    root.querySelectorAll('[data-remove]').forEach(b=>b.onclick=()=>{toggleComparison({id:b.dataset.remove},false);guarded(compare);});
  }
  async function edit() {
    nav('edit');const sequence=++requestSequence;
    root.innerHTML='<p class="phase-hint">Loading your profile…</p>';
    const p=await api('/api/lawyer/profile',undefined,true);if(sequence!==requestSequence)return;
    const state=container.querySelector('[data-verification]');if(state)state.textContent=`Profile status: ${p.verificationStatus.replaceAll('_',' ')}. Changes to specialization, experience or education require renewed review.`;
    root.innerHTML=`<form class="profile-editor" data-editor><h2>Professional profile · ${escape(p.id)}</h2><p class="phase-hint">Your bar number (${escape(p.barRegistrationNumber)}) is fixed at registration. Fields below are shared in the directory while your account is active.</p><div class="editor-grid">
      ${field('Specialization','specialization',p.specialization,'text','required maxlength="100"')}${field('Years of experience','yearsOfExperience',p.yearsOfExperience,'number','required min="0" max="80"')}
      ${field('City','city',p.city,'text','maxlength="100"')}${field('State','state',p.state,'text','maxlength="100"')}${field('Office address','address',p.address,'text','maxlength="500"')}${field('Languages','languages',p.languages,'text','maxlength="500"')}
      ${area('About you','biography',p.biography,2000)}${area('Education','education',p.education,2000)}${area('Professional experience','professionalExperience',p.professionalExperience,4000)}
      <div><label for="profile-mode">Consultation mode</label><select class="form-select" id="profile-mode" name="consultationType">${options(['ONLINE','OFFLINE','BOTH'],p.consultationType)}</select></div>${field('Consultation fee (₹, optional)','consultationFee',p.consultationFee,'number','min="0" max="99999999.99" step="0.01"')}
      <div class="wide"><label><input type="checkbox" name="available" ${p.available?'checked':''}> Available for consultation</label></div></div><button class="btn btn-primary mt-4" type="submit">Save profile</button></form>
      <form class="photo-form" data-photo><label for="profile-photo">Profile photo</label><input class="form-control" id="profile-photo" name="file" type="file" accept="image/png,image/jpeg" required><p class="phase-hint">PNG or JPEG, up to 2 MB. Images are resized and metadata removed. This professional photo is public while your account is active.</p><button class="btn-outline" type="submit">${p.hasPhoto?'Replace':'Upload'} photo</button></form>`;
    root.querySelector('[data-editor]').onsubmit=event=>{event.preventDefault();const form=event.target;const b=form.querySelector('button');b.disabled=true;guarded(async()=>{try{const data=Object.fromEntries(new FormData(form));data.version=p.version;data.yearsOfExperience=Number(data.yearsOfExperience);data.consultationFee=data.consultationFee===''?null:Number(data.consultationFee);data.available=form.elements.available.checked;await api('/api/lawyer/profile',data,true,'PUT');await edit();notice('Profile saved. Your current verification status is shown above.');}finally{b.disabled=false;}});};
    root.querySelector('[data-photo]').onsubmit=event=>{event.preventDefault();const b=event.target.querySelector('button');const data=new FormData(event.target);data.set('version',p.version);b.disabled=true;guarded(async()=>{try{await api('/api/lawyer/profile/photo',data,true);await edit();notice('Profile photo saved.');}finally{b.disabled=false;}});};
  }
  async function verify() {
    nav('verify');const sequence=++requestSequence;
    root.innerHTML='<p class="phase-hint">Loading verification queue…</p>';
    const result=await api(`/api/admin/lawyers?status=${queueStatus}&page=${queuePage}`,undefined,true);if(sequence!==requestSequence)return;
    root.innerHTML=`<div class="results-line"><span>${result.total} profiles</span><select class="form-select" aria-label="Verification status" data-status>${options(['PENDING_VERIFICATION','VERIFIED','REJECTED'],queueStatus)}</select></div><p class="phase-hint">Review the supplied professional information before approving. This is platform approval, not legal certification. All active lawyer accounts appear in client discovery with their verification status.</p>${result.items.map(p=>`<article class="verification-card"><h3>${escape(p.fullName)} · ${escape(p.id)}</h3><p>${escape(p.specialization)} · ${p.yearsOfExperience} years · ${text(p.city)}</p><p><strong>Bar / licence:</strong> ${escape(p.barRegistrationNumber)}</p><p><strong>Education:</strong> ${text(p.education)}</p><p><strong>Professional experience:</strong> ${text(p.professionalExperience)}</p><p><strong>Biography:</strong> ${text(p.biography)}</p><div class="detail-actions"><button class="btn btn-primary" data-approve="${escape(p.id)}" ${p.verificationStatus==='VERIFIED'?'disabled':''}>Approve profile</button><button class="btn-outline" data-reject="${escape(p.id)}" ${p.verificationStatus==='REJECTED'?'disabled':''}>Reject verification</button></div></article>`).join('')||'<div class="empty-state">No profiles in this queue.</div>'}<div class="pagination-bar"><button class="btn-outline" data-qprev ${queuePage===0?'disabled':''}>Previous</button><span>Page ${result.totalPages?queuePage+1:0} of ${result.totalPages}</span><button class="btn-outline" data-qnext ${queuePage+1>=result.totalPages?'disabled':''}>Next</button></div>`;
    root.querySelector('[data-status]').onchange=e=>{queueStatus=e.target.value;queuePage=0;guarded(verify);};
    root.querySelector('[data-qprev]').onclick=()=>{queuePage--;guarded(verify);};root.querySelector('[data-qnext]').onclick=()=>{queuePage++;guarded(verify);};
    for(const button of root.querySelectorAll('[data-approve],[data-reject]'))button.onclick=()=>{const id=button.dataset.approve||button.dataset.reject;const p=result.items.find(x=>x.id===id);button.disabled=true;guarded(async()=>{try{await api(`/api/admin/lawyers/${encodeURIComponent(id)}/verification`,{status:button.dataset.approve?'VERIFIED':'REJECTED',version:p.version},true,'PUT');await verify();notice('Verification updated.');}finally{button.disabled=false;}});};
  }
  for(const button of container.querySelectorAll('[data-view]'))button.onclick=()=>guarded(async()=>{const view=button.dataset.view;if(view==='admin-overview')await adminWorkspace.overview();else if(view==='admin-users')await adminWorkspace.users('');else if(view==='admin-activity')await adminWorkspace.activity();else if(view==='notifications')await notificationWorkspace.list();else if(view==='meetings')await meetings();else if(view==='dashboard')await dashboard();else if(view==='account')nav(view);else if(view==='directory')await directory();else if(view==='cases')await cases.list();else if(view==='compare')await compare();else if(view==='lawyer-cases')await lawyerCases.list();else if(view==='edit')await edit();else if(view==='verify')await verify();});
  await guarded(account.role==='CLIENT'?dashboard:account.role==='LAWYER'?lawyerCases.list:adminWorkspace.overview);
}




