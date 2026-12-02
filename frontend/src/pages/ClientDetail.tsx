import { useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, Plus, Phone, Mail, MapPin, MessageCircle } from 'lucide-react'
import { api, apiError, date, dateTime, label } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { useToast } from '../components/Toast'
import type { CaseRow, ClientRow, CommunicationRow, PageResponse } from '../api/types'
import { Badge, Button, Card, EmptyState, Field, Input, Modal, Select, Spinner, Table, Tabs, Textarea } from '../components/ui'

const CHANNELS = ['EMAIL', 'PHONE', 'MEETING', 'LETTER', 'PORTAL', 'OTHER']

export default function ClientDetail() {
  const { id } = useParams()
  const clientId = Number(id)
  const { hasRole } = useAuth()
  const toast = useToast()
  const staff = hasRole('SUPER_ADMIN', 'FIRM_ADMIN', 'ADVOCATE', 'LEGAL_ASSISTANT')
  const [tab, setTab] = useState('overview')
  const [client, setClient] = useState<ClientRow | null>(null)
  const [comm, setComm] = useState<CommunicationRow[]>([])
  const [cases, setCases] = useState<CaseRow[]>([])
  const [loading, setLoading] = useState(true)
  const [open, setOpen] = useState(false)
  const [saving, setSaving] = useState(false)
  const [form, setForm] = useState({ channel: 'EMAIL', subject: '', summary: '' })

  const load = useCallback(() => {
    setLoading(true)
    Promise.all([
      api.get<ClientRow>(`/clients/${clientId}`),
      api.get<PageResponse<CommunicationRow>>(`/clients/${clientId}/communications?size=50`),
      api.get<PageResponse<CaseRow>>(`/cases?clientId=${clientId}&size=50`)
    ]).then(([c, cm, cs]) => { setClient(c.data); setComm(cm.data.content); setCases(cs.data.content) })
      .catch((e) => toast.push(apiError(e), 'error'))
      .finally(() => setLoading(false))
  }, [clientId, toast])

  useEffect(() => { load() }, [load])

  const addComm = async (e: React.FormEvent) => {
    e.preventDefault(); setSaving(true)
    try {
      await api.post(`/clients/${clientId}/communications`, { channel: form.channel, subject: form.subject, summary: form.summary || undefined })
      toast.push('Communication logged', 'success'); setOpen(false); setForm({ channel: 'EMAIL', subject: '', summary: '' }); load()
    } catch (err) { toast.push(apiError(err), 'error') } finally { setSaving(false) }
  }

  if (loading) return <Spinner text="Loading client…" />
  if (!client) return <Card><EmptyState text="Client not found" /></Card>

  return (
    <>
      <Link to="/clients" className="row muted" style={{ marginBottom: 12 }}><ArrowLeft size={15} /> Back to clients</Link>
      <div className="detail-hero">
        <div>
          <div className="row wrap" style={{ marginBottom: 8 }}><span className="mono" style={{ color: '#e4c477' }}>{client.clientCode}</span><Badge value={client.type} /><Badge value={client.status} /></div>
          <h1>{client.name}</h1>
          <p>{client.contactPerson ? `${client.contactPerson} · ` : ''}{client.totalCases} matters · onboarded {date(client.onboardedDate)}</p>
        </div>
        {staff && <Button variant="gold" onClick={() => setOpen(true)}><Plus size={15} /> Log communication</Button>}
      </div>

      <div className="grid grid-3" style={{ marginBottom: 18 }}>
        <Card><div className="row"><Mail size={17} color="#2563a8" /><div><div className="muted">Email</div><strong>{client.email}</strong></div></div></Card>
        <Card><div className="row"><Phone size={17} color="#1f8a5b" /><div><div className="muted">Phone</div><strong>{client.phone ?? '—'}</strong></div></div></Card>
        <Card><div className="row"><MapPin size={17} color="#a9741b" /><div><div className="muted">Location</div><strong>{[client.city, client.state, client.country].filter(Boolean).join(', ') || '—'}</strong></div></div></Card>
      </div>

      <Card>
        <Tabs active={tab} onChange={setTab} tabs={[{ key: 'overview', label: 'Overview' }, { key: 'matters', label: `Matters (${cases.length})` }, { key: 'communications', label: `Communications (${comm.length})` }]} />

        {tab === 'overview' && (
          <dl className="kv">
            <dt>Client type</dt><dd>{label(client.type)}</dd>
            <dt>Contact person</dt><dd>{client.contactPerson ?? '—'}</dd>
            <dt>Alternate phone</dt><dd>{client.alternatePhone ?? '—'}</dd>
            <dt>Address</dt><dd>{[client.addressLine1, client.city, client.state, client.postalCode, client.country].filter(Boolean).join(', ') || '—'}</dd>
            <dt>Tax ID</dt><dd>{client.taxId ?? '—'}</dd>
            <dt>Assigned lawyer</dt><dd>{client.assignedLawyerName ?? 'Unassigned'}</dd>
            <dt>Active matters</dt><dd>{client.activeCases} of {client.totalCases}</dd>
            <dt>Notes</dt><dd>{client.notes ?? '—'}</dd>
          </dl>
        )}

        {tab === 'matters' && (cases.length === 0 ? <EmptyState text="No matters for this client" /> : (
          <Table head={['Matter', 'Category', 'Status', 'Priority', 'Lead', 'Next hearing']}>
            {cases.map((c) => (
              <tr key={c.id}>
                <td><Link to={`/cases/${c.id}`}><strong>{c.title}</strong><div className="muted mono">{c.caseNumber}</div></Link></td>
                <td>{label(c.category)}</td>
                <td><Badge value={c.status} /></td>
                <td><Badge value={c.priority} /></td>
                <td>{c.leadLawyerName ?? '—'}</td>
                <td>{date(c.nextHearingDate)}</td>
              </tr>
            ))}
          </Table>
        ))}

        {tab === 'communications' && (comm.length === 0 ? <EmptyState text="No communications logged" /> : (
          <div className="list">
            {comm.map((c) => (
              <div className="list-item" key={c.id}>
                <MessageCircle size={16} color="#c8a24a" />
                <div className="grow"><strong>{c.subject}</strong><span>{c.summary ?? '—'} · {c.recordedByName ?? 'System'}</span></div>
                <div className="right"><Badge value={c.channel} tone="blue" /><div className="muted">{dateTime(c.occurredAt)}</div></div>
              </div>
            ))}
          </div>
        ))}
      </Card>

      <Modal open={open} title="Log communication" onClose={() => setOpen(false)}
        footer={<><Button variant="ghost" onClick={() => setOpen(false)}>Cancel</Button><Button variant="gold" onClick={addComm} loading={saving}>Save</Button></>}>
        <form className="stack" onSubmit={addComm}>
          <Field label="Channel"><Select value={form.channel} onChange={(e) => setForm({ ...form, channel: e.target.value })}>{CHANNELS.map((c) => <option key={c} value={c}>{label(c)}</option>)}</Select></Field>
          <Field label="Subject"><Input value={form.subject} onChange={(e) => setForm({ ...form, subject: e.target.value })} required /></Field>
          <Field label="Summary"><Textarea value={form.summary} onChange={(e) => setForm({ ...form, summary: e.target.value })} /></Field>
        </form>
      </Modal>
    </>
  )
}
