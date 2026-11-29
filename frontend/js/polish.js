'use strict';

function initializeWorkspaceChrome(container) {
 const sidebar=container.querySelector('.workspace-sidebar'),nav=sidebar.querySelector('.workspace-nav');
 nav.id='workspace-navigation';
 const toggle=document.createElement('button');toggle.type='button';toggle.className='mobile-menu-toggle';toggle.setAttribute('aria-controls',nav.id);toggle.setAttribute('aria-expanded','false');toggle.textContent='Menu';sidebar.insertBefore(toggle,nav);
 function close(){sidebar.classList.remove('menu-open');toggle.setAttribute('aria-expanded','false');toggle.textContent='Menu';}
 toggle.onclick=()=>{const open=toggle.getAttribute('aria-expanded')!=='true';sidebar.classList.toggle('menu-open',open);toggle.setAttribute('aria-expanded',String(open));toggle.textContent=open?'Close menu':'Menu';};
 sidebar.addEventListener('click',e=>{if(e.target.closest('[data-view]')&&matchMedia('(max-width:760px)').matches)close();});
 sidebar.addEventListener('keydown',e=>{if(e.key==='Escape'&&sidebar.classList.contains('menu-open')){close();toggle.focus();}});
 const heading=container.querySelector('h1');heading.id='workspace-heading';document.querySelector('.skip-link').href='#workspace-heading';
}

function mountCaseShortcuts(root) {
 const sections=[['data-ai-analysis','AI insights'],['data-case-rag','Ask documents'],['data-case-meetings','Meetings'],['data-lawyer-documents','Documents'],['data-case-documents','Documents'],['data-case-history','History']];
 const bar=document.createElement('nav');bar.className='case-jump-nav';bar.setAttribute('aria-label','Case sections');
 const label=document.createElement('span');label.textContent='Jump to';bar.append(label);
 for(const [attribute,title] of sections){const target=root.querySelector(`[${attribute}]`);if(!target)continue;target.tabIndex=-1;const button=document.createElement('button');button.type='button';button.className='btn-outline';button.textContent=title;button.onclick=()=>{target.focus({preventScroll:true});target.scrollIntoView({behavior:matchMedia('(prefers-reduced-motion: reduce)').matches?'auto':'smooth',block:'start'});};bar.append(button);}
 root.querySelector('.case-heading')?.after(bar);
}

for(const input of document.querySelectorAll('#login-password,#register-password,#confirm-password')){
 const wrap=document.createElement('div');wrap.className='password-field';input.before(wrap);wrap.append(input);
 const button=document.createElement('button');button.type='button';button.className='password-toggle';button.setAttribute('aria-controls',input.id);button.setAttribute('aria-pressed','false');button.textContent='Show';button.setAttribute('aria-label','Show '+(input.id==='confirm-password'?'confirmation password':'password'));wrap.append(button);
 function hide(){input.type='password';button.textContent='Show';button.setAttribute('aria-pressed','false');button.setAttribute('aria-label','Show '+(input.id==='confirm-password'?'confirmation password':'password'));}
 button.onclick=()=>{const show=input.type==='password';input.type=show?'text':'password';button.textContent=show?'Hide':'Show';button.setAttribute('aria-pressed',String(show));button.setAttribute('aria-label',(show?'Hide ':'Show ')+(input.id==='confirm-password'?'confirmation password':'password'));};
 input.form.addEventListener('reset',hide);
}
