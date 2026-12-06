import { useEffect, useRef, useState } from 'react';

const CLIENT_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID;

async function api(path, token, options = {}) {
  let res;
  try {
    res = await fetch(path, {
      ...options,
      headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    });
  } catch {
    throw Object.assign(new Error('Cannot reach the server. Is the backend running?'), { status: 0 });
  }
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw Object.assign(new Error(data.error || 'Something went wrong'), { status: res.status });
  return data;
}

function Login({ onLogin }) {
  const btn = useRef(null);
  const [error, setError] = useState(CLIENT_ID ? '' : 'VITE_GOOGLE_CLIENT_ID is not set in frontend/.env');

  useEffect(() => {
    if (!CLIENT_ID) return;
    let tries = 0;
    const timer = setInterval(() => {
      if (window.google?.accounts?.id) {
        clearInterval(timer);
        window.google.accounts.id.initialize({
          client_id: CLIENT_ID,
          callback: async (resp) => {
            setError('');
            try {
              onLogin(await api('/api/auth/google', null, { method: 'POST', body: JSON.stringify({ idToken: resp.credential }) }));
            } catch (e) {
              setError(e.message);
            }
          },
        });
        window.google.accounts.id.renderButton(btn.current, { theme: 'outline', size: 'large', text: 'signin_with' });
      } else if (++tries > 50) {
        clearInterval(timer);
        setError('Could not load Google Sign-In. Check your internet connection and reload.');
      }
    }, 200);
    return () => clearInterval(timer);
  }, []);

  return (
    <div className="card center">
      <h2 style={{ margin: 0 }}>Student Specialisation</h2>
      <div className="muted">Sign in with your Google account</div>
      <div ref={btn} />
      {error && <div className="err">{error}</div>}
    </div>
  );
}

function AccessDenied({ user, onLogout }) {
  return (
    <div className="card center">
      <h2 style={{ margin: 0 }}>Access denied</h2>
      <div>Signed in as <b>{user.email}</b> (Normal User).</div>
      <div className="muted">Only admin department employees can view student specialisations. Sign in with an admin account.</div>
      <button onClick={onLogout}>Sign out</button>
    </div>
  );
}

function Specialisations({ user, onLogout }) {
  const [filters, setFilters] = useState({ domains: [], specialisations: [] });
  const [domain, setDomain] = useState('');
  const [specialisation, setSpecialisation] = useState('');
  const [student, setStudent] = useState('');
  const [rows, setRows] = useState([]);
  const [error, setError] = useState('');

  const handle = (e) => (e.status === 401 ? onLogout() : setError(e.message));

  useEffect(() => {
    api('/api/filters', user.token).then(setFilters).catch(handle);
  }, []);

  useEffect(() => {
    const q = new URLSearchParams({ domain, specialisation, student });
    api(`/api/specialisations?${q}`, user.token)
      .then((r) => { setRows(r); setError(''); })
      .catch((e) => { setRows([]); handle(e); });
  }, [domain, specialisation, student]);

  const specOptions = filters.specialisations.filter((s) => !domain || s.domain === domain);

  return (
    <div className="card">
      <header>
        <div>
          <h2 style={{ margin: 0 }}>Student Specialisations</h2>
          <div className="muted">{user.name} · {user.email} · Admin</div>
        </div>
        <button onClick={onLogout}>Sign out</button>
      </header>
      <div className="filters">
        <select value={domain} onChange={(e) => { setDomain(e.target.value); setSpecialisation(''); }}>
          <option value="">All domains</option>
          {filters.domains.map((d) => <option key={d.name}>{d.name}</option>)}
        </select>
        <select value={specialisation} onChange={(e) => setSpecialisation(e.target.value)}>
          <option value="">All specialisations</option>
          {specOptions.map((s) => <option key={s.name}>{s.name}</option>)}
        </select>
        <input maxLength={100} placeholder="Student name or roll no" value={student} onChange={(e) => setStudent(e.target.value)} />
      </div>
      {error && <div className="err">{error}</div>}
      <table>
        <thead>
          <tr><th>Roll No</th><th>Student</th><th>Domain</th><th>Specialisation</th><th>Credits</th></tr>
        </thead>
        <tbody>
          {rows.map((r) => (
            <tr key={r.rollNo + r.specialisation}>
              <td>{r.rollNo}</td><td>{r.studentName}</td><td>{r.domain}</td>
              <td>{r.specialisation}</td><td>{r.credits}</td>
            </tr>
          ))}
          {rows.length === 0 && !error && <tr><td colSpan="5">No matching specialisations.</td></tr>}
        </tbody>
      </table>
    </div>
  );
}

export default function App() {
  const [user, setUser] = useState(() => JSON.parse(sessionStorage.getItem('user') || 'null'));

  const login = (u) => { sessionStorage.setItem('user', JSON.stringify(u)); setUser(u); };
  const logout = () => {
    if (user) api('/api/logout', user.token, { method: 'POST' }).catch(() => {});
    window.google?.accounts?.id?.disableAutoSelect();
    sessionStorage.removeItem('user');
    setUser(null);
  };

  return (
    <div className="wrap">
      {!user ? <Login onLogin={login} />
        : user.role === 'ADMIN' ? <Specialisations user={user} onLogout={logout} />
        : <AccessDenied user={user} onLogout={logout} />}
    </div>
  );
}
