import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Upload, Search, Download, Trash2, FileText } from 'lucide-react'
import { api, apiError, dateTime, label } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { useToast } from '../components/Toast'
import type { DocumentRow, PageResponse } from '../api/types'
import { Badge, Button, Card, EmptyState, Field, Input, Modal, PageHeader, Pagination, Select, Spinner, Table, Textarea } from '../components/ui'

interface CaseOption { id: number; caseNumber: string; title: string; status: string; clientName: string }
const CATEGORIES = ['PLEADING', 'CONTRACT', 'COURT_ORDER', 'EVIDENCE', 'CORRESPONDENCE', 'INVOICE', 'OTHER']
const ACCESS = ['FIRM', 'CASE_TEAM', 'PRIVATE']

function size(bytes: number) {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

export default function Documents() {
  const { hasRole } = useAuth()
  const toast = useToast()
  const staff = hasRole('SUPER_ADMIN', 'FIRM_ADMIN', 'ADVOCATE', 'LEGAL_ASSISTANT')
  const [data, setData] = useState<PageResponse<DocumentRow> | null>(null)
  const [keyword, setKeyword] = useState('')
  const [category, setCategory] = useState('')
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [open, setOpen] = useState(false)
  const [saving, setSaving] = useState(false)
  const [cases, setCases] = useState<CaseOption[]>([])
  const [form, setForm] = useState({ file: null as File | null, caseId: '', category: 'PLEADING', accessLevel: 'CASE_TEAM', description: '' })

  const load = useCallback(() => {
    setLoading(true)
    const q = new URLSearchParams({ page: String(page), size: '12' })
    if (keyword.trim()) q.set('keyword', keyword.trim())
    if (category) q.set('category', category)
    api.get<PageResponse<DocumentRow>>(`/documents?${q}`)
      .then((r) => { setData(r.data); setError('') })
      .catch((e) => setError(apiError(e)))
      .finally(() => setLoading(false))
  }, [page, keyword, category])

  useEffect(() => { load() }, [load])
  useEffect(() => {
    if (!staff) return
    api.get<CaseOption[]>('/cases/options').then((r) => setCases(r.data)).catch(() => undefined)
  }, [staff])

  const upload = async (e: React.FormEvent) => {
    e.preventDefault(); setSaving(true)
    try {
      if (!form.file) throw new Error('Choose a file to upload')
      const fd = new FormData()
      fd.append('file', form.file)
      if (form.caseId) fd.append('caseId', form.caseId)
      fd.append('category', form.category)
      fd.append('accessLevel', form.accessLevel)
      if (form.description) fd.append('description', form.description)
      await api.post('/documents', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
      toast.push('Document uploaded', 'success'); setOpen(false); setForm({ file: null, caseId: '', category: 'PLEADING', accessLevel: 'CASE_TEAM', description: '' }); setPage(0); load()
    } catch (err) { toast.push(apiError(err), 'error') } finally { setSaving(false) }
  }

  const download = async (doc: DocumentRow) => {
    try {
      const res = await api.get(`/documents/${doc.id}/download`, { responseType: 'blob' })
      const url = URL.createObjectURL(res.data)
      const a = document.createElement('a'); a.href = url; a.download = doc.originalName; a.click(); URL.revokeObjectURL(url)
    } catch (e) { toast.push(apiError(e), 'error') }
  }

  const remove = async (doc: DocumentRow) => {
    if (!window.confirm(`Delete "${doc.originalName}"?`)) return
    try { await api.delete(`/documents/${doc.id}`); toast.push('Document deleted', 'success'); load() }
    catch (e) { toast.push(apiError(e), 'error') }
  }

  const rows = data?.content ?? []
  return (
    <>
      <PageHeader title="Documents" subtitle="Secure matter files with versioning and access control."
        actions={staff ? <Button variant="gold" onClick={() => setOpen(true)}><Upload size={16} /> Upload document</Button> : undefined} />

      <Card>
        <div className="filters">
          <div className="search-inline grow">
            <Search size={16} />
            <input value={keyword} onChange={(e) => { setKeyword(e.target.value); setPage(0) }} placeholder="Search documents by name or description…" />
          </div>
          <Select value={category} onChange={(e) => { setCategory(e.target.value); setPage(0) }}>
            <option value="">All categories</option>
            {CATEGORIES.map((c) => <option key={c} value={c}>{label(c)}</option>)}
          </Select>
        </div>

        {loading ? <Spinner /> : error ? <EmptyState text={error} /> : rows.length === 0 ? <EmptyState text="No documents found" /> : (
          <>
            <Table head={['Document', 'Matter', 'Category', 'Access', 'Uploaded', 'Size', '']}>
              {rows.map((d) => (
                <tr key={d.id}>
                  <td><div className="row"><FileText size={16} color="#c8a24a" /><div className="cell-title"><strong>{d.originalName}</strong><span>v{d.version}{d.description ? ` · ${d.description}` : ''}</span></div></div></td>
                  <td>{d.caseId ? <Link to={`/cases/${d.caseId}`}>{d.caseNumber}</Link> : <span className="muted">General</span>}</td>
                  <td><Badge value={d.category} tone="blue" /></td>
                  <td><Badge value={d.accessLevel} tone="grey" /></td>
                  <td>{dateTime(d.createdAt)}<div className="muted">{d.uploadedByName}</div></td>
                  <td className="nowrap">{size(d.sizeBytes)}</td>
                  <td>
                    <div className="row">
                      <Button variant="ghost" className="btn-sm" onClick={() => download(d)} title="Download"><Download size={14} /></Button>
                      {staff && <Button variant="ghost" className="btn-sm" onClick={() => remove(d)} title="Delete"><Trash2 size={14} /></Button>}
                    </div>
                  </td>
                </tr>
              ))}
            </Table>
            {data && <Pagination page={data} onPage={setPage} />}
          </>
        )}
      </Card>

      <Modal open={open} title="Upload document" onClose={() => setOpen(false)}
        footer={<><Button variant="ghost" onClick={() => setOpen(false)}>Cancel</Button><Button variant="gold" onClick={upload} loading={saving}><Upload size={15} /> Upload</Button></>}>
        <form className="stack" onSubmit={upload}>
          <Field label="File"><Input type="file" onChange={(e) => setForm({ ...form, file: e.target.files?.[0] ?? null })} required /></Field>
          <Field label="Link to matter (optional)"><Select value={form.caseId} onChange={(e) => setForm({ ...form, caseId: e.target.value })}><option value="">General / unlinked</option>{cases.map((c) => <option key={c.id} value={c.id}>{c.caseNumber} — {c.title}</option>)}</Select></Field>
          <Field label="Category"><Select value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })}>{CATEGORIES.map((c) => <option key={c} value={c}>{label(c)}</option>)}</Select></Field>
          <Field label="Access level"><Select value={form.accessLevel} onChange={(e) => setForm({ ...form, accessLevel: e.target.value })}>{ACCESS.map((c) => <option key={c} value={c}>{label(c)}</option>)}</Select></Field>
          <Field label="Description"><Textarea value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></Field>
        </form>
      </Modal>
    </>
  )
}
