import { useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { api, setAuth } from './api'
import './style.css'

const STATUS = { OPEN: 'Ouvert', IN_PROGRESS: 'En cours', RESOLVED: 'Résolu', CLOSED: 'Fermé' }
const PRIORITY = { LOW: 'Basse', MEDIUM: 'Moyenne', HIGH: 'Haute', CRITICAL: 'Critique' }

function Sla({ ticket }) {
  const [now, setNow] = useState(Date.now())
  useEffect(() => { const id = setInterval(() => setNow(Date.now()), 1000); return () => clearInterval(id) }, [])
  if (ticket.status !== 'OPEN' && ticket.status !== 'IN_PROGRESS') return <span>—</span>
  const diff = new Date(ticket.dueAt).getTime() - now
  const total = Math.floor(Math.abs(diff) / 1000)
  const time = `${Math.floor(total / 3600)} h ${Math.floor(total / 60) % 60} min ${total % 60} s`
  const color = diff < 0 ? '#b00020' : diff < 2 * 3600000 ? '#d97706' : '#15803d'
  return <b style={{ color }}>{diff < 0 ? 'Retard : ' : 'Reste : '}{time}</b>
}

function Login({ onLogin }) {
  const [email, setEmail] = useState('alice@client.tn')
  const [password, setPassword] = useState('password123')
  const [error, setError] = useState('')
  const submit = async e => {
    e.preventDefault()
    setAuth(email, password)
    try { onLogin(await api('/me')) } catch { setError('Connexion impossible (identifiants ou serveur).') }
  }
  return <form className="card login" onSubmit={submit}>
    <h1>HelpDesk</h1>
    <input value={email} onChange={e => setEmail(e.target.value)} aria-label="Email" />
    <input type="password" value={password} onChange={e => setPassword(e.target.value)} aria-label="Mot de passe" />
    <button>Se connecter</button>
    {error && <p className="error">{error}</p>}
  </form>
}

function NewTicket({ onDone, run }) {
  const [form, setForm] = useState({ title: '', description: '', priority: 'MEDIUM' })
  const [advice, setAdvice] = useState(null)
  const set = key => e => setForm({ ...form, [key]: e.target.value })
  useEffect(() => {
    let current = true
    const timer = setTimeout(() => api('/suggest-priority?text=' + encodeURIComponent(form.title + ' ' + form.description.slice(0, 400)))
      .then(a => current && setAdvice(a)).catch(() => {}), 300)
    return () => { current = false; clearTimeout(timer) }
  }, [form.title, form.description])
  const submit = e => { e.preventDefault(); run(async () => onDone((await api('/tickets', 'POST', form)).id)) }
  return <form className="card" onSubmit={submit}>
    <h2>Nouveau ticket</h2>
    <input placeholder="Titre (5 caractères minimum)" value={form.title} onChange={set('title')} required minLength={5} />
    <textarea placeholder="Description" value={form.description} onChange={set('description')} required />
    {advice?.keywords.length > 0 && <p>Priorité suggérée : <b>{PRIORITY[advice.priority]}</b> ({advice.keywords.join(', ')}){' '}
      <button type="button" onClick={() => setForm({ ...form, priority: advice.priority })}>Appliquer</button></p>}
    <select value={form.priority} onChange={set('priority')}>
      {Object.entries(PRIORITY).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
    </select>
    <button>Créer</button>
  </form>
}

function Detail({ id, staff, run }) {
  const [ticket, setTicket] = useState(null)
  const [comments, setComments] = useState([])
  const [text, setText] = useState('')
  const load = async () => {
    setTicket(await api('/tickets/' + id))
    setComments(await api(`/tickets/${id}/comments`))
  }
  useEffect(() => { run(load) }, [id])
  const act = (path, method, body) => run(async () => { await api(`/tickets/${id}${path}`, method, body); await load() })
  if (!ticket) return null
  return <div className="card">
    <h2>#{ticket.id} {ticket.title}</h2>
    <p>{ticket.description}</p>
    <p>{PRIORITY[ticket.priority]} · {STATUS[ticket.status]} · Agent : {ticket.assigneeName || 'non assigné'}
      </p>
    <p>Délai SLA : <Sla ticket={ticket} /></p>
    {staff && <p>
      {ticket.status === 'OPEN' && !ticket.assigneeName && <button onClick={() => act('/auto-assign', 'POST')}>Assignation automatique</button>}
      {ticket.nextStatuses.map(s => <button key={s} onClick={() => act('/status', 'PATCH', { status: s })}>Passer à : {STATUS[s]}</button>)}
    </p>}
    <h3>Commentaires</h3>
    {comments.map((c, i) => <p key={i}><b>{c.authorName}</b> : {c.content}</p>)}
    <form onSubmit={e => { e.preventDefault(); act('/comments', 'POST', { content: text }); setText('') }}>
      <input value={text} onChange={e => setText(e.target.value)} placeholder="Votre message" required />
      <button>Commenter</button>
    </form>
    <h3>Historique</h3>
    {ticket.history.map((h, i) => <small key={i}>{new Date(h.at).toLocaleString('fr-FR')} : {h.message}</small>)}
  </div>
}

function Dashboard({ run }) {
  const [data, setData] = useState(null)
  useEffect(() => { run(async () => setData(await api('/dashboard'))) }, [])
  if (!data) return null
  const s = data.stats
  return <div className="card">
    <h2>Tableau de bord</h2>
    <div className="stats">{[['Ouverts', s.open], ['En cours', s.inProgress], ['Résolus', s.resolved], ['Fermés', s.closed], ['En retard', s.overdue]]
      .map(([label, n]) => <div key={label}><strong>{n}</strong>{label}</div>)}</div>
    <h3>Charge des agents</h3>
    {data.loads.map(l => <p key={l.agentId}>{l.name} : {l.active} ticket(s) actif(s)</p>)}
  </div>
}

function App() {
  const [me, setMe] = useState(null)
  const [view, setView] = useState({ name: 'list' })
  const [tickets, setTickets] = useState([])
  const [q, setQ] = useState('')
  const [error, setError] = useState('')
  const run = async action => { setError(''); try { await action() } catch (e) { setError(e.message) } }
  useEffect(() => {
    if (me && view.name === 'list') run(async () => setTickets((await api('/tickets?size=50&q=' + encodeURIComponent(q))).items))
  }, [me, view, q])
  if (!me) return <Login onLogin={setMe} />
  const staff = me.role !== 'CLIENT'
  const open = id => setView({ name: 'detail', id })
  return <>
    <nav>
      <b>HelpDesk</b>
      <button onClick={() => setView({ name: 'list' })}>Tickets</button>
      {me.role !== 'AGENT' && me.role !== 'ADMIN' && <button onClick={() => setView({ name: 'new' })}>Nouveau</button>}
      {staff && <button onClick={() => setView({ name: 'dashboard' })}>Tableau de bord</button>}
      <span>{me.name}</span>
      <button onClick={() => { setAuth('', ''); setMe(null); setView({ name: 'list' }) }}>Déconnexion</button>
    </nav>
    <main>
      {error && <p className="error">{error}</p>}
      {view.name === 'new' && <NewTicket run={run} onDone={open} />}
      {view.name === 'detail' && <Detail id={view.id} staff={staff} run={run} />}
      {view.name === 'dashboard' && <Dashboard run={run} />}
      {view.name === 'list' && <div className="card">
        <input placeholder="Rechercher" value={q} onChange={e => setQ(e.target.value)} />
        <table><thead><tr><th>#</th><th>Titre</th><th>Priorité</th><th>Statut</th><th>SLA</th></tr></thead>
          <tbody>{tickets.map(t => <tr key={t.id} className={t.overdue ? 'late' : ''}>
            <td>{t.id}</td><td><button className="link" onClick={() => open(t.id)}>{t.title}</button></td>
            <td>{PRIORITY[t.priority]}</td><td>{STATUS[t.status]}</td><td><Sla ticket={t} /></td></tr>)}</tbody></table>
      </div>}
    </main>
  </>
}

createRoot(document.getElementById('root')).render(<App />)
