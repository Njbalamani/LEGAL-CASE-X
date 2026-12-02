import { useState } from 'react'
import { Landmark, ShieldCheck, Scale, Sparkles, ArrowRight } from 'lucide-react'
import { useAuth } from '../auth/AuthContext'
import { apiError } from '../api/client'

const DEMO = [
  { label: 'Super Admin', email: 'admin@legalcasex.com', password: 'Admin@12345' },
  { label: 'Firm Admin', email: 'firmadmin@legalcasex.com', password: 'FirmAdmin@123' },
  { label: 'Advocate', email: 'aisha.rahman@legalcasex.com', password: 'Advocate@123' },
  { label: 'Finance', email: 'finance@legalcasex.com', password: 'Finance@123' },
  { label: 'Client', email: 'client@legalcasex.com', password: 'Client@123' },
  { label: 'Assistant', email: 'assistant@legalcasex.com', password: 'Assistant@123' }
]

export default function Login() {
  const { login } = useAuth()
  const [email, setEmail] = useState('admin@legalcasex.com')
  const [password, setPassword] = useState('Admin@12345')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const submit = async (e: React.FormEvent) => {
    e.preventDefault()
    setBusy(true)
    setError('')
    try {
      await login(email.trim(), password)
    } catch (err) {
      setError(apiError(err))
    } finally {
      setBusy(false)
    }
  }

  const fill = (e: string, p: string) => {
    setEmail(e)
    setPassword(p)
    setError('')
  }

  return (
    <div className="login">
      <section className="login-hero">
        <div className="login-brand">
          <div className="brand-mark"><Landmark size={24} /></div>
          <div>
            <strong>LegalCaseX</strong>
            <span>Practice Intelligence</span>
          </div>
        </div>
        <div>
          <h1>Run your firm with <em>clarity</em> and confidence.</h1>
          <p>One secure workspace for matters, hearings, documents, evidence, billing and client collaboration — built for modern legal practice.</p>
          <div className="login-points">
            <div><ShieldCheck size={17} /> Role-based access with full audit trail</div>
            <div><Scale size={17} /> Matter, hearing and task orchestration</div>
            <div><Sparkles size={17} /> Real-time analytics and revenue insight</div>
          </div>
        </div>
        <div className="login-foot">© {new Date().getFullYear()} LegalCaseX · Synthetic demo environment. No real legal data.</div>
      </section>

      <section className="login-panel">
        <div className="login-card">
          <h2>Welcome back</h2>
          <p>Sign in to your LegalCaseX workspace.</p>
          <form className="login-form" onSubmit={submit}>
            {error && <div className="login-error">{error}</div>}
            <label className="field">
              <span>Email address</span>
              <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} autoComplete="username" required />
            </label>
            <label className="field">
              <span>Password</span>
              <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} autoComplete="current-password" required />
            </label>
            <button className="btn btn-gold" type="submit" disabled={busy}>
              {busy ? 'Signing in…' : 'Sign in'} {!busy && <ArrowRight size={16} />}
            </button>
          </form>
          <div className="demo">
            <p>Demo accounts — click to fill</p>
            <div className="demo-grid">
              {DEMO.map((d) => (
                <button key={d.email} type="button" onClick={() => fill(d.email, d.password)}>
                  <strong>{d.label}</strong>
                  <span>{d.email}</span>
                </button>
              ))}
            </div>
          </div>
        </div>
      </section>
    </div>
  )
}
