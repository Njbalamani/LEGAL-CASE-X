import { useCallback, useEffect, useState } from 'react'
import { Search, ShieldCheck, ShieldAlert } from 'lucide-react'
import { api, apiError, dateTime, label } from '../api/client'
import type { AuditRow, LoginHistoryRow, PageResponse } from '../api/types'
import { Badge, Card, EmptyState, PageHeader, Pagination, Spinner, Table, Tabs } from '../components/ui'

export default function Audit() {
  const [tab, setTab] = useState('logs')
  const [logs, setLogs] = useState<PageResponse<AuditRow> | null>(null)
  const [logins, setLogins] = useState<PageResponse<LoginHistoryRow> | null>(null)
  const [keyword, setKeyword] = useState('')
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const load = useCallback(() => {
    setLoading(true)
    const job = tab === 'logs'
      ? api.get<PageResponse<AuditRow>>(`/audit/logs?page=${page}&size=20${keyword.trim() ? `&keyword=${encodeURIComponent(keyword.trim())}` : ''}`).then((r) => setLogs(r.data))
      : api.get<PageResponse<LoginHistoryRow>>(`/audit/login-history?page=${page}&size=20${keyword.trim() ? `&email=${encodeURIComponent(keyword.trim())}` : ''}`).then((r) => setLogins(r.data))
    job.then(() => setError('')).catch((e) => setError(apiError(e))).finally(() => setLoading(false))
  }, [tab, page, keyword])

  useEffect(() => { load() }, [load])

  return (
    <>
      <PageHeader title="Audit & security" subtitle="Immutable activity trail and sign-in history." />
      <Card>
        <Tabs active={tab} onChange={(k) => { setTab(k); setPage(0); setKeyword('') }} tabs={[{ key: 'logs', label: 'Activity log' }, { key: 'logins', label: 'Login history' }]} />
        <div className="filters">
          <div className="search-inline grow">
            <Search size={16} />
            <input value={keyword} onChange={(e) => { setKeyword(e.target.value); setPage(0) }} placeholder={tab === 'logs' ? 'Search action, entity, user…' : 'Search by email…'} />
          </div>
          <span className="muted">{(tab === 'logs' ? logs?.totalElements : logins?.totalElements) ?? 0} records</span>
        </div>

        {loading ? <Spinner /> : error ? <EmptyState text={error} /> : tab === 'logs' ? (
          !logs || logs.content.length === 0 ? <EmptyState text="No audit events" /> : (
            <>
              <Table head={['Time', 'Actor', 'Action', 'Entity', 'Details', 'IP']}>
                {logs.content.map((l) => (
                  <tr key={l.id}>
                    <td className="nowrap">{dateTime(l.occurredAt)}</td>
                    <td>{l.userEmail ?? <span className="muted">System</span>}</td>
                    <td><Badge value={l.action} tone="blue" /></td>
                    <td>{l.entityType ?? '—'}{l.entityId ? ` #${l.entityId}` : ''}</td>
                    <td>{l.details ?? '—'}</td>
                    <td className="mono">{l.ipAddress ?? '—'}</td>
                  </tr>
                ))}
              </Table>
              <Pagination page={logs} onPage={setPage} />
            </>
          )
        ) : (
          !logins || logins.content.length === 0 ? <EmptyState text="No login history" /> : (
            <>
              <Table head={['Time', 'Email', 'Result', 'Reason', 'IP', 'Device']}>
                {logins.content.map((l) => (
                  <tr key={l.id}>
                    <td className="nowrap">{dateTime(l.occurredAt)}</td>
                    <td>{l.email}</td>
                    <td><span className="row" style={{ gap: 6 }}>{l.success ? <ShieldCheck size={15} color="#1f8a5b" /> : <ShieldAlert size={15} color="#bb3a3a" />}<Badge value={l.success ? 'success' : 'failed'} tone={l.success ? 'green' : 'red'} /></span></td>
                    <td>{l.reason ?? '—'}</td>
                    <td className="mono">{l.ipAddress ?? '—'}</td>
                    <td className="muted" style={{ maxWidth: 260, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{l.userAgent ?? '—'}</td>
                  </tr>
                ))}
              </Table>
              <Pagination page={logins} onPage={setPage} />
            </>
          )
        )}
      </Card>
    </>
  )
}
