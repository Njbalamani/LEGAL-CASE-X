import { useCallback, useEffect, useRef, useState } from 'react'
import { Send, Search } from 'lucide-react'
import { api, apiError, dateTime, label } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { useToast } from '../components/Toast'
import type { ContactRow, MessageRow, PageResponse } from '../api/types'
import { Button, Card, EmptyState, Input, PageHeader, Spinner } from '../components/ui'

export default function Messages() {
  const { user } = useAuth()
  const toast = useToast()
  const [contacts, setContacts] = useState<ContactRow[]>([])
  const [active, setActive] = useState<ContactRow | null>(null)
  const [messages, setMessages] = useState<MessageRow[]>([])
  const [q, setQ] = useState('')
  const [body, setBody] = useState('')
  const [subject, setSubject] = useState('')
  const [loading, setLoading] = useState(true)
  const [sending, setSending] = useState(false)
  const bottom = useRef<HTMLDivElement | null>(null)

  useEffect(() => {
    api.get<ContactRow[]>('/messages/contacts')
      .then((r) => { setContacts(r.data); if (r.data[0]) setActive(r.data[0]) })
      .catch((e) => toast.push(apiError(e), 'error'))
      .finally(() => setLoading(false))
  }, [toast])

  const loadConversation = useCallback((contact: ContactRow) => {
    api.get<PageResponse<MessageRow>>(`/messages/conversation/${contact.id}?size=100`)
      .then((r) => setMessages([...r.data.content].sort((a, b) => new Date(a.sentAt).getTime() - new Date(b.sentAt).getTime())))
      .catch((e) => toast.push(apiError(e), 'error'))
  }, [toast])

  useEffect(() => { if (active) loadConversation(active) }, [active, loadConversation])
  useEffect(() => { bottom.current?.scrollIntoView({ behavior: 'smooth' }) }, [messages])

  const send = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!active || !body.trim()) return
    setSending(true)
    try {
      await api.post('/messages', { recipientId: active.id, subject: subject.trim() || 'Direct message', body: body.trim() })
      setBody(''); setSubject(''); loadConversation(active)
    } catch (err) { toast.push(apiError(err), 'error') } finally { setSending(false) }
  }

  const filtered = contacts.filter((c) => `${c.fullName} ${c.email} ${c.role}`.toLowerCase().includes(q.toLowerCase()))

  if (loading) return <Spinner text="Loading conversations…" />

  return (
    <>
      <PageHeader title="Messages" subtitle="Secure internal communication across the firm." />
      <Card className="chat">
        <div className="chat-contacts">
          <h3>Contacts</h3>
          <div style={{ padding: '0 12px 10px' }}>
            <div className="search-inline"><Search size={15} /><input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Search people…" style={{ paddingLeft: 32 }} /></div>
          </div>
          {filtered.map((c) => (
            <button key={c.id} className={`contact ${active?.id === c.id ? 'active' : ''}`} onClick={() => setActive(c)}>
              <div className="avatar small">{c.fullName.split(' ').map((s) => s[0]).slice(0, 2).join('')}</div>
              <div><strong>{c.fullName}</strong><span>{label(c.role)}</span></div>
            </button>
          ))}
          {filtered.length === 0 && <EmptyState text="No contacts" />}
        </div>

        <div className="chat-main">
          {active ? (
            <>
              <div className="chat-head">
                <div className="row">
                  <div className="avatar small">{active.fullName.split(' ').map((s) => s[0]).slice(0, 2).join('')}</div>
                  <div><strong>{active.fullName}</strong><div className="muted" style={{ fontSize: 11 }}>{active.email}</div></div>
                </div>
                <span className="muted">{messages.length} messages</span>
              </div>
              <div className="chat-body">
                {messages.length === 0 ? <EmptyState text="Start the conversation" /> : messages.map((m) => {
                  const mine = m.senderId === user?.id
                  return (
                    <div key={m.id} className={`bubble ${mine ? 'mine' : 'theirs'}`}>
                      <div style={{ fontSize: 11, opacity: 0.7, marginBottom: 3 }}>{m.subject}</div>
                      {m.body}
                      <small>{mine ? 'You' : m.senderName} · {dateTime(m.sentAt)}</small>
                    </div>
                  )
                })}
                <div ref={bottom} />
              </div>
              <form className="chat-compose" onSubmit={send}>
                <div className="grow stack" style={{ gap: 6 }}>
                  <Input value={subject} onChange={(e) => setSubject(e.target.value)} placeholder="Subject (optional)" />
                  <textarea rows={2} value={body} onChange={(e) => setBody(e.target.value)} placeholder={`Message ${active.fullName}…`} />
                </div>
                <Button variant="gold" type="submit" loading={sending} disabled={!body.trim()}><Send size={15} /> Send</Button>
              </form>
            </>
          ) : <EmptyState text="Select a contact to begin" />}
        </div>
      </Card>
    </>
  )
}
