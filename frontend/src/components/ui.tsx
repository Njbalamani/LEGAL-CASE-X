import { useEffect } from 'react'
import type { ReactNode, ButtonHTMLAttributes, InputHTMLAttributes, SelectHTMLAttributes, TextareaHTMLAttributes } from 'react'
import { ChevronLeft, ChevronRight, Loader2, X, Inbox } from 'lucide-react'
import type { PageResponse } from '../api/types'
import { label } from '../api/client'

export function PageHeader({ title, subtitle, actions }: { title: string; subtitle?: string; actions?: ReactNode }) {
  return (
    <div className="page-header">
      <div>
        <h1>{title}</h1>
        {subtitle && <p>{subtitle}</p>}
      </div>
      {actions && <div className="page-actions">{actions}</div>}
    </div>
  )
}

export function Card({ children, className = '', title, action }: { children: ReactNode; className?: string; title?: string; action?: ReactNode }) {
  return (
    <section className={`card ${className}`}>
      {(title || action) && (
        <div className="card-head">
          {title && <h2>{title}</h2>}
          {action}
        </div>
      )}
      {children}
    </section>
  )
}

type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> & { variant?: 'primary' | 'ghost' | 'danger' | 'gold'; loading?: boolean }

export function Button({ variant = 'primary', loading, children, className = '', ...rest }: ButtonProps) {
  return (
    <button className={`btn btn-${variant} ${className}`} disabled={loading || rest.disabled} {...rest}>
      {loading && <Loader2 size={15} className="spin" />}
      {children}
    </button>
  )
}

const TONE: Record<string, string> = {
  ACTIVE: 'green', OPEN: 'blue', IN_PROGRESS: 'blue', HEARING: 'gold', INTAKE: 'grey',
  ON_HOLD: 'amber', JUDGMENT: 'purple', CLOSED: 'grey', APPEALED: 'amber',
  LOW: 'grey', MEDIUM: 'blue', HIGH: 'amber', CRITICAL: 'red', URGENT: 'red',
  COMPLETED: 'green', ADJOURNED: 'amber', CANCELLED: 'grey', SCHEDULED: 'blue',
  TODO: 'grey', BLOCKED: 'red', DONE: 'green', AVAILABLE: 'green', BUSY: 'amber',
  ON_LEAVE: 'purple', UNAVAILABLE: 'grey', DRAFT: 'grey', ISSUED: 'blue',
  PARTIALLY_PAID: 'amber', PAID: 'green', OVERDUE: 'red', VOID: 'grey',
  INACTIVE: 'grey', ARCHIVED: 'grey', INDIVIDUAL: 'blue', CORPORATE: 'purple',
  COLLECTED: 'blue', SUBMITTED: 'amber', ADMITTED: 'green', REJECTED: 'red', RETURNED: 'grey'
}

export function Badge({ value, tone }: { value?: string | null; tone?: string }) {
  if (!value) return <span className="badge badge-grey">—</span>
  return <span className={`badge badge-${tone ?? TONE[value] ?? 'grey'}`}>{label(value)}</span>
}

export function Field({ label: text, children, hint }: { label: string; children: ReactNode; hint?: string }) {
  return (
    <label className="field">
      <span>{text}</span>
      {children}
      {hint && <em>{hint}</em>}
    </label>
  )
}

export function Input(props: InputHTMLAttributes<HTMLInputElement>) {
  return <input {...props} />
}

export function Select({ children, ...props }: SelectHTMLAttributes<HTMLSelectElement> & { children: ReactNode }) {
  return <select {...props}>{children}</select>
}

export function Textarea(props: TextareaHTMLAttributes<HTMLTextAreaElement>) {
  return <textarea rows={3} {...props} />
}

export function Modal({ open, title, onClose, children, footer, wide }: { open: boolean; title: string; onClose: () => void; children: ReactNode; footer?: ReactNode; wide?: boolean }) {
  useEffect(() => {
    if (!open) return
    const onKey = (e: KeyboardEvent) => { if (e.key === 'Escape') onClose() }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [open, onClose])

  if (!open) return null
  return (
    <div className="modal-backdrop" onMouseDown={onClose}>
      <div className={`modal ${wide ? 'modal-wide' : ''}`} onMouseDown={(e) => e.stopPropagation()}>
        <div className="modal-head">
          <h2>{title}</h2>
          <button onClick={onClose} aria-label="Close"><X size={18} /></button>
        </div>
        <div className="modal-body">{children}</div>
        {footer && <div className="modal-foot">{footer}</div>}
      </div>
    </div>
  )
}

export function Spinner({ text = 'Loading…' }: { text?: string }) {
  return <div className="spinner"><Loader2 size={22} className="spin" /> {text}</div>
}

export function EmptyState({ text = 'No records found' }: { text?: string }) {
  return <div className="empty"><Inbox size={30} /><p>{text}</p></div>
}

export function Pagination<T>({ page, onPage }: { page: PageResponse<T>; onPage: (p: number) => void }) {
  return (
    <div className="pagination">
      <span>{page.totalElements} record{page.totalElements === 1 ? '' : 's'} · page {page.page + 1} of {Math.max(page.totalPages, 1)}</span>
      <div>
        <Button variant="ghost" onClick={() => onPage(page.page - 1)} disabled={page.first}><ChevronLeft size={16} /> Prev</Button>
        <Button variant="ghost" onClick={() => onPage(page.page + 1)} disabled={page.last}>Next <ChevronRight size={16} /></Button>
      </div>
    </div>
  )
}

export function Table({ head, children }: { head: string[]; children: ReactNode }) {
  return (
    <div className="table-wrap">
      <table>
        <thead><tr>{head.map((h) => <th key={h}>{h}</th>)}</tr></thead>
        <tbody>{children}</tbody>
      </table>
    </div>
  )
}

export function Stat({ title, value, hint, icon, tone = 'navy' }: { title: string; value: ReactNode; hint?: string; icon: ReactNode; tone?: string }) {
  return (
    <div className={`stat stat-${tone}`}>
      <div className="stat-icon">{icon}</div>
      <div>
        <p>{title}</p>
        <strong>{value}</strong>
        {hint && <small>{hint}</small>}
      </div>
    </div>
  )
}

export function Tabs({ tabs, active, onChange }: { tabs: { key: string; label: string }[]; active: string; onChange: (k: string) => void }) {
  return (
    <div className="tabs">
      {tabs.map((t) => (
        <button key={t.key} className={active === t.key ? 'active' : ''} onClick={() => onChange(t.key)}>{t.label}</button>
      ))}
    </div>
  )
}
