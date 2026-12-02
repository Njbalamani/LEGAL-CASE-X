import { useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, Download, Plus, Upload, UserCheck, Clock } from 'lucide-react'
import { api, apiError, date, dateTime, label, money } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { useToast } from '../components/Toast'
import type { CaseRow, DocumentRow, EvidenceRow, HearingRow, LawyerRow, PageResponse, TaskRow, TimelineRow } from '../api/types'
import { Badge, Button, Card, EmptyState, Field, Input, Modal, Select, Spinner, Table, Tabs, Textarea } from '../components/ui'
import { CASE_STATUSES } from './Cases'

const DOC_CATEGORIES = ['PLEADING', 'CONTRACT', 'COURT_ORDER', 'EVIDENCE', 'CORRESPONDENCE', 'INVOICE', 'OTHER']
const EVIDENCE_CATEGORIES = ['PHYSICAL', 'DIGITAL', 'TESTIMONIAL', 'DOCUMENTARY', 'EXPERT', 'OTHER']
const TASK_PRIORITIES = ['LOW', 'MEDIUM', 'HIGH', 'URGENT']
const TASK_STATUSES = ['TODO', 'IN_PROGRESS', 'BLOCKED', 'DONE', 'CANCELLED']

export default function CaseDetail() {
  const { id } = useParams()
  const caseId = Number(id)
  const { hasRole } = useAuth()
  const toast = useToast()
  const staff = hasRole('SUPER_ADMIN', 'FIRM_ADMIN', 'ADVOCATE', 'LEGAL_ASSISTANT')
  const [tab, setTab] = useState('overview')
  const [data, setData] = useState<CaseRow | null>(null)
  const [timeline, setTimeline] = useState<TimelineRow[]>([])
  const [hearings, setHearings] = useState<HearingRow[]>([])
  const [tasks, setTasks] = useState<TaskRow[]>([])
  const [documents, setDocuments] = useState<DocumentRow[]>([])
  const [evidence, setEvidence] = useState<EvidenceRow[]>([])
  const [lawyers, setLawyers] = useState<LawyerRow[]>([])
  const [loading, setLoading] = useState(true)
  const [status, setStatus] = useState('')
  const [assign, setAssign] = useState('')
  const [modal, setModal] = useState<'hearing' | 'task' | 'document' | 'evidence' | null>(null)
  const [saving, setSaving] = useState(false)

  const [hearingForm, setHearingForm] = useState({ hearingDate: '', purpose: '', notes: '' })
  const [taskForm, setTaskForm] = useState({ title: '', description: '', assignedLawyerId: '', dueDate: '', priority: 'MEDIUM' })
  const [docForm, setDocForm] = useState({ category: 'PLEADING', accessLevel: 'CASE_TEAM', description: '', file: null as File | null })
  const [evForm, setEvForm] = useState({ category: 'DOCUMENTARY', title: '', description: '', collectedDate: '', location: '', file: null as File | null })

  const load = useCallback(() => {
    if (!caseId) return
    setLoading(true)
    Promise.all([
      api.get<CaseRow>(`/cases/${caseId}`),
      api.get<PageResponse<TimelineRow>>(`/cases/${caseId}/timeline?size=50`),
      api.get<PageResponse<HearingRow>>(`/hearings?caseId=${caseId}&size=50`),
      api.get<PageResponse<TaskRow>>(`/tasks?caseId=${caseId}&size=50`).catch(() => null),
      api.get<PageResponse<DocumentRow>>(`/documents?caseId=${caseId}&size=50`),
      api.get<PageResponse<EvidenceRow>>(`/evidence?caseId=${caseId}&size=50`).catch(() => null)
    ]).then(([c, t, h, tk, d, e]) => {
      setData(c.data)
      setStatus(c.data.status)
      setAssign(c.data.leadLawyerId ? String(c.data.leadLawyerId) : '')
      setTimeline(t.data.content)
      setHearings(h.data.content)
      setTasks(tk?.data.content ?? [])
      setDocuments(d.data.content)
      setEvidence(e?.data.content ?? [])
    }).catch((err) => toast.push(apiError(err), 'error')).finally(() => setLoading(false))
  }, [caseId, toast])

  useEffect(() => { load() }, [load])

  useEffect(() => {
    if (!staff) return
    api.get<PageResponse<LawyerRow>>('/lawyers?size=100').then((r) => setLawyers(r.data.content)).catch(() => undefined)
  }, [staff])

  const changeStatus = async () => {
    try {
      await api.patch(`/cases/${caseId}/status`, { status })
      toast.push('Status updated', 'success'); load()
    } catch (e) { toast.push(apiError(e), 'error') }
  }

  const assignLawyer = async () => {
    try {
      await api.patch(`/cases/${caseId}/assign`, { lawyerId: assign ? Number(assign) : null })
      toast.push('Lead lawyer updated', 'success'); load()
    } catch (e) { toast.push(apiError(e), 'error') }
  }

  const addHearing = async (ev: React.FormEvent) => {
    ev.preventDefault(); setSaving(true)
    try {
      await api.post('/hearings', { caseId, hearingDate: hearingForm.hearingDate, purpose: hearingForm.purpose, notes: hearingForm.notes || undefined })
      toast.push('Hearing scheduled', 'success'); setModal(null); setHearingForm({ hearingDate: '', purpose: '', notes: '' }); load()
    } catch (e) { toast.push(apiError(e), 'error') } finally { setSaving(false) }
  }

  const addTask = async (ev: React.FormEvent) => {
    ev.preventDefault(); setSaving(true)
    try {
      await api.post('/tasks', {
        title: taskForm.title, description: taskForm.description || undefined, caseId,
        assignedLawyerId: Number(taskForm.assignedLawyerId), dueDate: taskForm.dueDate, priority: taskForm.priority
      })
      toast.push('Task created', 'success'); setModal(null); setTaskForm({ title: '', description: '', assignedLawyerId: '', dueDate: '', priority: 'MEDIUM' }); load()
    } catch (e) { toast.push(apiError(e), 'error') } finally { setSaving(false) }
  }

  const changeTaskStatus = async (taskId: number, value: string) => {
    try { await api.patch(`/tasks/${taskId}/status`, { status: value }); toast.push('Task updated', 'success'); load() }
    catch (e) { toast.push(apiError(e), 'error') }
  }

  const uploadDoc = async (ev: React.FormEvent) => {
    ev.preventDefault(); setSaving(true)
    try {
      const fd = new FormData()
      if (!docForm.file) throw new Error('Choose a file')
      fd.append('file', docForm.file)
      fd.append('caseId', String(caseId))
      fd.append('category', docForm.category)
      fd.append('accessLevel', docForm.accessLevel)
      if (docForm.description) fd.append('description', docForm.description)
      await api.post('/documents', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
      toast.push('Document uploaded', 'success'); setModal(null); setDocForm({ category: 'PLEADING', accessLevel: 'CASE_TEAM', description: '', file: null }); load()
    } catch (e) { toast.push(apiError(e), 'error') } finally { setSaving(false) }
  }

  const registerEvidence = async (ev: React.FormEvent) => {
    ev.preventDefault(); setSaving(true)
    try {
      const fd = new FormData()
      fd.append('caseId', String(caseId))
      fd.append('category', evForm.category)
      fd.append('title', evForm.title)
      if (evForm.description) fd.append('description', evForm.description)
      if (evForm.collectedDate) fd.append('collectedDate', evForm.collectedDate)
      if (evForm.location) fd.append('location', evForm.location)
      if (evForm.file) fd.append('file', evForm.file)
      await api.post('/evidence', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
      toast.push('Evidence registered', 'success'); setModal(null); setEvForm({ category: 'DOCUMENTARY', title: '', description: '', collectedDate: '', location: '', file: null }); load()
    } catch (e) { toast.push(apiError(e), 'error') } finally { setSaving(false) }
  }

  const download = async (kind: 'documents' | 'evidence', docId: number, name: string) => {
    try {
      const res = await api.get(`/${kind}/${docId}/download`, { responseType: 'blob' })
      const url = URL.createObjectURL(res.data)
      const a = document.createElement('a'); a.href = url; a.download = name; a.click(); URL.revokeObjectURL(url)
    } catch (e) { toast.push(apiError(e), 'error') }
  }

  if (loading) return <Spinner text="Loading matter…" />
  if (!data) return <Card><EmptyState text="Matter not found" /></Card>

  return (
    <>
      <Link to="/cases" className="row muted" style={{ marginBottom: 12 }}><ArrowLeft size={15} /> Back to matters</Link>
      <div className="detail-hero">
        <div>
          <div className="row wrap" style={{ marginBottom: 8 }}>
            <span className="mono" style={{ color: '#e4c477' }}>{data.caseNumber}</span>
            <Badge value={data.status} /><Badge value={data.priority} />
          </div>
          <h1>{data.title}</h1>
          <p>{data.clientName} · {label(data.category)} · {label(data.type)}</p>
        </div>
        <div className="row wrap">
          {staff && (
            <>
              <Select value={status} onChange={(e) => setStatus(e.target.value)} style={{ width: 150 }}>
                {CASE_STATUSES.map((s) => <option key={s} value={s}>{label(s)}</option>)}
              </Select>
              <Button variant="gold" onClick={changeStatus}>Update status</Button>
            </>
          )}
        </div>
      </div>

      <div className="grid grid-4" style={{ marginBottom: 18 }}>
        <Card><div className="muted">Lead lawyer</div><div className="between mt"><strong>{data.leadLawyerName ?? 'Unassigned'}</strong><UserCheck size={18} /></div>
          {staff && <div className="row mt"><Select value={assign} onChange={(e) => setAssign(e.target.value)}><option value="">Unassigned</option>{lawyers.map((l) => <option key={l.id} value={l.id}>{l.fullName}</option>)}</Select><Button variant="ghost" className="btn-sm" onClick={assignLawyer}>Save</Button></div>}
        </Card>
        <Card><div className="muted">Court</div><div className="mt"><strong>{data.courtName ?? 'Not assigned'}</strong><div className="muted">Filed {date(data.filingDate)}</div></div></Card>
        <Card><div className="muted">Next hearing</div><div className="mt"><strong>{dateTime(data.nextHearingDate)}</strong><div className="muted">{hearings.filter((h) => h.status === 'SCHEDULED').length} scheduled</div></div></Card>
        <Card><div className="muted">Documents / Evidence</div><div className="mt"><strong>{documents.length} / {evidence.length}</strong><div className="muted">{tasks.filter((t) => t.status !== 'DONE').length} open tasks</div></div></Card>
      </div>

      <Card>
        <Tabs active={tab} onChange={setTab} tabs={[
          { key: 'overview', label: 'Overview' }, { key: 'timeline', label: 'Timeline' },
          { key: 'hearings', label: 'Hearings' }, { key: 'tasks', label: 'Tasks' },
          { key: 'documents', label: 'Documents' }, { key: 'evidence', label: 'Evidence' }
        ]} />

        {tab === 'overview' && (
          <div className="grid grid-2">
            <div className="stack">
              <div><div className="muted" style={{ marginBottom: 6 }}>Description</div><p>{data.description || 'No description recorded.'}</p></div>
              <div><div className="muted" style={{ marginBottom: 6 }}>Internal notes</div><p>{data.notes || '—'}</p></div>
            </div>
            <dl className="kv">
              <dt>Client</dt><dd>{data.clientName} ({data.clientCode})</dd>
              <dt>Category</dt><dd>{label(data.category)}</dd>
              <dt>Type</dt><dd>{label(data.type)}</dd>
              <dt>Opposing party</dt><dd>{data.opposingPartyName ?? '—'}</dd>
              <dt>Opposing counsel</dt><dd>{data.opposingCounsel ?? '—'}</dd>
              <dt>Filed</dt><dd>{date(data.filingDate)}</dd>
              <dt>Closed</dt><dd>{date(data.closingDate)}</dd>
              <dt>Created</dt><dd>{date(data.createdAt)}</dd>
            </dl>
          </div>
        )}

        {tab === 'timeline' && (timeline.length === 0 ? <EmptyState text="No timeline entries yet" /> : (
          <div className="list">
            {timeline.map((t) => (
              <div className="list-item" key={t.id}>
                <div className="dot" />
                <div className="grow"><strong>{label(t.action)}</strong><span>{t.description}{t.actorName ? ` · ${t.actorName}` : ''}</span></div>
                <span className="muted">{dateTime(t.occurredAt)}</span>
              </div>
            ))}
          </div>
        ))}

        {tab === 'hearings' && (
          <>
            {staff && <div className="between" style={{ marginBottom: 12 }}><span className="muted">{hearings.length} hearings</span><Button variant="gold" onClick={() => setModal('hearing')}><Plus size={15} /> Schedule hearing</Button></div>}
            {hearings.length === 0 ? <EmptyState text="No hearings scheduled" /> : (
              <Table head={['Date', 'Purpose', 'Court', 'Status', 'Outcome']}>
                {hearings.map((h) => (
                  <tr key={h.id}>
                    <td>{dateTime(h.hearingDate)}</td>
                    <td><strong>{h.purpose}</strong></td>
                    <td>{h.courtName ?? '—'}</td>
                    <td><Badge value={h.status} /></td>
                    <td>{h.outcome ?? '—'}</td>
                  </tr>
                ))}
              </Table>
            )}
          </>
        )}

        {tab === 'tasks' && (
          <>
            {staff && <div className="between" style={{ marginBottom: 12 }}><span className="muted">{tasks.length} tasks</span><Button variant="gold" onClick={() => setModal('task')}><Plus size={15} /> New task</Button></div>}
            {tasks.length === 0 ? <EmptyState text="No tasks linked to this matter" /> : (
              <Table head={['Task', 'Assignee', 'Due', 'Priority', 'Status']}>
                {tasks.map((t) => (
                  <tr key={t.id}>
                    <td><strong>{t.title}</strong></td>
                    <td>{t.assignedLawyerName}</td>
                    <td>{dateTime(t.dueDate)}{t.overdue && <Badge value="overdue" tone="red" />}</td>
                    <td><Badge value={t.priority} /></td>
                    <td>{staff ? <Select value={t.status} onChange={(e) => changeTaskStatus(t.id, e.target.value)} style={{ width: 130 }}>{TASK_STATUSES.map((s) => <option key={s} value={s}>{label(s)}</option>)}</Select> : <Badge value={t.status} />}</td>
                  </tr>
                ))}
              </Table>
            )}
          </>
        )}

        {tab === 'documents' && (
          <>
            {staff && <div className="between" style={{ marginBottom: 12 }}><span className="muted">{documents.length} documents</span><Button variant="gold" onClick={() => setModal('document')}><Upload size={15} /> Upload document</Button></div>}
            {documents.length === 0 ? <EmptyState text="No documents uploaded" /> : (
              <Table head={['Document', 'Category', 'Access', 'Version', 'Uploaded', '']}>
                {documents.map((d) => (
                  <tr key={d.id}>
                    <td><strong>{d.originalName}</strong><div className="muted">{(d.sizeBytes / 1024).toFixed(1)} KB</div></td>
                    <td><Badge value={d.category} tone="blue" /></td>
                    <td><Badge value={d.accessLevel} tone="grey" /></td>
                    <td>v{d.version}</td>
                    <td>{dateTime(d.createdAt)}<div className="muted">{d.uploadedByName}</div></td>
                    <td><Button variant="ghost" className="btn-sm" onClick={() => download('documents', d.id, d.originalName)}><Download size={14} /></Button></td>
                  </tr>
                ))}
              </Table>
            )}
          </>
        )}

        {tab === 'evidence' && (
          <>
            {staff && <div className="between" style={{ marginBottom: 12 }}><span className="muted">{evidence.length} evidence records</span><Button variant="gold" onClick={() => setModal('evidence')}><Plus size={15} /> Register evidence</Button></div>}
            {evidence.length === 0 ? <EmptyState text="No evidence registered" /> : (
              <Table head={['Code', 'Title', 'Category', 'Status', 'Collected', '']}>
                {evidence.map((e) => (
                  <tr key={e.id}>
                    <td className="mono">{e.evidenceCode}</td>
                    <td><strong>{e.title}</strong></td>
                    <td><Badge value={e.category} tone="purple" /></td>
                    <td><Badge value={e.status} /></td>
                    <td>{date(e.collectedDate)}</td>
                    <td>{e.originalName && <Button variant="ghost" className="btn-sm" onClick={() => download('evidence', e.id, e.originalName!)}><Download size={14} /></Button>}</td>
                  </tr>
                ))}
              </Table>
            )}
          </>
        )}
      </Card>

      <Modal open={modal === 'hearing'} title="Schedule hearing" onClose={() => setModal(null)}
        footer={<><Button variant="ghost" onClick={() => setModal(null)}>Cancel</Button><Button variant="gold" onClick={addHearing} loading={saving}><Clock size={15} /> Schedule</Button></>}>
        <form className="stack" onSubmit={addHearing}>
          <Field label="Date & time"><Input type="datetime-local" value={hearingForm.hearingDate} onChange={(e) => setHearingForm({ ...hearingForm, hearingDate: e.target.value })} required /></Field>
          <Field label="Purpose"><Input value={hearingForm.purpose} onChange={(e) => setHearingForm({ ...hearingForm, purpose: e.target.value })} required placeholder="e.g. Arguments on interim application" /></Field>
          <Field label="Notes"><Textarea value={hearingForm.notes} onChange={(e) => setHearingForm({ ...hearingForm, notes: e.target.value })} /></Field>
        </form>
      </Modal>

      <Modal open={modal === 'task'} title="New task" onClose={() => setModal(null)}
        footer={<><Button variant="ghost" onClick={() => setModal(null)}>Cancel</Button><Button variant="gold" onClick={addTask} loading={saving}>Create task</Button></>}>
        <form className="stack" onSubmit={addTask}>
          <Field label="Title"><Input value={taskForm.title} onChange={(e) => setTaskForm({ ...taskForm, title: e.target.value })} required /></Field>
          <Field label="Description"><Textarea value={taskForm.description} onChange={(e) => setTaskForm({ ...taskForm, description: e.target.value })} /></Field>
          <Field label="Assign to"><Select value={taskForm.assignedLawyerId} onChange={(e) => setTaskForm({ ...taskForm, assignedLawyerId: e.target.value })} required><option value="">Select lawyer…</option>{lawyers.map((l) => <option key={l.id} value={l.id}>{l.fullName}</option>)}</Select></Field>
          <Field label="Due date & time"><Input type="datetime-local" value={taskForm.dueDate} onChange={(e) => setTaskForm({ ...taskForm, dueDate: e.target.value })} required /></Field>
          <Field label="Priority"><Select value={taskForm.priority} onChange={(e) => setTaskForm({ ...taskForm, priority: e.target.value })}>{TASK_PRIORITIES.map((p) => <option key={p} value={p}>{label(p)}</option>)}</Select></Field>
        </form>
      </Modal>

      <Modal open={modal === 'document'} title="Upload document" onClose={() => setModal(null)}
        footer={<><Button variant="ghost" onClick={() => setModal(null)}>Cancel</Button><Button variant="gold" onClick={uploadDoc} loading={saving}><Upload size={15} /> Upload</Button></>}>
        <form className="stack" onSubmit={uploadDoc}>
          <Field label="File"><Input type="file" onChange={(e) => setDocForm({ ...docForm, file: e.target.files?.[0] ?? null })} required /></Field>
          <Field label="Category"><Select value={docForm.category} onChange={(e) => setDocForm({ ...docForm, category: e.target.value })}>{DOC_CATEGORIES.map((c) => <option key={c} value={c}>{label(c)}</option>)}</Select></Field>
          <Field label="Access level"><Select value={docForm.accessLevel} onChange={(e) => setDocForm({ ...docForm, accessLevel: e.target.value })}>{['FIRM', 'CASE_TEAM', 'PRIVATE'].map((c) => <option key={c} value={c}>{label(c)}</option>)}</Select></Field>
          <Field label="Description"><Textarea value={docForm.description} onChange={(e) => setDocForm({ ...docForm, description: e.target.value })} /></Field>
        </form>
      </Modal>

      <Modal open={modal === 'evidence'} title="Register evidence" onClose={() => setModal(null)}
        footer={<><Button variant="ghost" onClick={() => setModal(null)}>Cancel</Button><Button variant="gold" onClick={registerEvidence} loading={saving}>Register</Button></>}>
        <form className="stack" onSubmit={registerEvidence}>
          <Field label="Title"><Input value={evForm.title} onChange={(e) => setEvForm({ ...evForm, title: e.target.value })} required /></Field>
          <Field label="Category"><Select value={evForm.category} onChange={(e) => setEvForm({ ...evForm, category: e.target.value })}>{EVIDENCE_CATEGORIES.map((c) => <option key={c} value={c}>{label(c)}</option>)}</Select></Field>
          <Field label="Description"><Textarea value={evForm.description} onChange={(e) => setEvForm({ ...evForm, description: e.target.value })} /></Field>
          <Field label="Collected date"><Input type="date" value={evForm.collectedDate} onChange={(e) => setEvForm({ ...evForm, collectedDate: e.target.value })} /></Field>
          <Field label="Location"><Input value={evForm.location} onChange={(e) => setEvForm({ ...evForm, location: e.target.value })} /></Field>
          <Field label="File (optional)"><Input type="file" onChange={(e) => setEvForm({ ...evForm, file: e.target.files?.[0] ?? null })} /></Field>
        </form>
      </Modal>
    </>
  )
}
