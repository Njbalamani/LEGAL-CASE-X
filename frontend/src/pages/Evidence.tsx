import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Plus, Search, Download, FlaskConical } from 'lucide-react'
import { api, apiError, date, dateTime, label } from '../api/client'
import { useToast } from '../components/Toast'
import type { EvidenceRow, PageResponse } from '../api/types'
import { Badge, Button, Card, EmptyState, Field, Input, Modal, PageHeader, Pagination, Select, Spinner, Table, Textarea } from '../components/ui'

interface CaseOption { id: number; caseNumber: string; title: string; status: string; clientName: string }
const CATEGORIES = ['PHYSICAL', 'DIGITAL', 'TESTIMONIAL', 'DOCUMENTARY', 'EXPERT', 'OTHER']
const STATUSES = ['COLLECTED', 'SUBMITTED', 'ADMITTED', 'REJECTED', 'RETURNED']

export default function Evidence() {
  const toast = useToast()
  const [data, setData] = useState<PageResponse<EvidenceRow> | null>(null)
  const [keyword, setKeyword] = useState('')
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [open, setOpen] = useState(false)
  const [saving, setSaving] = useState(false)
  const [cases, setCases] = useState<CaseOption[]>([])
  const [form, setForm] = useState({ caseId: '', category: 'DOCUMENTARY', title: '', description: '', collectedDate: '', location: '', notes: '', file: null as File | null })

  const load = useCallback(() => {
    setLoading(true)
    const q = new URLSearchParams({ page: String(page), size: '12' })
    if (keyword.trim()) q.set('keyword', keyword.trim())
    if (status) q.set('status', status)
    api.get<PageResponse<EvidenceRow>>(`/evidence?${q}`)
      .then((r) => { setData(r.data); setError('') })
      .catch((e) => setError(apiError(e)))
      .finally(() => setLoading(false))
  }, [page, keyword, status])

  useEffect(() => { load() }, [load])
  useEffect(() => { api.get<CaseOption[]>('/cases/options').then((r) => setCases(r.data)).catch(() => undefined) }, [])

  const register = async (e: React.FormEvent) => {
    e.preventDefault(); setSaving(true)
    try {
      const fd = new FormData()
      fd.append('caseId', form.caseId); fd.append('category', form.category); fd.append('title', form.title)
      if (form.description) fd.append('description', form.description)
      if (form.collectedDate) fd.append('collectedDate', form.collectedDate)
      if (form.location) fd.append('location', form.location)
      if (form.notes) fd.append('notes', form.notes)
      if (form.file) fd.append('file', form.file)
      await api.post('/evidence', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
      toast.push('Evidence registered', 'success'); setOpen(false); setForm({ caseId: '', category: 'DOCUMENTARY', title: '', description: '', collectedDate: '', location: '', notes: '', file: null }); setPage(0); load()
    } catch (err) { toast.push(apiError(err), 'error') } finally { setSaving(false) }
  }

  const changeStatus = async (row: EvidenceRow, value: string) => {
    try { await api.patch(`/evidence/${row.id}/status`, { status: value }); toast.push('Evidence status updated', 'success'); load() }
    catch (e) { toast.push(apiError(e), 'error') }
  }

  const download = async (row: EvidenceRow) => {
    try {
      const res = await api.get(`/evidence/${row.id}/download`, { responseType: 'blob' })
      const url = URL.createObjectURL(res.data)
      const a = document.createElement('a'); a.href = url; a.download = row.originalName ?? `${row.evidenceCode}.bin`; a.click(); URL.revokeObjectURL(url)
    } catch (e) { toast.push(apiError(e), 'error') }
  }

  const rows = data?.content ?? []
  return (
    <>
      <PageHeader title="Evidence" subtitle="Chain-of-custody tracking for every exhibit."
        actions={<Button variant="gold" onClick={() => setOpen(true)}><Plus size={16} /> Register evidence</Button>} />

      <Card>
        <div className="filters">
          <div className="search-inline grow">
            <Search size={16} />
            <input value={keyword} onChange={(e) => { setKeyword(e.target.value); setPage(0) }} placeholder="Search evidence by code, title…" />
          </div>
          <Select value={status} onChange={(e) => { setStatus(e.target.value); setPage(0) }}>
            <option value="">All statuses</option>
            {STATUSES.map((s) => <option key={s} value={s}>{label(s)}</option>)}
          </Select>
        </div>

        {loading ? <Spinner /> : error ? <EmptyState text={error} /> : rows.length === 0 ? <EmptyState text="No evidence registered" /> : (
          <>
            <Table head={['Code', 'Evidence', 'Matter', 'Category', 'Status', 'Collected', '']}>
              {rows.map((e) => (
                <tr key={e.id}>
                  <td className="mono">{e.evidenceCode}</td>
                  <td><div className="cell-title"><strong>{e.title}</strong><span>{e.description ?? '—'}</span></div></td>
                  <td><Link to={`/cases/${e.caseId}`}>{e.caseNumber}</Link><div className="muted">{e.caseTitle}</div></td>
                  <td><Badge value={e.category} tone="purple" /></td>
                  <td><Select value={e.status} onChange={(ev) => changeStatus(e, ev.target.value)} style={{ width: 130 }}>{STATUSES.map((s) => <option key={s} value={s}>{label(s)}</option>)}</Select></td>
                  <td>{date(e.collectedDate)}<div className="muted">{dateTime(e.createdAt)}</div></td>
                  <td>{e.originalName && <Button variant="ghost" className="btn-sm" onClick={() => download(e)}><Download size={14} /></Button>}</td>
                </tr>
              ))}
            </Table>
            {data && <Pagination page={data} onPage={setPage} />}
          </>
        )}
      </Card>

      <Modal open={open} title="Register evidence" onClose={() => setOpen(false)} wide
        footer={<><Button variant="ghost" onClick={() => setOpen(false)}>Cancel</Button><Button variant="gold" onClick={register} loading={saving}><FlaskConical size={15} /> Register</Button></>}>
        <form className="form-grid" onSubmit={register}>
          <div className="span-2"><Field label="Matter"><Select value={form.caseId} onChange={(e) => setForm({ ...form, caseId: e.target.value })} required><option value="">Select matter…</option>{cases.map((c) => <option key={c.id} value={c.id}>{c.caseNumber} — {c.title}</option>)}</Select></Field></div>
          <Field label="Title"><Input value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} required /></Field>
          <Field label="Category"><Select value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })}>{CATEGORIES.map((c) => <option key={c} value={c}>{label(c)}</option>)}</Select></Field>
          <Field label="Collected date"><Input type="date" value={form.collectedDate} onChange={(e) => setForm({ ...form, collectedDate: e.target.value })} /></Field>
          <Field label="Location"><Input value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })} /></Field>
          <div className="span-2"><Field label="Description"><Textarea value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></Field></div>
          <div className="span-2"><Field label="File (optional)"><Input type="file" onChange={(e) => setForm({ ...form, file: e.target.files?.[0] ?? null })} /></Field></div>
        </form>
      </Modal>
    </>
  )
}
