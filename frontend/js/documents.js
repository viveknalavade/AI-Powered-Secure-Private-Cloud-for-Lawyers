'use strict';

async function mountDocuments(target,caseId,api,escape,canUpload=true) {
  if(!target?.isConnected)return;
  const base=`/api/cases/${encodeURIComponent(caseId)}/documents`;
  target.innerHTML='<h3>Confidential documents</h3><p role="status">Loading documents…</p>';
  try {
    const documents=await api(base,undefined,true);
    if(!target.isConnected)return;
    target.innerHTML=`<h3>Confidential documents</h3><p>Files are encrypted before storage. Only the client and the lawyer assigned to this case can download them. Downloads are checked for integrity before being released.</p>
      <div data-document-feedback role="status"></div>
      <div class="document-list">${documents.map(d=>`<article class="document-row"><div><strong>${escape(d.fileName)}</strong><p class="phase-hint">${escape(d.id)} · ${(d.fileSize/1024).toFixed(1)} KB · ${escape(new Date(d.uploadedAt).toLocaleString())}<br>AES-256-GCM encrypted</p></div><button class="btn-outline" type="button" data-download="${escape(d.id)}">Download</button></article>`).join('')||'<p>No documents uploaded yet.</p>'}</div>
      <form data-document-upload><label for="case-documents">Add evidence files</label><input class="form-control" type="file" name="files" id="case-documents" multiple accept=".pdf,.docx,.png,.jpg,.jpeg" required><p class="phase-hint">PDF, DOCX, PNG or JPEG. Up to 5 files per upload, 5 MB each and 20 MB total. Maximum 50 documents per case. Original evidence bytes are preserved; images may include metadata.</p><button class="btn btn-primary" type="submit">Encrypt and upload</button></form>`;
    const feedback=target.querySelector('[data-document-feedback]');
    const report=(message,error=true)=>{if(feedback.isConnected){feedback.className=`inline-notice${error?' discovery-error':''}`;feedback.textContent=message;}};
    target.querySelectorAll('[data-download]').forEach(button=>button.onclick=async()=>{
      button.disabled=true;
      try {
        const d=documents.find(item=>item.id===button.dataset.download);
        const blob=await api(`/api/documents/${encodeURIComponent(d.id)}/download`,undefined,true,'GET',true);
        if(!target.isConnected)return;
        const url=URL.createObjectURL(blob);const link=document.createElement('a');link.href=url;link.download=d.fileName;
        document.body.append(link);link.click();link.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);
        report('Integrity verified. Download started. Your downloaded copy is decrypted.',false);
      }catch(error){report(error.message);}finally{button.disabled=false;}
    });
    if(!canUpload){target.querySelector('[data-document-upload]').remove();return;}
    target.querySelector('[data-document-upload]').onsubmit=async event=>{
      event.preventDefault();const form=event.target;const files=[...form.elements.files.files];const button=form.querySelector('button');
      if(button.disabled)return;
      if(!files.length || files.length>5 || files.some(f=>f.size===0 || f.size>5*1024*1024) || files.reduce((n,f)=>n+f.size,0)>20*1024*1024){report('Choose 1–5 nonempty files, no more than 5 MB each or 20 MB total.');return;}
      button.disabled=true;button.textContent='Validating and encrypting…';
      try{await api(`/api/client/cases/${encodeURIComponent(caseId)}/documents`,new FormData(form),true);await mountDocuments(target,caseId,api,escape);}
      catch(error){report(`${error.message} If the connection was interrupted, reopen this case to check the document list before retrying.`);}
      finally{button.disabled=false;button.textContent='Encrypt and upload';}
    };
  }catch(error){if(target.isConnected){target.innerHTML='<h3>Confidential documents</h3>';const message=document.createElement('p');message.textContent=error.message;target.append(message);}}
}

