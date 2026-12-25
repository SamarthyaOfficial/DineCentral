import { useEffect, useState } from 'react'
import { fetchBranches, fetchDashboard } from '../../lib/api'
import { formatPrice } from '../../lib/money'
import { useApi } from '../../lib/useApi'
import { useLiveData } from '../../lib/useLiveData'

const shortDay = (iso: string) => new Date(iso + 'T00:00:00Z').toLocaleDateString('en-US', { month: 'short', day: 'numeric', timeZone: 'UTC' })

/** One number with a label. */
function Kpi({ id, label, value, hint }: { id: string; label: string; value: string; hint?: string }) {
  return (
    <div id={id} className="card-3d rounded-xl border border-gray-200 p-4">
      <p className="text-sm text-gray-600">{label}</p>
      <p className="mt-1 text-2xl font-semibold">{value}</p>
      {hint && <p className="text-xs text-gray-500">{hint}</p>}
    </div>
  )
}

/** The manager's overview: sales, top dishes, branch comparison and what is happening right now. */
export default function DashboardPage() {
  const branches = useApi(fetchBranches, 'branches')
  const [branchId, setBranchId] = useState<number | null>(null) // null = all branches
  const [days, setDays] = useState(7)
  const { data, error, refresh } = useLiveData(() => fetchDashboard(days, branchId ?? undefined), `dash:${days}:${branchId}`, null)

  // The "right now" numbers should stay fresh without anyone pressing a button.
  useEffect(() => {
    const id = setInterval(refresh, 30_000)
    return () => clearInterval(id)
  }, [refresh])

  const maxRevenue = Math.max(1, ...(data?.daily.map((d) => d.revenue) ?? [1]))
  const maxQty = Math.max(1, ...(data?.topDishes.map((d) => d.quantity) ?? [1]))
  const scope = branchId ? branches.data?.find((b) => b.id === branchId)?.name : 'All branches'

  return (
    <div>
      <div className="flex flex-wrap items-center gap-3">
        <h1 className="text-2xl font-bold">Dashboard</h1>
        <label className="text-sm">Branch{' '}
          <select id="dash-branch" value={branchId ?? ''} onChange={(e) => setBranchId(e.target.value ? Number(e.target.value) : null)}
            className="rounded-lg border border-gray-300 px-2 py-1">
            <option value="">All branches</option>
            {branches.data?.map((b) => <option key={b.id} value={b.id}>{b.name}</option>)}
          </select>
        </label>
        <label className="text-sm">Period{' '}
          <select id="dash-days" value={days} onChange={(e) => setDays(Number(e.target.value))} className="rounded-lg border border-gray-300 px-2 py-1">
            <option value={7}>Last 7 days</option>
            <option value={14}>Last 14 days</option>
            <option value={30}>Last 30 days</option>
          </select>
        </label>
        <button type="button" onClick={refresh} className="rounded border border-gray-300 px-2 py-1 text-sm hover:bg-gray-50">Refresh</button>
      </div>
      {error && <p role="alert" id="dash-error" className="mt-3 rounded-lg bg-red-50 p-3 text-red-700">{error}</p>}

      {data && (
        <>
          <section aria-label="Key numbers" className="mt-4 grid grid-cols-2 gap-3 lg:grid-cols-3">
            <Kpi id="kpi-orders-today" label="Orders today" value={String(data.kpis.ordersToday)} hint={scope} />
            <Kpi id="kpi-revenue-today" label="Revenue today" value={formatPrice(data.kpis.revenueToday)} hint={scope} />
            <Kpi id="kpi-revenue-range" label={`Revenue, last ${data.days} days`} value={formatPrice(data.kpis.revenueInRange)} hint={`${data.kpis.ordersInRange} orders`} />
            <Kpi id="kpi-aov" label="Average order" value={formatPrice(data.kpis.averageOrderValue)} />
            <Kpi id="kpi-active" label="In the kitchen now" value={String(data.kpis.activeOrders)} hint="paid, not yet handed over" />
            <Kpi id="kpi-staff" label="Staff clocked in" value={String(data.kpis.staffClockedIn)} />
          </section>

          <section aria-labelledby="daily-h" className="card-3d mt-6 rounded-xl border border-gray-200 p-4">
            <h2 id="daily-h" className="text-xl font-semibold">Daily revenue</h2>
            <div id="daily-chart" role="img" aria-label={`Bar chart of daily revenue for the last ${data.days} days; the same numbers are in the table below.`}
              className="mt-4 flex h-48 items-end gap-1 sm:gap-2">
              {data.daily.map((d) => (
                <div key={d.date} className="flex h-full flex-1 flex-col items-center justify-end" title={`${shortDay(d.date)}: ${formatPrice(d.revenue)} from ${d.orders} orders`}>
                  <span className="mb-1 text-[10px] text-gray-600">{d.revenue > 0 ? formatPrice(d.revenue) : ''}</span>
                  <div className="w-full rounded-t bg-orange-500" style={{ height: `${Math.max(2, (d.revenue / maxRevenue) * 100)}%` }} />
                  <span className="mt-1 text-[10px] text-gray-500">{shortDay(d.date)}</span>
                </div>
              ))}
            </div>
            <details className="mt-3 text-sm">
              <summary className="cursor-pointer text-orange-700">Show as a table</summary>
              <table className="mt-2 w-full text-left">
                <thead><tr><th className="py-1">Day</th><th>Orders</th><th>Revenue</th></tr></thead>
                <tbody>
                  {data.daily.map((d) => <tr key={d.date} className="border-t border-gray-200"><td className="py-1">{shortDay(d.date)}</td><td>{d.orders}</td><td>{formatPrice(d.revenue)}</td></tr>)}
                </tbody>
              </table>
            </details>
          </section>

          <div className="mt-6 grid gap-6 lg:grid-cols-2">
            <section aria-labelledby="top-h" className="card-3d rounded-xl border border-gray-200 p-4">
              <h2 id="top-h" className="text-xl font-semibold">Top dishes</h2>
              {data.topDishes.length === 0 && <p className="mt-2 text-gray-600">No sales in this period.</p>}
              <ol id="top-dishes" className="mt-3 space-y-3">
                {data.topDishes.map((t, i) => (
                  <li key={t.name}>
                    <p className="flex justify-between text-sm"><span>{i + 1}. {t.name}</span><span className="font-medium">{t.quantity} sold · {formatPrice(t.revenue)}</span></p>
                    <div className="mt-1 h-2 rounded bg-gray-100"><div className="h-2 rounded bg-orange-500" style={{ width: `${(t.quantity / maxQty) * 100}%` }} /></div>
                  </li>
                ))}
              </ol>
            </section>

            <section aria-labelledby="br-h" className="card-3d rounded-xl border border-gray-200 p-4">
              <h2 id="br-h" className="text-xl font-semibold">Branches</h2>
              <table id="branch-table" className="mt-3 w-full text-left text-sm">
                <thead><tr><th className="py-1">Branch</th><th>Orders</th><th>Revenue</th></tr></thead>
                <tbody>
                  {data.branches.map((b) => (
                    <tr key={b.branchId} className="border-t border-gray-200"><td className="py-1.5">{b.name}</td><td>{b.orders}</td><td>{formatPrice(b.revenue)}</td></tr>
                  ))}
                </tbody>
              </table>
              <p className="mt-2 text-xs text-gray-500">Always shows every branch for the chosen period.</p>
            </section>
          </div>
        </>
      )}
    </div>
  )
}
