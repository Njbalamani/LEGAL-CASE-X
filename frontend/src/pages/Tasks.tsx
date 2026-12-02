import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { Plus, AlertTriangle, Clock, CheckCircle2 } from 'lucide-react'
import { api, apiError, dateTime, label } from '../api/client'
import { useToast } from '../components/Toast'
import type { LawyerRow, PageResponse, TaskDashboard, TaskRow } from '../api/types'
import { Badge, Button, Card, EmptyState, Field, Input, Modal, PageHeader, Select, Spinner, Stat, Textarea } from '../components/ui'

interface CaseOption { id: number; caseNumber: string; title: string; status: string; clientName: string }
const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH', 'URGENT']
const COLUMNS: { key: string; label: string }[] = [
  { key: 'TODO', label: 'To do' }, { key: 'IN_PROGRESS', label: 'In progress' },
  { key: 'BLOCKED', label: 'Blocked' }, { key: 'DONE', label: 'Done' }
]

export default function Tasks() {
  const toast = useToast()
  const [tasks, setTasks] = useState<TaskRow[]>([])
  const [dash, setDash] = useState<TaskDashboard | null>(null)
  const [lawyers, setLawyers] = useState<LawyerRow[]>([])
  const [cases, setCases] = useState<CaseOption[]>([])
  const [assignee, setAssignee] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [open, setOpen] = useState(false)
  const [saving, setSaving] = useState(false)
  const [form, setForm] = useState({ title: '', description: '', caseId: '', assignedLawyerId: '', dueDate: '', priority: 'MEDIUM' })

  const load = useCallback(() => {
    setLoading(true)
    const q = new URLSearchParams({ page: '0', size: '100' })
    if (assignee) q.set('lawyerId', assignee)
    Promise.all([
      api.get<PageResponse<TaskRow>>(`/tasks?${q}`),
      api.get<TaskDashboard>('/tasks/dashboard')
    ]).then(([t, d]) => { setTasks(t.data.content); setDash(d.data); setError('') })
      .catch((e) => setError(apiError(e)))
      .finally(() => setLoading(false))
  }, [assignee])

  useEffect(() => { load() }, [load])
  useEffect(() => {
    Promise.all([api.get<PageResponse<LawyerRow>>('/lawyers?size=100'), api.get<CaseOption[]>('/cases/options')])
      .then(([l, c]) => { setLawyers(l.data.content); setCases(c.data) }).catch(() => undefined)
  }, [])

  const grouped = useMemo(() => {
    const map: Record<string, TaskRow[]> = { TODO: [], IN_PROGRESS: [], BLOCKED: [], DONE: [], CANCELLED: [] }
    for (const t of tasks) (map[t.status] ??= []).push(t)
    return map
  }, [tasks])

  const setTaskStatus = async (taskId: number, value: string) => {
    try {
      await api.patch(`/tasks/${taskId}/status`, { status: value })
      setTasks((prev) => prev.map((t) => t.id === taskId ? { ...t, status: value } : t))
      toast.push('Task moved', 'success')
      api.get<TaskDashboard>('/tasks/dashboard').then((r) => setDash(r.data)).catch(() => undefined)
    } catch (e) { toast.push(apiError(e), 'error') }
  }

  const create = async (e: React.FormEvent) => {
    e.preventDefault(); setSaving(true)
    try {
      await api.post('/tasks', {
        title: form.title, description: form.description || undefined,
        caseId: form.caseId ? Number(form.caseId) : undefined,
        assignedLawyerId: Number(form.assignedLawyerId), dueDate: form.dueDate, priority: form.priority
      })
      toast.push('Task created', 'success'); setOpen(false); setForm({ title: '', description: '', caseId: '', assignedLawyerId: '', dueDate: '', priority: 'MEDIUM' }); load()
    } catch (err) { toast.push(apiError(err), 'error') } finally { setSaving(false) }
  }

  if (loading && !dash) return <Spinner text="Loading task board…" />

  return (
    <>
      <PageHeader title="Tasks" subtitle="Execution board for deadlines and deliverables."
        actions={<Button variant="gold" onClick={() => setOpen(true)}><Plus size={16} /> New task</Button>} />

      {dash && (
        <div className="grid grid-stats" style={{ marginBottom: 18 }}>
          <Stat title="Open tasks" value={dash.openTasks} icon={<Clock size={20} />} />
          <Stat title="Overdue" value={dash.overdueTasks} hint="Needs attention" icon={<AlertTriangle size={20} />} tone={dash.overdueTasks ? 'red' : 'green'} />
          <Stat title="Due today" value={dash.dueToday} icon={<Clock size={20} />} tone="blue" />
          <Stat title="Completed today" value={dash.completedToday} icon={<CheckCircle2 size={20} />} tone="green" />
        </div>
      )}

      <div className="filters">
        <Select value={assignee} onChange={(e) => setAssignee(e.target.value)}>
          <option value="">All assignees</option>
          {lawyers.map((l) => <option key={l.id} value={l.id}>{l.fullName}</option>)}
        </Select>
        <div className="grow" />
        <span className="muted">{tasks.length} tasks</span>
      </div>

      {error ? <Card><EmptyState text={error} /></Card> : (
        <div className="kanban">
          {COLUMNS.map((col) => (
            <div className="kanban-col" key={col.key}>
              <h3>{col.label} <span>{grouped[col.key]?.length ?? 0}</span></h3>
              {(grouped[col.key]?.length ?? 0) === 0 && <p className="muted" style={{ fontSize: 12, padding: '6px 2px' }}>No tasks</p>}
              {grouped[col.key]?.map((t) => (
                <div className="task-card" key={t.id}>
                  <div className="between">
                    <strong>{t.title}</strong>
                    <Badge value={t.priority} />
                  </div>
                  {t.caseId && <Link to={`/cases/${t.caseId}`} className="muted mono" style={{ fontSize: 11 }}>{t.caseNumber}</Link>}
                  <div className="meta">
                    <span>{t.assignedLawyerName}</span>
                    <span style={{ color: t.overdue ? '#bb3a3a' : undefined }}>{dateTime(t.dueDate)}</span>
                  </div>
                  <select className="inline-select" value={t.status} onChange={(e) => setTaskStatus(t.id, e.target.value)}>
                    {COLUMNS.map((c) => <option key={c.key} value={c.key}>{c.label}</option>)}
                    <option value="CANCELLED">Cancelled</option>
                  </select>
                </div>
              ))}
            </div>
          ))}
        </div>
      )}

      <Modal open={open} title="New task" onClose={() => setOpen(false)}
        footer={<><Button variant="ghost" onClick={() => setOpen(false)}>Cancel</Button><Button variant="gold" onClick={create} loading={saving}>Create task</Button></>}>
        <form className="stack" onSubmit={create}>
          <Field label="Title"><Input value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} required /></Field>
          <Field label="Description"><Textarea value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></Field>
          <Field label="Matter (optional)"><Select value={form.caseId} onChange={(e) => setForm({ ...form, caseId: e.target.value })}><option value="">General task</option>{cases.map((c) => <option key={c.id} value={c.id}>{c.caseNumber} — {c.title}</option>)}</Select></Field>
          <Field label="Assign to"><Select value={form.assignedLawyerId} onChange={(e) => setForm({ ...form, assignedLawyerId: e.target.value })} required><option value="">Select lawyer…</option>{lawyers.map((l) => <option key={l.id} value={l.id}>{l.fullName}</option>)}</Select></Field>
          <Field label="Due date & time"><Input type="datetime-local" value={form.dueDate} onChange={(e) => setForm({ ...form, dueDate: e.target.value })} required /></Field>
          <Field label="Priority"><Select value={form.priority} onChange={(e) => setForm({ ...form, priority: e.target.value })}>{PRIORITIES.map((p) => <option key={p} value={p}>{label(p)}</option>)}</Select></Field>
        </form>
      </Modal>
    </>
  )
}
