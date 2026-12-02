import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { Plus, Receipt, Wallet, TrendingUp, AlertCircle, Trash2 } from 'lucide-react'
import { api, apiError, date, label, money } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { useToast } from '../components/Toast'
import type { InvoiceRow, InvoiceSummary, PageResponse, PaymentRow } from '../api/types'
import { Badge, Button, Card, EmptyState, Field, Input, Modal, PageHeader, Pagination, Select, Spinner, Stat, Table, Tabs, Textarea } from '../components/ui'

interface ClientSummary { id: number; clientCode: string; name: string; type: string; email: string }
interface CaseOption { id: number; caseNumber: string; title: string; status: string; clientName: string }
const METHODS = ['CASH', 'BANK_TRANSFER', 'CARD', 'UPI', 'CHEQUE', 'SIMULATED']
const STATUSES = ['DRAFT', 'ISSUED', 'PARTIALLY_PAID', 'PAID', 'OVERDUE', 'VOID']

interface Line { description: string; quantity: string; unitPrice: string }

export default function Billing() {
  const { hasRole } = useAuth()
  const toast = useToast()
  const canManage = hasRole('SUPER_ADMIN', 'FIRM_ADMIN', 'FINANCE_OFFICER')
  const canSeePayments = hasRole('SUPER_ADMIN', 'FIRM_ADMIN', 'FINANCE_OFFICER')
  const [tab, setTab] = useState('invoices')
  const [invoices, setInvoices] = useState<PageResponse<InvoiceRow> | null>(null)
  const [summary, setSummary] = useState<InvoiceSummary | null>(null)
  const [payments, setPayments] = useState<PaymentRow[]>([])
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [clients, setClients] = useState<ClientSummary[]>([])
  const [cases, setCases] = useState<CaseOption[]>([])
  const [open, setOpen] = useState(false)
  const [payFor, setPayFor] = useState<InvoiceRow | null>(null)
  const [saving, setSaving] = useState(false)
  const [form, setForm] = useState({ clientId: '', caseId: '', dueDate: '', taxRate: '18', notes: '', lines: [{ description: '', quantity: '1', unitPrice: '' }] as Line[] })
  const [pay, setPay] = useState({ amount: '', method: 'BANK_TRANSFER', transactionRef: '', notes: '' })

  const load = useCallback(() => {
    setLoading(true)
    const q = new URLSearchParams({ page: String(page), size: '12' })
    if (status) q.set('status', status)
    const jobs: Promise<unknown>[] = [
      api.get<PageResponse<InvoiceRow>>(`/invoices?${q}`).then((r) => setInvoices(r.data)),
      api.get<InvoiceSummary>('/invoices/summary').then((r) => setSummary(r.data))
    ]
    if (canSeePayments) jobs.push(api.get<PageResponse<PaymentRow>>('/payments?size=50').then((r) => setPayments(r.data.content)))
    Promise.all(jobs).then(() => setError('')).catch((e) => setError(apiError(e))).finally(() => setLoading(false))
  }, [page, status, canSeePayments])

  useEffect(() => { load() }, [load])
  useEffect(() => {
    if (!canManage) return
    Promise.all([api.get<ClientSummary[]>('/clients/summaries'), api.get<CaseOption[]>('/cases/options')])
      .then(([c, cs]) => { setClients(c.data); setCases(cs.data) }).catch(() => undefined)
  }, [canManage])

  const subtotal = useMemo(() => form.lines.reduce((sum, l) => sum + (Number(l.quantity) || 0) * (Number(l.unitPrice) || 0), 0), [form.lines])
  const tax = subtotal * (Number(form.taxRate) || 0) / 100
  const total = subtotal + tax

  const setLine = (i: number, k: keyof Line, v: string) => setForm((f) => ({ ...f, lines: f.lines.map((l, idx) => idx === i ? { ...l, [k]: v } : l) }))
  const addLine = () => setForm((f) => ({ ...f, lines: [...f.lines, { description: '', quantity: '1', unitPrice: '' }] }))
  const removeLine = (i: number) => setForm((f) => ({ ...f, lines: f.lines.filter((_, idx) => idx !== i) }))

  const createInvoice = async (e: React.FormEvent) => {
    e.preventDefault(); setSaving(true)
    try {
      const payload = {
        clientId: Number(form.clientId), caseId: form.caseId ? Number(form.caseId) : undefined,
        dueDate: form.dueDate || undefined, taxRate: Number(form.taxRate) || 0, notes: form.notes || undefined,
        lineItems: form.lines.filter((l) => l.description).map((l) => ({ description: l.description, quantity: Number(l.quantity), unitPrice: Number(l.unitPrice) }))
      }
      const res = await api.post<InvoiceRow>('/invoices', payload)
      await api.patch(`/invoices/${res.data.id}/issue`)
      toast.push('Invoice created and issued', 'success')
      setOpen(false); setForm({ clientId: '', caseId: '', dueDate: '', taxRate: '18', notes: '', lines: [{ description: '', quantity: '1', unitPrice: '' }] }); setPage(0); load()
    } catch (err) { toast.push(apiError(err), 'error') } finally { setSaving(false) }
  }

  const issue = async (inv: InvoiceRow) => {
    try { await api.patch(`/invoices/${inv.id}/issue`); toast.push('Invoice issued', 'success'); load() }
    catch (e) { toast.push(apiError(e), 'error') }
  }

  const recordPayment = async (e: React.FormEvent) => {
    e.preventDefault(); if (!payFor) return; setSaving(true)
    try {
      await api.post('/payments', { invoiceId: payFor.id, amount: Number(pay.amount), method: pay.method, transactionRef: pay.transactionRef || undefined, notes: pay.notes || undefined })
      toast.push('Payment recorded', 'success'); setPayFor(null); setPay({ amount: '', method: 'BANK_TRANSFER', transactionRef: '', notes: '' }); load()
    } catch (err) { toast.push(apiError(err), 'error') } finally { setSaving(false) }
  }

  const rows = invoices?.content ?? []

  if (loading && !summary) return <Spinner text="Loading billing…" />
  if (error) return <Card><EmptyState text={error} /></Card>

  return (
    <>
      <PageHeader title="Billing" subtitle="Invoices, collections and matter-level expenses."
        actions={canManage ? <Button variant="gold" onClick={() => setOpen(true)}><Plus size={16} /> New invoice</Button> : undefined} />

      {summary && (
        <div className="grid grid-stats" style={{ marginBottom: 18 }}>
          <Stat title="Total invoiced" value={money(summary.totalInvoiced)} hint={`${summary.draftCount} drafts · ${summary.issuedCount} issued`} icon={<Receipt size={20} />} />
          <Stat title="Collected" value={money(summary.totalPaid)} hint={`${summary.paidCount} paid invoices`} icon={<Wallet size={20} />} tone="green" />
          <Stat title="Outstanding" value={money(summary.outstanding)} hint={`${summary.overdueCount} overdue`} icon={<AlertCircle size={20} />} tone={summary.overdueCount ? 'red' : 'blue'} />
          <Stat title="Expenses" value={money(summary.totalExpenses)} hint="Matter disbursements" icon={<TrendingUp size={20} />} tone="purple" />
        </div>
      )}

      <Card>
        <Tabs active={tab} onChange={setTab} tabs={[{ key: 'invoices', label: 'Invoices' }, ...(canSeePayments ? [{ key: 'payments', label: 'Payments' }] : [])]} />

        {tab === 'invoices' && (
          <>
            <div className="filters">
              <Select value={status} onChange={(e) => { setStatus(e.target.value); setPage(0) }}>
                <option value="">All statuses</option>
                {STATUSES.map((s) => <option key={s} value={s}>{label(s)}</option>)}
              </Select>
              <div className="grow" />
              <span className="muted">{invoices?.totalElements ?? 0} invoices</span>
            </div>
            {rows.length === 0 ? <EmptyState text="No invoices found" /> : (
              <>
                <Table head={['Invoice', 'Client', 'Matter', 'Issued', 'Due', 'Total', 'Balance', 'Status', '']}>
                  {rows.map((i) => (
                    <tr key={i.id}>
                      <td><strong className="mono">{i.invoiceNumber}</strong></td>
                      <td>{i.clientName}</td>
                      <td>{i.caseId ? <Link to={`/cases/${i.caseId}`}>{i.caseNumber}</Link> : <span className="muted">General</span>}</td>
                      <td>{date(i.issuedDate)}</td>
                      <td>{date(i.dueDate)}{i.overdue && <Badge value="overdue" tone="red" />}</td>
                      <td><strong>{money(i.total)}</strong></td>
                      <td>{money(i.balance)}</td>
                      <td><Badge value={i.status} /></td>
                      <td>{canManage && i.status === 'DRAFT' && <Button variant="ghost" className="btn-sm" onClick={() => issue(i)}>Issue</Button>}
                        {canManage && i.balance > 0 && i.status !== 'DRAFT' && i.status !== 'VOID' && <Button variant="ghost" className="btn-sm" onClick={() => { setPayFor(i); setPay({ ...pay, amount: String(i.balance) }) }}>Collect</Button>}</td>
                    </tr>
                  ))}
                </Table>
                {invoices && <Pagination page={invoices} onPage={setPage} />}
              </>
            )}
          </>
        )}

        {tab === 'payments' && (payments.length === 0 ? <EmptyState text="No payments recorded" /> : (
          <Table head={['Reference', 'Invoice', 'Client', 'Amount', 'Method', 'Status', 'Paid at']}>
            {payments.map((p) => (
              <tr key={p.id}>
                <td className="mono">{p.paymentReference}</td>
                <td>{p.invoiceNumber}</td>
                <td>{p.clientName}</td>
                <td><strong>{money(p.amount)}</strong></td>
                <td>{label(p.method)}</td>
                <td><Badge value={p.status} /></td>
                <td>{date(p.paidAt)}</td>
              </tr>
            ))}
          </Table>
        ))}
      </Card>

      <Modal open={open} title="Create invoice" onClose={() => setOpen(false)} wide
        footer={<><Button variant="ghost" onClick={() => setOpen(false)}>Cancel</Button><Button variant="gold" onClick={createInvoice} loading={saving}>Create & issue</Button></>}>
        <form className="stack" onSubmit={createInvoice}>
          <div className="form-grid">
            <Field label="Client"><Select value={form.clientId} onChange={(e) => setForm({ ...form, clientId: e.target.value })} required><option value="">Select client…</option>{clients.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</Select></Field>
            <Field label="Matter (optional)"><Select value={form.caseId} onChange={(e) => setForm({ ...form, caseId: e.target.value })}><option value="">General</option>{cases.map((c) => <option key={c.id} value={c.id}>{c.caseNumber} — {c.title}</option>)}</Select></Field>
            <Field label="Due date"><Input type="date" value={form.dueDate} onChange={(e) => setForm({ ...form, dueDate: e.target.value })} /></Field>
            <Field label="Tax rate (%)"><Input type="number" min={0} value={form.taxRate} onChange={(e) => setForm({ ...form, taxRate: e.target.value })} /></Field>
          </div>
          <div className="divider" />
          <div className="between"><strong>Line items</strong><Button type="button" variant="ghost" className="btn-sm" onClick={addLine}><Plus size={14} /> Add line</Button></div>
          {form.lines.map((l, i) => (
            <div className="row" key={i} style={{ alignItems: 'flex-end' }}>
              <div className="grow"><Field label={`Description ${i + 1}`}><Input value={l.description} onChange={(e) => setLine(i, 'description', e.target.value)} placeholder="Professional fees" /></Field></div>
              <div style={{ width: 80 }}><Field label="Qty"><Input type="number" min={0} value={l.quantity} onChange={(e) => setLine(i, 'quantity', e.target.value)} /></Field></div>
              <div style={{ width: 120 }}><Field label="Rate"><Input type="number" min={0} value={l.unitPrice} onChange={(e) => setLine(i, 'unitPrice', e.target.value)} /></Field></div>
              {form.lines.length > 1 && <Button type="button" variant="ghost" onClick={() => removeLine(i)}><Trash2 size={14} /></Button>}
            </div>
          ))}
          <div className="between" style={{ justifyContent: 'flex-end', gap: 24 }}>
            <span className="muted">Subtotal {money(subtotal)}</span>
            <span className="muted">Tax {money(tax)}</span>
            <strong>Total {money(total)}</strong>
          </div>
          <Field label="Notes"><Textarea value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} /></Field>
        </form>
      </Modal>

      <Modal open={!!payFor} title={`Record payment · ${payFor?.invoiceNumber ?? ''}`} onClose={() => setPayFor(null)}
        footer={<><Button variant="ghost" onClick={() => setPayFor(null)}>Cancel</Button><Button variant="gold" onClick={recordPayment} loading={saving}>Record payment</Button></>}>
        <form className="stack" onSubmit={recordPayment}>
          <div className="muted">Balance due: <strong>{money(payFor?.balance)}</strong></div>
          <Field label="Amount"><Input type="number" min={0.01} value={pay.amount} onChange={(e) => setPay({ ...pay, amount: e.target.value })} required /></Field>
          <Field label="Method"><Select value={pay.method} onChange={(e) => setPay({ ...pay, method: e.target.value })}>{METHODS.map((m) => <option key={m} value={m}>{label(m)}</option>)}</Select></Field>
          <Field label="Transaction reference"><Input value={pay.transactionRef} onChange={(e) => setPay({ ...pay, transactionRef: e.target.value })} /></Field>
          <Field label="Notes"><Textarea value={pay.notes} onChange={(e) => setPay({ ...pay, notes: e.target.value })} /></Field>
        </form>
      </Modal>
    </>
  )
}
