import { useEffect, useState } from 'react'
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, PieChart, Pie, Cell, LineChart, Line, Legend } from 'recharts'
import { api, apiError, label, money } from '../api/client'
import type { Dashboard, InvoiceSummary } from '../api/types'
import { Card, EmptyState, PageHeader, Spinner } from '../components/ui'

const PIE = ['#c8a24a', '#2563a8', '#1f8a5b', '#6d4aa3', '#a9741b', '#bb3a3a', '#5b6475', '#e4c477', '#17243f']

export default function Analytics() {
  const [data, setData] = useState<Dashboard | null>(null)
  const [fin, setFin] = useState<InvoiceSummary | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    Promise.all([api.get<Dashboard>('/analytics/dashboard'), api.get<InvoiceSummary>('/invoices/summary')])
      .then(([d, f]) => { setData(d.data); setFin(f.data) })
      .catch((e) => setError(apiError(e)))
  }, [])

  if (error) return <Card><EmptyState text={error} /></Card>
  if (!data) return <Spinner text="Crunching analytics…" />

  return (
    <>
      <PageHeader title="Analytics" subtitle="Practice performance, workload balance and financial health." />

      <div className="grid grid-2" style={{ marginBottom: 18 }}>
        <Card title="Matters by status">
          <div className="chart-box">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data.caseStatuses} margin={{ top: 8, right: 8, left: -12, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#eceae2" vertical={false} />
                <XAxis dataKey="name" tickFormatter={label} tick={{ fontSize: 10, fill: '#7b8496' }} axisLine={false} tickLine={false} interval={0} angle={-20} textAnchor="end" height={54} />
                <YAxis tick={{ fontSize: 11, fill: '#7b8496' }} axisLine={false} tickLine={false} allowDecimals={false} />
                <Tooltip formatter={(v: number, n: string) => [v, label(n)]} labelFormatter={label} contentStyle={{ borderRadius: 10, border: '1px solid #e6e2d8', fontSize: 12 }} />
                <Bar dataKey="count" fill="#17243f" radius={[5, 5, 0, 0]} barSize={30} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>

        <Card title="Matters by category">
          <div className="chart-box">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie data={data.caseCategories} dataKey="count" nameKey="name" cx="50%" cy="50%" outerRadius={100} labelLine={false}>
                  {data.caseCategories.map((_, i) => <Cell key={i} fill={PIE[i % PIE.length]} />)}
                </Pie>
                <Tooltip formatter={(v: number, n: string) => [v, label(n)]} contentStyle={{ borderRadius: 10, border: '1px solid #e6e2d8', fontSize: 12 }} />
              </PieChart>
            </ResponsiveContainer>
          </div>
        </Card>
      </div>

      <div className="grid grid-2" style={{ marginBottom: 18 }}>
        <Card title="Monthly revenue collected">
          <div className="chart-box">
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={data.monthlyRevenue} margin={{ top: 8, right: 12, left: 0, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#eceae2" vertical={false} />
                <XAxis dataKey="month" tick={{ fontSize: 11, fill: '#7b8496' }} axisLine={false} tickLine={false} />
                <YAxis tickFormatter={(v: number) => `${Math.round(v / 1000)}k`} tick={{ fontSize: 11, fill: '#7b8496' }} axisLine={false} tickLine={false} />
                <Tooltip formatter={(v: number) => money(v)} contentStyle={{ borderRadius: 10, border: '1px solid #e6e2d8', fontSize: 12 }} />
                <Line type="monotone" dataKey="amount" stroke="#c8a24a" strokeWidth={2.5} dot={{ r: 3, fill: '#c8a24a' }} />
              </LineChart>
            </ResponsiveContainer>
          </div>
        </Card>

        <Card title="Monthly matter registrations">
          <div className="chart-box">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data.monthlyRegistrations} margin={{ top: 8, right: 8, left: -18, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#eceae2" vertical={false} />
                <XAxis dataKey="month" tick={{ fontSize: 11, fill: '#7b8496' }} axisLine={false} tickLine={false} />
                <YAxis tick={{ fontSize: 11, fill: '#7b8496' }} axisLine={false} tickLine={false} allowDecimals={false} />
                <Tooltip contentStyle={{ borderRadius: 10, border: '1px solid #e6e2d8', fontSize: 12 }} />
                <Bar dataKey="count" fill="#2563a8" radius={[5, 5, 0, 0]} barSize={26} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>
      </div>

      <div className="grid grid-2">
        <Card title="Lawyer utilisation">
          <div className="chart-box">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data.lawyerWorkload} layout="vertical" margin={{ top: 4, right: 20, left: 60, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#eceae2" horizontal={false} />
                <XAxis type="number" domain={[0, 100]} tick={{ fontSize: 11, fill: '#7b8496' }} axisLine={false} tickLine={false} unit="%" />
                <YAxis type="category" dataKey="name" tick={{ fontSize: 11, fill: '#4a5468' }} axisLine={false} tickLine={false} width={130} />
                <Tooltip formatter={(v: number) => `${v}%`} contentStyle={{ borderRadius: 10, border: '1px solid #e6e2d8', fontSize: 12 }} />
                <Bar dataKey="utilizationPercent" fill="#c8a24a" radius={[0, 5, 5, 0]} barSize={18} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>

        <Card title="Financial health">
          {fin ? (
            <div className="chart-box">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={fin.monthlyInvoiced} margin={{ top: 8, right: 12, left: 0, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#eceae2" vertical={false} />
                  <XAxis dataKey="month" tick={{ fontSize: 11, fill: '#7b8496' }} axisLine={false} tickLine={false} />
                  <YAxis tickFormatter={(v: number) => `${Math.round(v / 1000)}k`} tick={{ fontSize: 11, fill: '#7b8496' }} axisLine={false} tickLine={false} />
                  <Tooltip formatter={(v: number) => money(v)} contentStyle={{ borderRadius: 10, border: '1px solid #e6e2d8', fontSize: 12 }} />
                  <Legend wrapperStyle={{ fontSize: 12 }} />
                  <Bar name="Invoiced" dataKey="amount" fill="#17243f" radius={[5, 5, 0, 0]} barSize={26} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          ) : <EmptyState text="No financial data" />}
        </Card>
      </div>
    </>
  )
}
