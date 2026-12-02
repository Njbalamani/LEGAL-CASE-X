import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Plus, Search, UserPlus } from 'lucide-react'
import { api, apiError, date, label } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { useToast } from '../components/Toast'
import type { ClientRow, LawyerRow, PageResponse } from '../api/types'
import { Badge, Button, Card, EmptyState, Field, Input, Modal, PageHeader, Pagination, Select, Spinner, Table, Textarea } from '../components/ui'

const blank = {
  type: 'INDIVIDUAL', name: '', contactPerson: '', email: '', phone: '', city: '', state: '',
  country: 'India', taxId: '', notes: '', status: 'ACTIVE', assignedLawyerId: ''
}

export default function Clients() {
  const { hasRole } = useAuth()
  const toast = useToast()
  const [rows, setRows] = useState<ClientRow[]>([])
  const [data, setData] = useState<PageResponse<ClientRow> | null>(null)
  const [keyword, setKeyword] = useState('')
  const [type, setType] = useState('')
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [open, setOpen] = useState(false)
  const [saving, setSaving] = useState(false)
  const [form, setForm] = useState({ ...blank })
  const [lawyers, setLawyers] = useState<LawyerRow[]>([])

  const canCreate = hasRole('SUPER_ADMIN', 'FIRM_ADMIN', 'ADVOCATE', 'LEGAL_ASSISTANT')

  const load = useCallback(() => {
    setLoading(true)
    const q = new URLSearchParams({ page: String(page), size: '12' })
    if (keyword.trim()) q.set('keyword', keyword.trim())
    if (type) q.set('type', type)
    if (status) q.set('status', status)
    api.get<PageResponse<ClientRow>>(`/clients?${q}`)
      .then((r) => { setData(r.data); setRows(r.data.content); setError('') })
      .catch((e) => setError(apiError(e)))
      .finally(() => setLoading(false))
  }, [page, keyword, type, status])

  useEffect(() => { load() }, [load])
  useEffect(() => {
    if (!canCreate) return
    api.get<PageResponse<LawyerRow>>('/lawyers?size=100').then((r) => setLawyers(r.data.content)).catch(() => undefined)
  }, [canCreate])

  const set = (k: string, v: string) => setForm((f) => ({ ...f, [k]: v }))

  const create = async (e: React.FormEvent) => {
    e.preventDefault(); setSaving(true)
    try {
      await api.post('/clients', {
        type: form.type, name: form.name, contactPerson: form.contactPerson || undefined,
        email: form.email, phone: form.phone || undefined, city: form.city || undefined,
        state: form.state || undefined, country: form.country || undefined,
        taxId: form.taxId || undefined, notes: form.notes || undefined, status: form.status,
        assignedLawyerId: form.assignedLawyerId ? Number(form.assignedLawyerId) : undefined
      })
      toast.push('Client onboarded', 'success'); setOpen(false); setForm({ ...blank }); setPage(0); load()
    } catch (err) { toast.push(apiError(err), 'error') } finally { setSaving(false) }
  }

  return (
    <>
      <PageHeader title="Clients" subtitle="Relationships, contacts and engagement history."
        actions={canCreate ? <Button variant="gold" onClick={() => setOpen(true)}><Plus size={16} /> New client</Button> : undefined} />

      <Card>
        <div className="filters">
          <div className="search-inline grow">
            <Search size={16} />
            <input value={keyword} onChange={(e) => { setKeyword(e.target.value); setPage(0) }} placeholder="Search clients by name, code, email…" />
          </div>
          <Select value={type} onChange={(e) => { setType(e.target.value); setPage(0) }}>
            <option value="">All types</option><option value="INDIVIDUAL">Individual</option><option value="CORPORATE">Corporate</option>
          </Select>
          <Select value={status} onChange={(e) => { setStatus(e.target.value); setPage(0) }}>
            <option value="">All statuses</option><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option><option value="ARCHIVED">Archived</option>
          </Select>
        </div>

        {loading ? <Spinner /> : error ? <EmptyState text={error} /> : rows.length === 0 ? <EmptyState /> : (
          <>
            <Table head={['Client', 'Type', 'Contact', 'Location', 'Matters', 'Assigned', 'Onboarded']}>
              {rows.map((c) => (
                <tr key={c.id}>
                  <td><Link to={`/clients/${c.id}`} className="cell-title"><strong style={{ color: '#172033' }}>{c.name}</strong><span className="mono">{c.clientCode}</span></Link></td>
                  <td><Badge value={c.type} /></td>
                  <td>{c.email}<br /><span className="muted">{c.phone ?? '—'}</span></td>
                  <td>{c.city ? `${c.city}, ${c.state ?? ''}` : '—'}</td>
                  <td><strong>{c.activeCases}</strong> active <span className="muted">/ {c.totalCases}</span></td>
                  <td>{c.assignedLawyerName ?? <span className="muted">—</span>}</td>
                  <td>{date(c.onboardedDate)}</td>
                </tr>
              ))}
            </Table>
            {data && <Pagination page={data} onPage={setPage} />}
          </>
        )}
      </Card>

      <Modal open={open} title="Onboard client" onClose={() => setOpen(false)} wide
        footer={<><Button variant="ghost" onClick={() => setOpen(false)}>Cancel</Button><Button variant="gold" onClick={create} loading={saving}><UserPlus size={15} /> Create client</Button></>}>
        <form className="form-grid" onSubmit={create}>
          <Field label="Client type"><Select value={form.type} onChange={(e) => set('type', e.target.value)}><option value="INDIVIDUAL">Individual</option><option value="CORPORATE">Corporate</option></Select></Field>
          <Field label="Status"><Select value={form.status} onChange={(e) => set('status', e.target.value)}><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></Select></Field>
          <div className="span-2"><Field label="Client name"><Input value={form.name} onChange={(e) => set('name', e.target.value)} required /></Field></div>
          <Field label="Contact person"><Input value={form.contactPerson} onChange={(e) => set('contactPerson', e.target.value)} /></Field>
          <Field label="Email"><Input type="email" value={form.email} onChange={(e) => set('email', e.target.value)} required /></Field>
          <Field label="Phone"><Input value={form.phone} onChange={(e) => set('phone', e.target.value)} /></Field>
          <Field label="Tax ID"><Input value={form.taxId} onChange={(e) => set('taxId', e.target.value)} /></Field>
          <Field label="City"><Input value={form.city} onChange={(e) => set('city', e.target.value)} /></Field>
          <Field label="State"><Input value={form.state} onChange={(e) => set('state', e.target.value)} /></Field>
          <Field label="Country"><Input value={form.country} onChange={(e) => set('country', e.target.value)} /></Field>
          <Field label="Assigned lawyer"><Select value={form.assignedLawyerId} onChange={(e) => set('assignedLawyerId', e.target.value)}><option value="">Unassigned</option>{lawyers.map((l) => <option key={l.id} value={l.id}>{l.fullName}</option>)}</Select></Field>
          <div className="span-2"><Field label="Notes"><Textarea value={form.notes} onChange={(e) => set('notes', e.target.value)} /></Field></div>
        </form>
      </Modal>
    </>
  )
}
