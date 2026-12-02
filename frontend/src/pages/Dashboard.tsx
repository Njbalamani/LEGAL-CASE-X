import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  Briefcase, Scale, Gavel, CheckSquare, Users, Receipt, AlertTriangle, CalendarClock, ArrowUpRight
} from 'lucide-react'
import {
  ResponsiveContainer, AreaChart, Area, XAxis, YAxis, CartesianGrid, Tooltip,
  BarChart, Bar, PieChart, Pie, Cell
} from 'recharts'
import { api, apiError, dateTime, label, money } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import type { ClientRow, Dashboard as DashboardData, HearingRow, InvoiceRow, PageResponse, TaskDashboard, CaseRow } from '../api/types'
import { Badge, Card, PageHeader, Spinner, Stat, EmptyState } from '../components/ui'

const PIE = ['#c8a24a', '#2563a8', '#1f8a5b', '#6d4aa3', '#a9741b', '#bb3a3a', '#5b6475', '#e4c477', '#17243f']

export default function Dashboard() {
  const { user } = useAuth()
  if (user?.role === 'CLIENT') return <ClientDashboard />
  return <StaffDashboard />
}

function StaffDashboard() {
  const { user } = useAuth()
  const [data, setData] = useState<DashboardData | null>(null)
  const [hearings, setHearings] = useState<HearingRow[]>([])
  const [tasks, setTasks] = useState<TaskDashboard | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    Promise.all([
      api.get<DashboardData>('/analytics/dashboard'),
      api.get<HearingRow[]>('/hearings/upcoming?limit=6'),
      api.get<TaskDashboard>('/tasks/dashboard')
    ])
      .then(([d, h, t]) => { setData(d.data); setHearings(h.data); setTasks(t.data) })
      .catch((e) => setError(apiError(e)))
  }, [])

  if (error) return <Card><EmptyState text={error} /></Card>
  if (!data) return <Spinner text="Loading practice overview…" />

  const greeting = user?.fullName?.split(' ')[0] ?? 'there'
  return (
    <>
      <PageHeader
        title={`Good to see you, ${greeting}`}
        subtitle="A live overview of matters, hearings, workload and revenue."
        actions={<Link className="btn btn-primary" to="/cases">Open matters <ArrowUpRight size={15} /></Link>}
      />

      <div className="grid grid-stats" style={{ marginBottom: 18 }}>
        <Stat title="Total Matters" value={data.totalCases} hint={`${data.activeCases} active · ${data.closedCases} closed`} icon={<Briefcase size={20} />} tone="navy" />
        <Stat title="Pending Hearings" value={data.pendingHearings} hint={`${data.hearingsToday} today`} icon={<Gavel size={20} />} tone="blue" />
        <Stat title="Open Tasks" value={data.openTasks} hint={`${data.overdueTasks} overdue`} icon={<CheckSquare size={20} />} tone={data.overdueTasks > 0 ? 'red' : 'green'} />
        <Stat title="Active Clients" value={data.activeClients} hint={`${data.totalClients} total · ${data.totalLawyers} lawyers`} icon={<Users size={20} />} tone="purple" />
        <Stat title="Revenue Collected" value={money(data.totalRevenue)} hint={`${money(data.outstandingAmount)} outstanding`} icon={<Receipt size={20} />} tone="green" />
      </div>

      <div className="grid grid-2" style={{ marginBottom: 18 }}>
        <Card title="Matter registrations" action={<span className="muted">Last 6 months</span>}>
          <div className="chart-box">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={data.monthlyRegistrations} margin={{ top: 8, right: 8, left: -18, bottom: 0 }}>
                <defs>
                  <linearGradient id="reg" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="0%" stopColor="#c8a24a" stopOpacity={0.35} />
                    <stop offset="100%" stopColor="#c8a24a" stopOpacity={0.02} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="#eceae2" vertical={false} />
                <XAxis dataKey="month" tick={{ fontSize: 11, fill: '#7b8496' }} axisLine={false} tickLine={false} />
                <YAxis tick={{ fontSize: 11, fill: '#7b8496' }} axisLine={false} tickLine={false} allowDecimals={false} />
                <Tooltip contentStyle={{ borderRadius: 10, border: '1px solid #e6e2d8', fontSize: 12 }} />
                <Area type="monotone" dataKey="count" stroke="#b8912f" strokeWidth={2.2} fill="url(#reg)" />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </Card>

        <Card title="Matters by category">
          <div className="chart-box">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie data={data.caseCategories} dataKey="count" nameKey="name" cx="50%" cy="50%" innerRadius={58} outerRadius={92} paddingAngle={3}>
                  {data.caseCategories.map((_, i) => <Cell key={i} fill={PIE[i % PIE.length]} />)}
                </Pie>
                <Tooltip formatter={(v: number, n: string) => [v, label(n)]} contentStyle={{ borderRadius: 10, border: '1px solid #e6e2d8', fontSize: 12 }} />
              </PieChart>
            </ResponsiveContainer>
          </div>
          <div className="specialties">
            {data.caseCategories.slice(0, 6).map((c, i) => (
              <span key={c.name} className="chip plain"><i style={{ display: 'inline-block', width: 7, height: 7, borderRadius: 9, background: PIE[i % PIE.length], marginRight: 5 }} />{label(c.name)} {c.count}</span>
            ))}
          </div>
        </Card>
      </div>

      <div className="grid grid-3">
        <Card title="Upcoming hearings" className="span-2" action={<Link className="muted" to="/hearings">View all</Link>}>
          {hearings.length === 0 ? <EmptyState text="No upcoming hearings" /> : (
            <div className="list">
              {hearings.map((h) => (
                <div className="list-item" key={h.id}>
                  <div className="dot" />
                  <div className="grow">
                    <strong>{h.caseNumber} · {h.purpose}</strong>
                    <span>{h.caseTitle} · {h.courtName ?? 'Court TBD'} · {h.lawyerName ?? 'Unassigned'}</span>
                  </div>
                  <div className="right">
                    <div>{dateTime(h.hearingDate)}</div>
                    <Badge value={h.status} />
                  </div>
                </div>
              ))}
            </div>
          )}
        </Card>

        <Card title="Today & overdue tasks" action={<Link className="muted" to="/tasks">View all</Link>}>
          {!tasks ? <Spinner /> : (
            <div className="list">
              {[...tasks.overdue.slice(0, 3), ...tasks.today.slice(0, 4)].length === 0 && <EmptyState text="Nothing due today" />}
              {tasks.overdue.slice(0, 3).map((t) => (
                <div className="list-item" key={t.id}>
                  <AlertTriangle size={16} color="#bb3a3a" />
                  <div className="grow">
                    <strong>{t.title}</strong>
                    <span>{t.assignedLawyerName} · {dateTime(t.dueDate)}</span>
                  </div>
                  <Badge value="overdue" tone="red" />
                </div>
              ))}
              {tasks.today.map((t) => (
                <div className="list-item" key={t.id}>
                  <CalendarClock size={16} color="#a9741b" />
                  <div className="grow">
                    <strong>{t.title}</strong>
                    <span>{t.assignedLawyerName}</span>
                  </div>
                  <Badge value={t.priority} />
                </div>
              ))}
            </div>
          )}
        </Card>
      </div>

      <div className="grid grid-2 mt">
        <Card title="Revenue trend">
          <div className="chart-box">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data.monthlyRevenue} margin={{ top: 8, right: 8, left: -8, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#eceae2" vertical={false} />
                <XAxis dataKey="month" tick={{ fontSize: 11, fill: '#7b8496' }} axisLine={false} tickLine={false} />
                <YAxis tick={{ fontSize: 11, fill: '#7b8496' }} axisLine={false} tickLine={false} />
                <Tooltip formatter={(v: number) => money(v)} contentStyle={{ borderRadius: 10, border: '1px solid #e6e2d8', fontSize: 12 }} />
                <Bar dataKey="amount" fill="#17243f" radius={[5, 5, 0, 0]} barSize={26} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>

        <Card title="Lawyer workload" action={<Link className="muted" to="/lawyers">Team</Link>}>
          <div className="list">
            {data.lawyerWorkload.map((l) => (
              <div className="list-item" key={l.lawyerId}>
                <div className="grow">
                  <div className="between"><strong>{l.name}</strong><span>{l.activeCases}/{l.capacity} · {l.utilizationPercent}%</span></div>
                  <div className="progress" style={{ marginTop: 6 }}><i style={{ width: `${l.utilizationPercent}%`, background: l.utilizationPercent > 85 ? '#bb3a3a' : undefined }} /></div>
                </div>
              </div>
            ))}
          </div>
        </Card>
      </div>
    </>
  )
}

function ClientDashboard() {
  const { user } = useAuth()
  const [profile, setProfile] = useState<ClientRow | null>(null)
  const [cases, setCases] = useState<CaseRow[]>([])
  const [invoices, setInvoices] = useState<InvoiceRow[]>([])
  const [hearings, setHearings] = useState<HearingRow[]>([])
  const [error, setError] = useState('')

  useEffect(() => {
    Promise.all([
      api.get<ClientRow>('/clients/me'),
      api.get<PageResponse<CaseRow>>('/cases?size=5'),
      api.get<PageResponse<InvoiceRow>>('/invoices?size=5'),
      api.get<HearingRow[]>('/hearings/upcoming?limit=5')
    ])
      .then(([p, c, i, h]) => { setProfile(p.data); setCases(c.data.content); setInvoices(i.data.content); setHearings(h.data) })
      .catch((e) => setError(apiError(e)))
  }, [])

  if (error) return <Card><EmptyState text={error} /></Card>
  if (!profile) return <Spinner text="Loading your portal…" />

  const outstanding = invoices.reduce((sum, i) => sum + Number(i.balance ?? 0), 0)
  return (
    <>
      <PageHeader title={`Welcome, ${user?.fullName?.split(' ')[0]}`} subtitle={`${profile.name} · Client code ${profile.clientCode}`} actions={<Link className="btn btn-primary" to="/documents">My documents</Link>} />
      <div className="grid grid-stats" style={{ marginBottom: 18 }}>
        <Stat title="My Matters" value={profile.totalCases} hint={`${profile.activeCases} active`} icon={<Briefcase size={20} />} />
        <Stat title="Upcoming Hearings" value={hearings.length} hint={hearings[0] ? dateTime(hearings[0].hearingDate) : 'None scheduled'} icon={<Gavel size={20} />} tone="blue" />
        <Stat title="Outstanding Balance" value={money(outstanding)} hint={`${invoices.length} recent invoices`} icon={<Receipt size={20} />} tone={outstanding > 0 ? 'red' : 'green'} />
      </div>
      <div className="grid grid-2">
        <Card title="Recent matters" action={<Link className="muted" to="/cases">View all</Link>}>
          {cases.length === 0 ? <EmptyState text="No matters yet" /> : (
            <div className="list">
              {cases.map((c) => (
                <Link className="list-item" to={`/cases/${c.id}`} key={c.id}>
                  <div className="grow"><strong>{c.title}</strong><span>{c.caseNumber} · {label(c.category)}</span></div>
                  <Badge value={c.status} />
                </Link>
              ))}
            </div>
          )}
        </Card>
        <Card title="Upcoming hearings" action={<Link className="muted" to="/hearings">Calendar</Link>}>
          {hearings.length === 0 ? <EmptyState text="No hearings scheduled" /> : (
            <div className="list">
              {hearings.map((h) => (
                <div className="list-item" key={h.id}>
                  <div className="dot" />
                  <div className="grow"><strong>{h.caseNumber} · {h.purpose}</strong><span>{h.courtName ?? 'Court TBD'}</span></div>
                  <div className="right">{dateTime(h.hearingDate)}</div>
                </div>
              ))}
            </div>
          )}
        </Card>
      </div>
      <Card title="Recent invoices" className="mt" action={<Link className="muted" to="/billing">Billing</Link>}>
        {invoices.length === 0 ? <EmptyState text="No invoices" /> : (
          <div className="list">
            {invoices.map((i) => (
              <div className="list-item" key={i.id}>
                <div className="grow"><strong>{i.invoiceNumber}</strong><span>{i.caseNumber ?? 'General'} · due {i.dueDate ?? '—'}</span></div>
                <div className="right">{money(i.balance)}<br /><Badge value={i.status} /></div>
              </div>
            ))}
          </div>
        )}
      </Card>
    </>
  )
}
