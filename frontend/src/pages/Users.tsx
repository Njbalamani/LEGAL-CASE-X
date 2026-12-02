import { useCallback, useEffect, useState } from 'react'
import { Plus, Search, KeyRound, UserCheck, UserX } from 'lucide-react'
import { api, apiError, dateTime, label } from '../api/client'
import { useToast } from '../components/Toast'
import type { PageResponse, Role, UserRow } from '../api/types'
import { Badge, Button, Card, EmptyState, Field, Input, Modal, PageHeader, Pagination, Select, Spinner, Table } from '../components/ui'

const ROLES: Role[] = ['SUPER_ADMIN', 'FIRM_ADMIN', 'ADVOCATE', 'LEGAL_ASSISTANT', 'FINANCE_OFFICER', 'CLIENT']

export default function Users() {
  const toast = useToast()
  const [data, setData] = useState<PageResponse<UserRow> | null>(null)
  const [keyword, setKeyword] = useState('')
  const [role, setRole] = useState('')
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [open, setOpen] = useState(false)
  const [resetFor, setResetFor] = useState<UserRow | null>(null)
  const [saving, setSaving] = useState(false)
  const [form, setForm] = useState({ fullName: '', email: '', password: '', phone: '', designation: '', role: 'ADVOCATE' })
  const [newPassword, setNewPassword] = useState('')

  const load = useCallback(() => {
    setLoading(true)
    const q = new URLSearchParams({ page: String(page), size: '12' })
    if (keyword.trim()) q.set('keyword', keyword.trim())
    if (role) q.set('role', role)
    api.get<PageResponse<UserRow>>(`/users?${q}`)
      .then((r) => { setData(r.data); setError('') })
      .catch((e) => setError(apiError(e)))
      .finally(() => setLoading(false))
  }, [page, keyword, role])

  useEffect(() => { load() }, [load])

  const create = async (e: React.FormEvent) => {
    e.preventDefault(); setSaving(true)
    try {
      await api.post('/users', { ...form, phone: form.phone || undefined, designation: form.designation || undefined })
      toast.push('User created', 'success'); setOpen(false); setForm({ fullName: '', email: '', password: '', phone: '', designation: '', role: 'ADVOCATE' }); setPage(0); load()
    } catch (err) { toast.push(apiError(err), 'error') } finally { setSaving(false) }
  }

  const toggle = async (u: UserRow) => {
    try {
      await api.put(`/users/${u.id}`, { fullName: u.fullName, phone: u.phone ?? null, designation: u.designation ?? null, role: u.role, enabled: !u.enabled })
      toast.push(u.enabled ? 'User disabled' : 'User enabled', 'success'); load()
    } catch (err) { toast.push(apiError(err), 'error') }
  }

  const reset = async (e: React.FormEvent) => {
    e.preventDefault(); if (!resetFor) return; setSaving(true)
    try {
      await api.post(`/users/${resetFor.id}/reset-password`, { newPassword })
      toast.push('Password reset', 'success'); setResetFor(null); setNewPassword('')
    } catch (err) { toast.push(apiError(err), 'error') } finally { setSaving(false) }
  }

  const rows = data?.content ?? []
  return (
    <>
      <PageHeader title="Users" subtitle="Accounts, roles and access control."
        actions={<Button variant="gold" onClick={() => setOpen(true)}><Plus size={16} /> New user</Button>} />

      <Card>
        <div className="filters">
          <div className="search-inline grow">
            <Search size={16} />
            <input value={keyword} onChange={(e) => { setKeyword(e.target.value); setPage(0) }} placeholder="Search users by name or email…" />
          </div>
          <Select value={role} onChange={(e) => { setRole(e.target.value); setPage(0) }}>
            <option value="">All roles</option>
            {ROLES.map((r) => <option key={r} value={r}>{label(r)}</option>)}
          </Select>
        </div>

        {loading ? <Spinner /> : error ? <EmptyState text={error} /> : rows.length === 0 ? <EmptyState text="No users found" /> : (
          <>
            <Table head={['User', 'Role', 'Designation', 'Status', 'Last login', '']}>
              {rows.map((u) => (
                <tr key={u.id}>
                  <td><div className="cell-title"><strong>{u.fullName}</strong><span>{u.email}</span></div></td>
                  <td><Badge value={u.role} tone={u.role === 'SUPER_ADMIN' ? 'purple' : u.role === 'FIRM_ADMIN' ? 'gold' : 'blue'} /></td>
                  <td>{u.designation ?? '—'}{u.phone && <div className="muted">{u.phone}</div>}</td>
                  <td><Badge value={u.enabled ? 'active' : 'inactive'} tone={u.enabled ? 'green' : 'grey'} /></td>
                  <td>{u.lastLoginAt ? dateTime(u.lastLoginAt) : <span className="muted">Never</span>}</td>
                  <td><div className="row">
                    <Button variant="ghost" className="btn-sm" onClick={() => setResetFor(u)} title="Reset password"><KeyRound size={14} /></Button>
                    <Button variant="ghost" className="btn-sm" onClick={() => toggle(u)} title={u.enabled ? 'Disable' : 'Enable'}>{u.enabled ? <UserX size={14} /> : <UserCheck size={14} />}</Button>
                  </div></td>
                </tr>
              ))}
            </Table>
            {data && <Pagination page={data} onPage={setPage} />}
          </>
        )}
      </Card>

      <Modal open={open} title="Create user" onClose={() => setOpen(false)}
        footer={<><Button variant="ghost" onClick={() => setOpen(false)}>Cancel</Button><Button variant="gold" onClick={create} loading={saving}>Create user</Button></>}>
        <form className="stack" onSubmit={create}>
          <Field label="Full name"><Input value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} required /></Field>
          <Field label="Email"><Input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required /></Field>
          <Field label="Temporary password"><Input type="password" minLength={8} value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} required /></Field>
          <Field label="Role"><Select value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value })}>{ROLES.map((r) => <option key={r} value={r}>{label(r)}</option>)}</Select></Field>
          <Field label="Designation"><Input value={form.designation} onChange={(e) => setForm({ ...form, designation: e.target.value })} /></Field>
          <Field label="Phone"><Input value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} /></Field>
        </form>
      </Modal>

      <Modal open={!!resetFor} title={`Reset password · ${resetFor?.fullName ?? ''}`} onClose={() => setResetFor(null)}
        footer={<><Button variant="ghost" onClick={() => setResetFor(null)}>Cancel</Button><Button variant="gold" onClick={reset} loading={saving}>Reset password</Button></>}>
        <form className="stack" onSubmit={reset}>
          <Field label="New password" hint="At least 8 characters"><Input type="password" minLength={8} value={newPassword} onChange={(e) => setNewPassword(e.target.value)} required /></Field>
        </form>
      </Modal>
    </>
  )
}
