'use strict';

function createNotificationWorkspace({container,root,api,escape,nav,openCase,openMeetings}) {
  let timer,stopped=false,polling=false,page=0,unread=false;
  const buttons=[...container.querySelectorAll('[data-view="notifications"]')];
  function badge(count){if(stopped||!container.isConnected)return;buttons.forEach(button=>{button.querySelector('[data-unread-count]').textContent=count>99?'99+':String(count);button.querySelector('[data-unread-count]').hidden=!count;button.setAttribute('aria-label',`Notifications, ${count} unread`);});}
  async function refresh(){if(stopped||polling||document.hidden||!container.isConnected)return;polling=true;try{badge((await api('/api/notifications/count',undefined,true)).unreadCount);}catch{if(container.isConnected)buttons.forEach(b=>b.setAttribute('aria-label','Notifications. Refresh the inbox to check for updates.'));}finally{polling=false;}}
  function schedule(){clearTimeout(timer);if(stopped)return;timer=setTimeout(async()=>{await refresh();if(!container.isConnected)stop();else schedule();},30000);}
  function visibility(){if(!document.hidden)refresh();}
  function stop(){stopped=true;clearTimeout(timer);document.removeEventListener('visibilitychange',visibility);}
  document.addEventListener('visibilitychange',visibility);refresh();schedule();
  async function list(){
    const sequence=nav('notifications');root.innerHTML='<section class="detail-panel" data-notification-inbox><p role="status">Loading notifications…</p></section>';const target=root.querySelector('[data-notification-inbox]');
    async function load(){
      const data=await api(`/api/notifications?unread=${unread}&page=${page}`,undefined,true);if(!target.isConnected||stopped)return;
      if(page>0&&!data.items.length){page=Math.max(0,data.totalPages-1);return load();}
      badge(data.unreadCount);
      target.innerHTML=`<div class="panel-title"><div><span class="eyebrow">STAY IN THE LOOP</span><h2>Notifications</h2></div><span class="case-status">${data.unreadCount} unread</span></div><p class="phase-hint">Case decisions and meeting updates, in one place. Open the case or meeting to see its current details.</p><div class="detail-actions notification-toolbar"><button class="btn-outline" data-inbox-filter>${unread?'Show all':'Unread only'}</button><button class="btn-outline" data-inbox-refresh>Refresh</button><button class="btn-outline" data-inbox-read-page ${data.items.some(n=>!n.readAt)?'':'disabled'}>Mark this page as read</button></div><p role="status" data-inbox-message></p><div class="notification-list">${data.items.map(n=>`<article class="notification-item ${n.readAt?'':'is-unread'}" data-notification="${escape(n.id)}"><div class="notification-dot" aria-hidden="true"></div><div class="notification-body"><span class="eyebrow">${escape(n.type.replaceAll('_',' '))} · ${n.readAt?'Read':'Unread'}</span><h3>${escape(n.message)}</h3><p class="phase-hint">${escape(n.caseId)}${n.meetingId?' · '+escape(n.meetingId):''} · ${escape(new Date(n.createdAt).toLocaleString())}</p><div class="detail-actions"><button class="text-action" data-inbox-open>${n.meetingId?'View case meetings':'Open case'} →</button>${n.readAt?'':'<button class="btn-outline" data-inbox-read>Mark as read</button>'}</div></div></article>`).join('')||'<div class="empty-state"><h3>You’re all caught up</h3><p>New case and meeting updates will appear here. Older events from before notifications were enabled are not added retroactively.</p></div>'}</div><div class="pagination-bar"><button class="btn-outline" data-inbox-prev ${page===0?'disabled':''}>Previous</button><span>Page ${data.totalPages?page+1:0} of ${data.totalPages}</span><button class="btn-outline" data-inbox-next ${page+1>=data.totalPages?'disabled':''}>Next</button></div>`;
      let busy=false;
      const run=async fn=>{if(busy)return;busy=true;const controls=[...target.querySelectorAll('button')],disabled=controls.map(b=>b.disabled);controls.forEach(b=>b.disabled=true);try{await fn();}catch(e){if(target.isConnected)target.querySelector('[data-inbox-message]').textContent=e.message;}finally{busy=false;controls.forEach((b,i)=>b.disabled=disabled[i]);}};
      target.querySelector('[data-inbox-refresh]').onclick=()=>run(load);
      target.querySelector('[data-inbox-filter]').onclick=()=>run(async()=>{unread=!unread;page=0;await load();});
      target.querySelector('[data-inbox-prev]').onclick=()=>run(async()=>{page--;await load();});target.querySelector('[data-inbox-next]').onclick=()=>run(async()=>{page++;await load();});
      target.querySelector('[data-inbox-read-page]').onclick=()=>run(async()=>{await api('/api/notifications/read-page',{ids:data.items.filter(n=>!n.readAt).map(n=>n.id)},true);await load();});
      for(const n of data.items){const item=target.querySelector(`[data-notification="${n.id}"]`);const mark=item.querySelector('[data-inbox-read]');if(mark)mark.onclick=()=>run(async()=>{await api(`/api/notifications/${n.id}/read`,{},true);await load();});item.querySelector('[data-inbox-open]').onclick=()=>run(async()=>{if(!n.readAt){await api(`/api/notifications/${n.id}/read`,{},true);await refresh();}if(target.isConnected)await(n.meetingId?openMeetings(n.caseId):openCase(n.caseId));});}
    }
    try{await load();}catch(e){if(target.isConnected)target.textContent=e.message;}
  }
  return {list,refresh,stop};
}
