import { useCallback, useEffect, useState } from 'react'
import { Plus, Search, Scale, Mail, Phone, MapPin } from 'lucide-react'
import { api, apiError, date, label, money } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { useToast } from '../components/Toast'
import type { LawyerRow, PageResponse } from '../api/types'
import { Badge, Button, Card, EmptyState, Field, Input, Modal, PageHeader, Pagination, Select, Spinner, Textarea } from '../components/ui'

const AVAILABILITY = ['AVAILABLE', 'BUSY', 'ON_LEAVE', 'UNAVAILABLE']
const blank = {
  fullName: '', email: '', password: '', phone: '', barNumber: '', specializations: '',
  yearsExperience: '0', hourlyRate: '0', bio: '', availability: 'AVAILABLE',
  maxActiveCases: '25', officeLocation: ''
}

export default function Lawyers() {
  const { hasRole } = useAuth()
  const toast = useToast()
  const [rows, setRows] = useState<LawyerRow[]>([])
  const [data, setData] = useState<PageResponse<LawyerRow> | null>(null)
  const [keyword, setKeyword] = useState('')
  const [availability, setAvailability] = useState('')
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [open, setOpen] = useState(false)
  const [saving, setSaving] = useState(false)
  const [form, setForm] = useState({ ...blank })

  const isAdmin = hasRole('SUPER_ADMIN', 'FIRM_ADMIN')

  const load = useCallback(() => {
    setLoading(true)
    const q = new URLSearchParams({ page: String(page), size: '12' })
    if (keyword.trim()) q.set('keyword', keyword.trim())
    if (availability) q.set('availability', availability)
    api.get<PageResponse<LawyerRow>>(`/lawyers?${q}`)
      .then((r) => { setData(r.data); setRows(r.data.content); setError('') })
      .catch((e) => setError(apiError(e)))
      .finally(() => setLoading(false))
  }, [page, keyword, availability])

  useEffect(() => { load() }, [load])

  const set = (k: string, v: string) => setForm((f) => ({ ...f, [k]: v }))

  const create = async (e: React.FormEvent) => {
    e.preventDefault(); setSaving(true)
    try {
      await api.post('/lawyers', {
        fullName: form.fullName, email: form.email, password: form.password, phone: form.phone || undefined,
        barNumber: form.barNumber, specializations: form.specializations.split(',').map((s) => s.trim()).filter(Boolean),
        yearsExperience: Number(form.yearsExperience), hourlyRate: Number(form.hourlyRate),
        bio: form.bio || undefined, availability: form.availability,
        maxActiveCases: Number(form.maxActiveCases), officeLocation: form.officeLocation || undefined, joinedDate: new Date().toISOString().slice(0, 10)
      })
      toast.push('Lawyer added to the team', 'success'); setOpen(false); setForm({ ...blank }); setPage(0); load()
    } catch (err) { toast.push(apiError(err), 'error') } finally { setSaving(false) }
  }

  const changeAvailability = async (lawyerId: number, value: string) => {
    try { await api.patch(`/lawyers/${lawyerId}/availability`, { availability: value }); toast.push('Availability updated', 'success'); load() }
    catch (err) { toast.push(apiError(err), 'error') }
  }

  return (
    <>
      <PageHeader title="Legal team" subtitle="Capacity, specializations and availability at a glance."
        actions={isAdmin ? <Button variant="gold" onClick={() => setOpen(true)}><Plus size={16} /> Add lawyer</Button> : undefined} />

      <Card>
        <div className="filters">
          <div className="search-inline grow">
            <Search size={16} />
            <input value={keyword} onChange={(e) => { setKeyword(e.target.value); setPage(0) }} placeholder="Search lawyers by name, bar number, specialization…" />
          </div>
          <Select value={availability} onChange={(e) => { setAvailability(e.target.value); setPage(0) }}>
            <option value="">All availability</option>
            {AVAILABILITY.map((a) => <option key={a} value={a}>{label(a)}</option>)}
          </Select>
        </div>

        {loading ? <Spinner /> : error ? <EmptyState text={error} /> : rows.length === 0 ? <EmptyState text="No lawyers found" /> : (
          <>
            <div className="card-list">
              {rows.map((l) => (
                <div className="lawyer-card" key={l.id}>
                  <div className="between">
                    <div className="row">
                      <div className="avatar">{l.fullName.split(' ').map((s) => s[0]).slice(0, 2).join('')}</div>
                      <div><strong>{l.fullName}</strong><span>{l.barNumber}</span></div>
                    </div>
                    <Badge value={l.availability} />
                  </div>
                  <div className="specialties">
                    {l.specializations.length === 0 ? <span className="chip plain">General practice</span> : l.specializations.map((s) => <span className="chip" key={s}>{s}</span>)}
                  </div>
                  <div className="row muted" style={{ gap: 14, flexWrap: 'wrap' }}>
                    <span className="row" style={{ gap: 5 }}><Mail size={13} /> {l.email}</span>
                    {l.phone && <span className="row" style={{ gap: 5 }}><Phone size={13} /> {l.phone}</span>}
                  </div>
                  <div>
                    <div className="between" style={{ marginBottom: 5 }}><span className="muted">Capacity · {l.activeCases}/{l.maxActiveCases}</span><strong style={{ fontSize: 12 }}>{l.utilizationPercent}%</strong></div>
                    <div className="progress blue"><i style={{ width: `${l.utilizationPercent}%` }} /></div>
                  </div>
                  <div className="between muted" style={{ fontSize: 12 }}>
                    <span>{l.yearsExperience} yrs · {money(l.hourlyRate)}/hr</span>
                    <span className="row" style={{ gap: 4 }}><MapPin size={12} /> {l.officeLocation ?? '—'}</span>
                  </div>
                  {isAdmin && (
                    <Select value={l.availability} onChange={(e) => changeAvailability(l.id, e.target.value)}>
                      {AVAILABILITY.map((a) => <option key={a} value={a}>{label(a)}</option>)}
                    </Select>
                  )}
                </div>
              ))}
            </div>
            {data && <Pagination page={data} onPage={setPage} />}
          </>
        )}
      </Card>

      <Modal open={open} title="Add lawyer" onClose={() => setOpen(false)} wide
        footer={<><Button variant="ghost" onClick={() => setOpen(false)}>Cancel</Button><Button variant="gold" onClick={create} loading={saving}><Scale size={15} /> Add to team</Button></>}>
        <form className="form-grid" onSubmit={create}>
          <Field label="Full name"><Input value={form.fullName} onChange={(e) => set('fullName', e.target.value)} required /></Field>
          <Field label="Email"><Input type="email" value={form.email} onChange={(e) => set('email', e.target.value)} required /></Field>
          <Field label="Temporary password"><Input type="password" value={form.password} onChange={(e) => set('password', e.target.value)} required minLength={8} /></Field>
          <Field label="Phone"><Input value={form.phone} onChange={(e) => set('phone', e.target.value)} /></Field>
          <Field label="Bar number"><Input value={form.barNumber} onChange={(e) => set('barNumber', e.target.value)} required /></Field>
          <Field label="Specializations" hint="Comma separated"><Input value={form.specializations} onChange={(e) => set('specializations', e.target.value)} placeholder="Corporate, Tax" /></Field>
          <Field label="Years of experience"><Input type="number" min={0} value={form.yearsExperience} onChange={(e) => set('yearsExperience', e.target.value)} /></Field>
          <Field label="Hourly rate (INR)"><Input type="number" min={0} value={form.hourlyRate} onChange={(e) => set('hourlyRate', e.target.value)} /></Field>
          <Field label="Max active matters"><Input type="number" min={1} value={form.maxActiveCases} onChange={(e) => set('maxActiveCases', e.target.value)} /></Field>
          <Field label="Office location"><Input value={form.officeLocation} onChange={(e) => set('officeLocation', e.target.value)} /></Field>
          <div className="span-2"><Field label="Profile"><Textarea value={form.bio} onChange={(e) => set('bio', e.target.value)} /></Field></div>
        </form>
      </Modal>
    </>
  )
}
