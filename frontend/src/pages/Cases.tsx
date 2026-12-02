import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { Plus, Search, Briefcase } from 'lucide-react'
import { api, apiError, date, label } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { useToast } from '../components/Toast'
import type { CaseRow, ClientRow, CourtRow, LawyerRow, PageResponse } from '../api/types'
import { Badge, Button, Card, EmptyState, Field, Input, Modal, PageHeader, Pagination, Select, Spinner, Table, Textarea } from '../components/ui'

export const CATEGORIES = ['CIVIL', 'CRIMINAL', 'CORPORATE', 'FAMILY', 'LABOR', 'PROPERTY', 'TAX', 'INTELLECTUAL_PROPERTY', 'OTHER']
export const CASE_TYPES = ['LITIGATION', 'ARBITRATION', 'ADVISORY', 'TRANSACTIONAL']
export const CASE_STATUSES = ['INTAKE', 'OPEN', 'IN_PROGRESS', 'ON_HOLD', 'HEARING', 'JUDGMENT', 'CLOSED', 'APPEALED']
export const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL']

interface ClientSummary { id: number; clientCode: string; name: string; type: string; email: string }

const blank = {
  title: '', category: 'CIVIL', type: 'LITIGATION', status: 'INTAKE', priority: 'MEDIUM',
  description: '', filingDate: '', clientId: '', leadLawyerId: '', courtId: '',
  opposingPartyName: '', opposingCounsel: '', notes: ''
}

export default function Cases() {
  const { hasRole } = useAuth()
  const toast = useToast()
  const [params, setParams] = useSearchParams()
  const [keyword, setKeyword] = useState(params.get('keyword') ?? '')
  const [status, setStatus] = useState('')
  const [category, setCategory] = useState('')
  const [page, setPage] = useState(0)
  const [data, setData] = useState<PageResponse<CaseRow> | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [open, setOpen] = useState(false)
  const [saving, setSaving] = useState(false)
  const [form, setForm] = useState({ ...blank })
  const [clients, setClients] = useState<ClientSummary[]>([])
  const [lawyers, setLawyers] = useState<LawyerRow[]>([])
  const [courts, setCourts] = useState<CourtRow[]>([])

  const canCreate = hasRole('SUPER_ADMIN', 'FIRM_ADMIN', 'ADVOCATE', 'LEGAL_ASSISTANT')

  useEffect(() => {
    const k = params.get('keyword')
    if (k !== null && k !== keyword) setKeyword(k)
  }, [params])

  const load = useCallback(() => {
    setLoading(true)
    const q = new URLSearchParams({ page: String(page), size: '12' })
    if (keyword.trim()) q.set('keyword', keyword.trim())
    if (status) q.set('status', status)
    if (category) q.set('category', category)
    api.get<PageResponse<CaseRow>>(`/cases?${q}`)
      .then((r) => { setData(r.data); setError('') })
      .catch((e) => setError(apiError(e)))
      .finally(() => setLoading(false))
  }, [page, keyword, status, category])

  useEffect(() => { load() }, [load])

  useEffect(() => {
    if (!canCreate) return
    Promise.all([
      api.get<ClientSummary[]>('/clients/summaries'),
      api.get<PageResponse<LawyerRow>>('/lawyers?size=100'),
      api.get<CourtRow[]>('/courts/active')
    ]).then(([c, l, ct]) => { setClients(c.data); setLawyers(l.data.content); setCourts(ct.data) }).catch(() => undefined)
  }, [canCreate])

  const submitSearch = (e: React.FormEvent) => {
    e.preventDefault()
    setPage(0)
    setParams(keyword.trim() ? { keyword: keyword.trim() } : {})
    load()
  }

  const set = (k: string, v: string) => setForm((f) => ({ ...f, [k]: v }))

  const create = async (e: React.FormEvent) => {
    e.preventDefault()
    setSaving(true)
    try {
      const payload: Record<string, unknown> = {
        title: form.title, category: form.category, type: form.type, priority: form.priority,
        status: form.status, description: form.description || undefined,
        clientId: Number(form.clientId),
        leadLawyerId: form.leadLawyerId ? Number(form.leadLawyerId) : undefined,
        courtId: form.courtId ? Number(form.courtId) : undefined,
        opposingPartyName: form.opposingPartyName || undefined,
        opposingCounsel: form.opposingCounsel || undefined,
        notes: form.notes || undefined
      }
      if (form.filingDate) payload.filingDate = form.filingDate
      await api.post('/cases', payload)
      toast.push('Matter created successfully', 'success')
      setOpen(false)
      setForm({ ...blank })
      setPage(0)
      load()
    } catch (err) {
      toast.push(apiError(err), 'error')
    } finally {
      setSaving(false)
    }
  }

  const rows = useMemo(() => data?.content ?? [], [data])

  return (
    <>
      <PageHeader title="Matters" subtitle="Track every engagement from intake to closure."
        actions={canCreate ? <Button variant="gold" onClick={() => setOpen(true)}><Plus size={16} /> New matter</Button> : undefined} />

      <Card>
        <form className="filters" onSubmit={submitSearch}>
          <div className="search-inline grow">
            <Search size={16} />
            <input value={keyword} onChange={(e) => setKeyword(e.target.value)} placeholder="Search by number, title, client, opposing party…" />
          </div>
          <Select value={status} onChange={(e) => { setStatus(e.target.value); setPage(0) }}>
            <option value="">All statuses</option>
            {CASE_STATUSES.map((s) => <option key={s} value={s}>{label(s)}</option>)}
          </Select>
          <Select value={category} onChange={(e) => { setCategory(e.target.value); setPage(0) }}>
            <option value="">All categories</option>
            {CATEGORIES.map((c) => <option key={c} value={c}>{label(c)}</option>)}
          </Select>
          <Button type="submit" variant="primary">Search</Button>
        </form>

        {loading ? <Spinner /> : error ? <EmptyState text={error} /> : rows.length === 0 ? (
          <EmptyState text="No matters match your filters" />
        ) : (
          <>
            <Table head={['Matter', 'Client', 'Category', 'Status', 'Priority', 'Lead', 'Next hearing']}>
              {rows.map((c) => (
                <tr key={c.id}>
                  <td>
                    <Link to={`/cases/${c.id}`} className="cell-title">
                      <strong style={{ color: '#172033' }}>{c.title}</strong>
                      <span className="mono">{c.caseNumber}</span>
                    </Link>
                  </td>
                  <td>{c.clientName}<br /><span className="muted">{c.clientCode}</span></td>
                  <td>{label(c.category)}<br /><span className="muted">{label(c.type)}</span></td>
                  <td><Badge value={c.status} /></td>
                  <td><Badge value={c.priority} /></td>
                  <td>{c.leadLawyerName ?? <span className="muted">Unassigned</span>}</td>
                  <td>{date(c.nextHearingDate)}</td>
                </tr>
              ))}
            </Table>
            {data && <Pagination page={data} onPage={setPage} />}
          </>
        )}
      </Card>

      <Modal open={open} title="Create matter" onClose={() => setOpen(false)} wide
        footer={<><Button variant="ghost" onClick={() => setOpen(false)}>Cancel</Button><Button variant="gold" onClick={create} loading={saving}><Briefcase size={15} /> Create matter</Button></>}>
        <form className="form-grid" onSubmit={create}>
          <div className="span-2"><Field label="Matter title"><Input value={form.title} onChange={(e) => set('title', e.target.value)} required placeholder="e.g. Sharma v. Meridian Logistics — contract dispute" /></Field></div>
          <Field label="Client"><Select value={form.clientId} onChange={(e) => set('clientId', e.target.value)} required>
            <option value="">Select client…</option>
            {clients.map((c) => <option key={c.id} value={c.id}>{c.name} ({c.clientCode})</option>)}
          </Select></Field>
          <Field label="Lead lawyer"><Select value={form.leadLawyerId} onChange={(e) => set('leadLawyerId', e.target.value)}>
            <option value="">Unassigned</option>
            {lawyers.map((l) => <option key={l.id} value={l.id}>{l.fullName}</option>)}
          </Select></Field>
          <Field label="Category"><Select value={form.category} onChange={(e) => set('category', e.target.value)}>{CATEGORIES.map((c) => <option key={c} value={c}>{label(c)}</option>)}</Select></Field>
          <Field label="Type"><Select value={form.type} onChange={(e) => set('type', e.target.value)}>{CASE_TYPES.map((c) => <option key={c} value={c}>{label(c)}</option>)}</Select></Field>
          <Field label="Priority"><Select value={form.priority} onChange={(e) => set('priority', e.target.value)}>{PRIORITIES.map((c) => <option key={c} value={c}>{label(c)}</option>)}</Select></Field>
          <Field label="Status"><Select value={form.status} onChange={(e) => set('status', e.target.value)}>{CASE_STATUSES.map((c) => <option key={c} value={c}>{label(c)}</option>)}</Select></Field>
          <Field label="Court"><Select value={form.courtId} onChange={(e) => set('courtId', e.target.value)}>
            <option value="">Not assigned</option>
            {courts.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </Select></Field>
          <Field label="Filing date"><Input type="date" value={form.filingDate} onChange={(e) => set('filingDate', e.target.value)} /></Field>
          <Field label="Opposing party"><Input value={form.opposingPartyName} onChange={(e) => set('opposingPartyName', e.target.value)} /></Field>
          <Field label="Opposing counsel"><Input value={form.opposingCounsel} onChange={(e) => set('opposingCounsel', e.target.value)} /></Field>
          <div className="span-2"><Field label="Description"><Textarea value={form.description} onChange={(e) => set('description', e.target.value)} /></Field></div>
          <div className="span-2"><Field label="Internal notes"><Textarea value={form.notes} onChange={(e) => set('notes', e.target.value)} /></Field></div>
        </form>
      </Modal>
    </>
  )
}
