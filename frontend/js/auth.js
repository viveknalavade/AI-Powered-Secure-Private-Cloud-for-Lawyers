'use strict';
// Deliberately memory-only. No JWTs in localStorage, sessionStorage, cookies or URLs.
let token = null;
const access = document.getElementById('access-view');
const workspace = document.getElementById('workspace-view');
const loginForm = document.getElementById('login-form');
const registerForm = document.getElementById('register-form');
const feedback = document.getElementById('feedback');
const content = document.getElementById('workspace-content');

function message(text, kind = 'error', target = feedback) {
  target.textContent = text; target.dataset.kind = kind; target.hidden = false;
}
function showForm(mode) {
  loginForm.hidden = mode !== 'login'; registerForm.hidden = mode !== 'register';
  for (const name of ['login', 'register']) {
    const button = document.getElementById(`show-${name}`);
    button.classList.toggle('selected', name === mode); button.setAttribute('aria-pressed', String(name === mode));
  }
  feedback.hidden = true;
}
function signedOut() {
  document.querySelector('.skip-link').href='#main-content';
  window.stopNotificationUpdates?.();window.stopNotificationUpdates=null;
  document.body.classList.remove("dashboard-open"); token = null; content.replaceChildren(); access.hidden = false; workspace.hidden = true;
  loginForm.reset(); showForm('login');
}
async function api(path, data, authenticated = false, method, binary = false) {
  const headers = { Accept: 'application/json' };
  const multipart = data instanceof FormData;
  if (data !== undefined && !multipart) headers['Content-Type'] = 'application/json';
  if (authenticated && token) headers.Authorization = `Bearer ${token}`;
  const controller = new AbortController(); const timer = setTimeout(() => controller.abort(), path.endsWith("/rag/index") ? 150000 : path.endsWith("/rag/ask") ? 90000 : path.endsWith("/ai/analyze") ? 90000 : multipart || binary ? 60000 : 15000);
  try {
    const response = await fetch(path, { method: method || (data === undefined ? 'GET' : 'POST'), headers,
      body: data === undefined ? undefined : multipart ? data : JSON.stringify(data), cache: 'no-store', signal: controller.signal });
    if(response.ok && binary)return await response.blob();
    const body = await response.json();
    if (!response.ok) {
      if (response.status === 401 && authenticated) { signedOut(); message('Your session expired. Sign in again to continue.'); }
      const error = new Error(body.message || 'The request could not be completed.');
      error.status = response.status; throw error;
    }
    return body;
  } catch (error) {
    if (error.name === 'AbortError' || error instanceof TypeError) throw new Error('Connection unavailable. Check the server and try again.');
    throw error;
  } finally { clearTimeout(timer); }
}
async function openWorkspace(role) {
  const routes = { CLIENT: 'client', LAWYER: 'lawyer', ADMIN: 'admin' };
  const route = routes[role]; if (!route) throw new Error('Unsupported account role.');
  const account = await api(`/api/${route}/dashboard`, undefined, true);
  const template = await fetch(`/pages/${route}.html`, { cache: 'no-store' });
  if (!template.ok) throw new Error('Unable to load your workspace. Please sign in again.');
  // Only trusted, local template HTML is inserted. Every API-supplied value below uses textContent.
  content.innerHTML = await template.text();
  for (const element of content.querySelectorAll('[data-account]')) {
    element.textContent = account[element.dataset.account] ?? 'Not applicable';
  }
  const verification = content.querySelector('[data-verification]');
  if (verification) verification.textContent = account.verificationStatus === 'PENDING_VERIFICATION'
    ? 'Your professional profile is pending verification. This account screen does not grant approval to take cases.'
    : `Professional verification: ${account.verificationStatus}`;
  content.querySelector('[data-logout]').addEventListener('click', async (event) => {
    event.target.disabled = true;
    try { await api('/api/auth/logout', {}, true); signedOut(); message('Signed out. All existing account sessions have been revoked.', 'success'); }
    catch (error) {
      message(error.message, 'error', token ? document.getElementById('workspace-feedback') : feedback);
      event.target.disabled = false;
    }
  });
  document.body.classList.add("dashboard-open"); access.hidden = true; workspace.hidden = false;
  document.getElementById('workspace-feedback').hidden = true;
  initializeWorkspaceChrome(content);
  await mountPhase4(account, content, api);
  content.querySelector('h1').focus();
}
async function submit(form, action) {
  const button = form.querySelector('button[type=submit]'); const label = button.textContent;
  button.disabled = true; button.textContent = 'Please wait…'; feedback.hidden = true;
  try { await action(); } catch (error) { message(error.message); }
  finally { button.disabled = false; button.textContent = label; }
}
loginForm.addEventListener('submit', event => {
  event.preventDefault(); submit(loginForm, async () => {
    const result = await api('/api/auth/login', Object.fromEntries(new FormData(loginForm)));
    token = result.accessToken;
    loginForm.reset();
    try { await openWorkspace(result.account.role); }
    catch (error) { token = null; throw error; }
  });
});
registerForm.addEventListener('submit', event => {
  event.preventDefault(); submit(registerForm, async () => {
    const values = Object.fromEntries(new FormData(registerForm));
    if (values.password !== document.getElementById('confirm-password').value) throw new Error('The passwords do not match.');
    if ([...values.password].length < 12 || new TextEncoder().encode(values.password).length > 72) throw new Error('Use at least 12 characters and at most 72 UTF-8 bytes.');
    const data = { fullName: values.fullName, email: values.email, phone: values.phone, password: values.password, role: values.role };
    if (values.role === 'LAWYER') {
      data.lawyer = {};
      for (const key of ['barRegistrationNumber','specialization','address','city','state','languages','education','professionalExperience','biography','consultationType']) data.lawyer[key] = values[key];
      data.lawyer.yearsOfExperience = Number(values.yearsOfExperience);
      data.lawyer.consultationFee = values.consultationFee === '' ? null : Number(values.consultationFee);
    }
    const result = await api('/api/auth/register', data);
    registerForm.reset(); updateLawyerFields(); showForm('login');
    document.getElementById('login-email').value = result.email;
    message(`Account created: ${result.userId} · ${result.profileId}. ${result.role === 'LAWYER' ? 'Your lawyer profile is pending verification. ' : ''}You can now sign in.`, 'success');
  });
});
function updateLawyerFields() {
  const enabled = document.getElementById('register-role').value === 'LAWYER';
  const fields = document.getElementById('lawyer-fields'); fields.hidden = !enabled; fields.disabled = !enabled;
}
document.getElementById('register-role').addEventListener('change', updateLawyerFields);
document.getElementById('show-login').addEventListener('click', () => showForm('login'));
document.getElementById('show-register').addEventListener('click', () => showForm('register'));
showForm(location.hash === '#register' ? 'register' : 'login');

