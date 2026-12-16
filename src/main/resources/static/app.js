const STATUSES = ['missing', 'requested', 'received', 'approved', 'rejected'];
const app = document.getElementById('app'), msg = document.getElementById('msg');
const esc = s => String(s).replace(/[&<>"]/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c]));
const label = s => s.replaceAll('_', ' ');
const badge = r => `<span class="badge ${r.ready ? 'ready' : 'notready'}">${r.ready ? 'Ready' : 'Not ready'} · ${r.approved}/${r.required}</span>`;
let timer;
function toast(t) { msg.textContent = t; msg.hidden = false; clearTimeout(timer); timer = setTimeout(() => msg.hidden = true, 4000); }

async function api(url, opts) {
  const r = await fetch(url, opts);
  const body = await r.json().catch(() => ({}));
  if (!r.ok) throw Object.assign(new Error(body.detail || r.statusText), { status: r.status });
  return body;
}

async function list() {
  const apps = await api('/api/applications');
  app.innerHTML = `<table><tr><th>ID</th><th>Business</th><th>Applicant</th><th>Amount</th><th>Documents</th></tr>` +
    apps.map(a => `<tr class="row" data-id="${esc(a.id)}"><td>${esc(a.id)}</td><td>${esc(a.businessName)}</td><td>${esc(a.applicant)}</td>
      <td>$${Number(a.loanAmount).toLocaleString()}</td><td>${badge(a.readiness)}</td></tr>`).join('') + '</table>';
  app.querySelectorAll('.row').forEach(tr => tr.onclick = () => location.hash = '#/' + tr.dataset.id);
}

async function detail(id) {
  const d = await api('/api/applications/' + encodeURIComponent(id));
  const a = d.application;
  app.innerHTML = `<a class="back" href="#/">← All applications</a><h2>${esc(a.businessName)} ${badge(d.readiness)}</h2>
    <p>${esc(a.applicant)} · $${Number(a.loanAmount).toLocaleString()} · ${label(a.status)}</p>
    <table><tr><th>Document</th><th>Status</th></tr>` +
    d.documents.map(x => `<tr><td>${label(x.type)}</td><td><select data-type="${x.type}" data-version="${x.version}" data-current="${x.status}">
      ${STATUSES.map(s => `<option${s === x.status ? ' selected' : ''}>${s}</option>`).join('')}</select></td></tr>`).join('') + '</table>';
  app.querySelectorAll('select').forEach(sel => sel.onchange = async () => {
    try {
      await api(`/api/applications/${encodeURIComponent(id)}/documents/${sel.dataset.type}`, {
        method: 'PATCH', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ status: sel.value, version: Number(sel.dataset.version) })
      });
      toast('Saved');
    } catch (e) {
      toast(e.status === 409 ? 'Someone else changed this document. Reloaded latest.' : 'Error: ' + e.message);
    }
    await detail(id); // always re-render from server state
  });
}

async function route() {
  const id = location.hash.replace(/^#\//, '');
  try { await (id ? detail(id) : list()); }
  catch (e) { app.innerHTML = `<p>${esc(e.message)}</p><a href="#/">Back</a>`; }
}
addEventListener('hashchange', route);
route();
