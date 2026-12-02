import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Bell, CheckCheck, Gavel, AlertTriangle, Briefcase, Receipt, MessageSquare, CheckSquare } from 'lucide-react'
import { api, apiError, timeAgo, label } from '../api/client'
import { useToast } from '../components/Toast'
import type { NotificationRow, PageResponse } from '../api/types'
import { Badge, Button, Card, EmptyState, PageHeader, Spinner } from '../components/ui'

const ICONS: Record<string, typeof Bell> = {
  HEARING_REMINDER: Gavel, DEADLINE_ALERT: AlertTriangle, CASE_UPDATE: Briefcase,
  TASK_ASSIGNED: CheckSquare, INVOICE: Receipt, MESSAGE: MessageSquare, SYSTEM: Bell
}

export default function Notifications() {
  const toast = useToast()
  const [rows, setRows] = useState<NotificationRow[]>([])
  const [onlyUnread, setOnlyUnread] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const load = useCallback(() => {
    setLoading(true)
    api.get<PageResponse<NotificationRow>>('/notifications?size=100')
      .then((r) => { setRows(r.data.content); setError('') })
      .catch((e) => setError(apiError(e)))
      .finally(() => setLoading(false))
  }, [])

  useEffect(() => { load() }, [load])

  const markRead = async (n: NotificationRow) => {
    if (n.read) return
    try { await api.patch(`/notifications/${n.id}/read`); setRows((prev) => prev.map((x) => x.id === n.id ? { ...x, read: true } : x)) }
    catch (e) { toast.push(apiError(e), 'error') }
  }

  const markAll = async () => {
    try { await api.patch('/notifications/read-all'); toast.push('All notifications marked read', 'success'); load() }
    catch (e) { toast.push(apiError(e), 'error') }
  }

  const visible = onlyUnread ? rows.filter((n) => !n.read) : rows
  const unread = rows.filter((n) => !n.read).length

  return (
    <>
      <PageHeader title="Notifications" subtitle={`${unread} unread of ${rows.length} total`}
        actions={<Button variant="gold" onClick={markAll} disabled={unread === 0}><CheckCheck size={16} /> Mark all read</Button>} />
      <Card>
        <div className="filters">
          <label className="row" style={{ gap: 8, fontSize: 13, color: '#4a5468' }}>
            <input type="checkbox" checked={onlyUnread} onChange={(e) => setOnlyUnread(e.target.checked)} style={{ width: 'auto' }} />
            Unread only
          </label>
          <div className="grow" />
          <Button variant="ghost" onClick={load}>Refresh</Button>
        </div>

        {loading ? <Spinner /> : error ? <EmptyState text={error} /> : visible.length === 0 ? <EmptyState text="You're all caught up" /> : (
          <div className="list">
            {visible.map((n) => {
              const Icon = ICONS[n.type] ?? Bell
              return (
                <div className="list-item" key={n.id} style={{ opacity: n.read ? 0.72 : 1 }}>
                  <div style={{ width: 36, height: 36, borderRadius: 10, display: 'grid', placeItems: 'center', background: n.read ? '#f0f2f5' : '#f7edd5', color: n.read ? '#7b8496' : '#a9741b' }}>
                    <Icon size={17} />
                  </div>
                  <div className="grow">
                    <div className="between">
                      <strong>{n.title}</strong>
                      <span className="muted">{timeAgo(n.createdAt)}</span>
                    </div>
                    <span>{n.message}</span>
                    <div className="row" style={{ marginTop: 5 }}>
                      <Badge value={n.type} tone="gold" />
                      {!n.read && <Badge value="new" tone="blue" />}
                      {n.link && <Link to={n.link} className="muted" style={{ fontSize: 12 }}>Open →</Link>}
                    </div>
                  </div>
                  {!n.read && <Button variant="ghost" className="btn-sm" onClick={() => markRead(n)}>Mark read</Button>}
                </div>
              )
            })}
          </div>
        )}
      </Card>
    </>
  )
}
