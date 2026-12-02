import { useEffect, useMemo, useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import {
  LayoutDashboard, Briefcase, Users, Scale, Gavel, CheckSquare, FileText,
  FlaskConical, Receipt, MessageSquare, Bell, ShieldCheck, ScrollText,
  BarChart3, Search, LogOut, Menu, X, Landmark
} from 'lucide-react'
import { useAuth } from '../auth/AuthContext'
import { api } from '../api/client'
import type { Role } from '../api/types'

interface NavItem { to: string; label: string; icon: typeof LayoutDashboard; roles?: Role[] }

const NAV: NavItem[] = [
  { to: '/', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/cases', label: 'Cases', icon: Briefcase },
  { to: '/clients', label: 'Clients', icon: Users, roles: ['SUPER_ADMIN', 'FIRM_ADMIN', 'ADVOCATE', 'LEGAL_ASSISTANT', 'FINANCE_OFFICER'] },
  { to: '/lawyers', label: 'Lawyers', icon: Scale, roles: ['SUPER_ADMIN', 'FIRM_ADMIN', 'ADVOCATE', 'LEGAL_ASSISTANT'] },
  { to: '/hearings', label: 'Hearings', icon: Gavel },
  { to: '/tasks', label: 'Tasks', icon: CheckSquare, roles: ['SUPER_ADMIN', 'FIRM_ADMIN', 'ADVOCATE', 'LEGAL_ASSISTANT'] },
  { to: '/documents', label: 'Documents', icon: FileText },
  { to: '/evidence', label: 'Evidence', icon: FlaskConical, roles: ['SUPER_ADMIN', 'FIRM_ADMIN', 'ADVOCATE', 'LEGAL_ASSISTANT'] },
  { to: '/billing', label: 'Billing', icon: Receipt, roles: ['SUPER_ADMIN', 'FIRM_ADMIN', 'FINANCE_OFFICER', 'CLIENT'] },
  { to: '/analytics', label: 'Analytics', icon: BarChart3, roles: ['SUPER_ADMIN', 'FIRM_ADMIN', 'ADVOCATE', 'LEGAL_ASSISTANT', 'FINANCE_OFFICER'] },
  { to: '/messages', label: 'Messages', icon: MessageSquare },
  { to: '/notifications', label: 'Notifications', icon: Bell },
  { to: '/users', label: 'Users', icon: ShieldCheck, roles: ['SUPER_ADMIN', 'FIRM_ADMIN'] },
  { to: '/audit', label: 'Audit', icon: ScrollText, roles: ['SUPER_ADMIN', 'FIRM_ADMIN'] }
]

export default function Layout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const [q, setQ] = useState('')
  const [unread, setUnread] = useState(0)

  useEffect(() => {
    let alive = true
    const load = () => api.get<{ count: number }>('/notifications/unread-count')
      .then((r) => { if (alive) setUnread(r.data.count) })
      .catch(() => undefined)
    load()
    const t = window.setInterval(load, 30000)
    return () => { alive = false; window.clearInterval(t) }
  }, [])

  const items = useMemo(() => NAV.filter((n) => !n.roles || (user && n.roles.includes(user.role))), [user])

  const submitSearch = (e: React.FormEvent) => {
    e.preventDefault()
    if (!q.trim()) return
    navigate(`/cases?keyword=${encodeURIComponent(q.trim())}`)
    setOpen(false)
  }

  return (
    <div className="shell">
      <aside className={`sidebar ${open ? 'open' : ''}`}>
        <div className="brand">
          <div className="brand-mark"><Landmark size={22} /></div>
          <div>
            <strong>LegalCaseX</strong>
            <span>Practice Intelligence</span>
          </div>
          <button className="sidebar-close" onClick={() => setOpen(false)} aria-label="Close menu"><X size={18} /></button>
        </div>
        <nav>
          {items.map((item) => (
            <NavLink key={item.to} to={item.to} end={item.to === '/'} onClick={() => setOpen(false)}
              className={({ isActive }) => (isActive ? 'nav-item active' : 'nav-item')}>
              <item.icon size={18} />
              <span>{item.label}</span>
              {item.to === '/notifications' && unread > 0 && <em className="nav-count">{unread}</em>}
            </NavLink>
          ))}
        </nav>
        <div className="sidebar-foot">
          <div className="avatar">{(user?.fullName ?? '?').split(' ').map((s) => s[0]).slice(0, 2).join('')}</div>
          <div className="who">
            <strong>{user?.fullName}</strong>
            <span>{user?.role?.replace(/_/g, ' ')}</span>
          </div>
          <button title="Sign out" onClick={logout}><LogOut size={17} /></button>
        </div>
      </aside>

      {open && <div className="sidebar-scrim" onClick={() => setOpen(false)} />}

      <div className="main">
        <header className="topbar">
          <button className="menu-btn" onClick={() => setOpen(true)} aria-label="Open menu"><Menu size={20} /></button>
          <form className="search" onSubmit={submitSearch}>
            <Search size={17} />
            <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Search cases by number, title, client…" />
          </form>
          <div className="topbar-actions">
            <button className="icon-btn" onClick={() => navigate('/notifications')} aria-label="Notifications">
              <Bell size={19} />
              {unread > 0 && <em>{unread > 9 ? '9+' : unread}</em>}
            </button>
            <div className="topbar-user">
              <div className="avatar small">{(user?.fullName ?? '?').split(' ').map((s) => s[0]).slice(0, 2).join('')}</div>
              <div>
                <strong>{user?.fullName}</strong>
                <span>{user?.email}</span>
              </div>
            </div>
          </div>
        </header>
        <main className="content">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
