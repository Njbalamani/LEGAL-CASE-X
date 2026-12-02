import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Plus, Gavel, CalendarClock } from 'lucide-react'
import { api, apiError, dateTime, label } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { useToast } from '../components/Toast'
import type { CourtRow, HearingRow, PageResponse } from '../api/types'
import { Badge, Button, Card, EmptyState, Field, Input, Modal, PageHeader, Pagination, Select, Spinner, Table, Textarea } from '../components/ui'

interface CaseOption { id: number; caseNumber: string; title: string; status: string; clientName: string }

const HEARING_STATUSES = ['SCHEDULED', 'COMPLETED', 'ADJOURNED', 'CANCELLED']

export default function Hearings() {
  const { hasRole } = useAuth()
  const toast = useToast()
  const staff = hasRole('SUPER_ADMIN', 'FIRM_ADMIN', 'ADVOCATE', 'LEGAL_ASSISTANT')
  const [data, setData] = useState<PageResponse<HearingRow> | null>(null)
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [open, setOpen] = useState(false)
  const [outcomeFor, setOutcomeFor] = useState<HearingRow | null>(null)
  const [saving, setSaving] = useState(false)
  const [cases, setCases] = useState<CaseOption[]>([])
  const [courts, setCourts] = useState<CourtRow[]>([])
  const [form, setForm] = useState({ caseId: '', courtId: '', hearingDate: '', purpose: '', notes: '' })
  const [outcome, setOutcome] = useState({ status: 'COMPLETED', outcome: '', nextHearingDate: '', notes: '' })

  const load = useCallback(() => {
    setLoading(true)
    const q = new URLSearchParams({ page: String(page), size: '12' })
    if (status) q.set('status', status)
    api.get<PageResponse<HearingRow>>(`/hearings?${q}`)
      .then((r) => { setData(r.data); setError('') })
      .catch((e) => setError(apiError(e)))
      .finally(() => setLoading(false))
  }, [page, status])

  useEffect(() => { load() }, [load])
  useEffect(() => {
    if (!staff) return
    Promise.all([api.get<CaseOption[]>('/cases/options'), api.get<CourtRow[]>('/courts/active')])
      .then(([c, ct]) => { setCases(c.data); setCourts(ct.data) }).catch(() => undefined)
  }, [staff])

  const create = async (e: React.FormEvent) => {
    e.preventDefault(); setSaving(true)
    try {
      await api.post('/hearings', { caseId: Number(form.caseId), courtId: form.courtId ? Number(form.courtId) : undefined, hearingDate: form.hearingDate, purpose: form.purpose, notes: form.notes || undefined })
      toast.push('Hearing scheduled', 'success'); setOpen(false); setForm({ caseId: '', courtId: '', hearingDate: '', purpose: '', notes: '' }); load()
    } catch (err) { toast.push(apiError(err), 'error') } finally { setSaving(false) }
  }

  const saveOutcome = async (e: React.FormEvent) => {
    e.preventDefault(); if (!outcomeFor) return; setSaving(true)
    try {
      await api.patch(`/hearings/${outcomeFor.id}/outcome`, {
        status: outcome.status, outcome: outcome.outcome || undefined,
        nextHearingDate: outcome.nextHearingDate || undefined, notes: outcome.notes || undefined
      })
      toast.push('Hearing outcome recorded', 'success'); setOutcomeFor(null); setOutcome({ status: 'COMPLETED', outcome: '', nextHearingDate: '', notes: '' }); load()
    } catch (err) { toast.push(apiError(err), 'error') } finally { setSaving(false) }
  }

  const rows = data?.content ?? []

  return (
    <>
      <PageHeader title="Hearings" subtitle="Court calendar, outcomes and next steps."
        actions={staff ? <Button variant="gold" onClick={() => setOpen(true)}><Plus size={16} /> Schedule hearing</Button> : undefined} />

      <Card>
        <div className="filters">
          <Select value={status} onChange={(e) => { setStatus(e.target.value); setPage(0) }}>
            <option value="">All statuses</option>
            {HEARING_STATUSES.map((s) => <option key={s} value={s}>{label(s)}</option>)}
          </Select>
          <div className="grow" />
          <span className="muted">{data?.totalElements ?? 0} hearings</span>
        </div>

        {loading ? <Spinner /> : error ? <EmptyState text={error} /> : rows.length === 0 ? <EmptyState text="No hearings found" /> : (
          <>
            <Table head={['Date & time', 'Matter', 'Court', 'Purpose', 'Lead', 'Status', '']}>
              {rows.map((h) => (
                <tr key={h.id}>
                  <td className="nowrap">{dateTime(h.hearingDate)}<div className="muted">{h.nextHearingDate ? `Next: ${dateTime(h.nextHearingDate)}` : ' '}</div></td>
                  <td><Link to={`/cases/${h.caseId}`} className="cell-title"><strong style={{ color: '#172033' }}>{h.caseNumber}</strong><span>{h.caseTitle}</span></Link></td>
                  <td>{h.courtName ?? '—'}</td>
                  <td>{h.purpose}</td>
                  <td>{h.lawyerName ?? '—'}</td>
                  <td><Badge value={h.status} /></td>
                  <td>{staff && h.status === 'SCHEDULED' && <Button variant="ghost" className="btn-sm" onClick={() => setOutcomeFor(h)}><CalendarClock size={14} /> Outcome</Button>}</td>
                </tr>
              ))}
            </Table>
            {data && <Pagination page={data} onPage={setPage} />}
          </>
        )}
      </Card>

      <Modal open={open} title="Schedule hearing" onClose={() => setOpen(false)}
        footer={<><Button variant="ghost" onClick={() => setOpen(false)}>Cancel</Button><Button variant="gold" onClick={create} loading={saving}><Gavel size={15} /> Schedule</Button></>}>
        <form className="stack" onSubmit={create}>
          <Field label="Matter"><Select value={form.caseId} onChange={(e) => setForm({ ...form, caseId: e.target.value })} required><option value="">Select matter…</option>{cases.map((c) => <option key={c.id} value={c.id}>{c.caseNumber} — {c.title}</option>)}</Select></Field>
          <Field label="Court"><Select value={form.courtId} onChange={(e) => setForm({ ...form, courtId: e.target.value })}><option value="">Use matter court</option>{courts.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</Select></Field>
          <Field label="Date & time"><Input type="datetime-local" value={form.hearingDate} onChange={(e) => setForm({ ...form, hearingDate: e.target.value })} required /></Field>
          <Field label="Purpose"><Input value={form.purpose} onChange={(e) => setForm({ ...form, purpose: e.target.value })} required /></Field>
          <Field label="Notes"><Textarea value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} /></Field>
        </form>
      </Modal>

      <Modal open={!!outcomeFor} title={`Record outcome · ${outcomeFor?.caseNumber ?? ''}`} onClose={() => setOutcomeFor(null)}
        footer={<><Button variant="ghost" onClick={() => setOutcomeFor(null)}>Cancel</Button><Button variant="gold" onClick={saveOutcome} loading={saving}>Save outcome</Button></>}>
        <form className="stack" onSubmit={saveOutcome}>
          <Field label="Outcome status"><Select value={outcome.status} onChange={(e) => setOutcome({ ...outcome, status: e.target.value })}>{['COMPLETED', 'ADJOURNED', 'CANCELLED'].map((s) => <option key={s} value={s}>{label(s)}</option>)}</Select></Field>
          <Field label="Outcome summary"><Textarea value={outcome.outcome} onChange={(e) => setOutcome({ ...outcome, outcome: e.target.value })} /></Field>
          <Field label="Next hearing (optional)"><Input type="datetime-local" value={outcome.nextHearingDate} onChange={(e) => setOutcome({ ...outcome, nextHearingDate: e.target.value })} /></Field>
          <Field label="Notes"><Textarea value={outcome.notes} onChange={(e) => setOutcome({ ...outcome, notes: e.target.value })} /></Field>
        </form>
      </Modal>
    </>
  )
}
