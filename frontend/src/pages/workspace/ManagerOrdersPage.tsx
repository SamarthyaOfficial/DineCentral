import { useState } from 'react'
import OrderStatusBadge from '../../components/OrderStatusBadge'
import StatusMessage from '../../components/StatusMessage'
import { fetchBranches, fetchOrderHistory } from '../../lib/api'
import { formatDateTime } from '../../lib/format'
import { formatPrice } from '../../lib/money'
import type { OrderStatus } from '../../lib/types'
import { useApi } from '../../lib/useApi'

const STATUSES: { value: OrderStatus; label: string }[] = [
  { value: 'PENDING_PAYMENT', label: 'Not paid' },
  { value: 'PAID', label: 'Paid' },
  { value: 'PREPARING', label: 'Being prepared' },
  { value: 'READY', label: 'Ready' },
  { value: 'OUT_FOR_DELIVERY', label: 'Out for delivery' },
  { value: 'COMPLETED', label: 'Completed' },
  { value: 'CANCELLED', label: 'Cancelled' },
]
const select = 'rounded-lg border border-gray-300 bg-transparent px-3 py-2'
const pageButton = 'rounded-lg border border-gray-300 px-4 py-2 hover:bg-gray-50 disabled:opacity-50'

/** Every order the restaurant has ever received, newest first. */
export default function ManagerOrdersPage() {
  const [branchId, setBranchId] = useState<number | undefined>()
  const [status, setStatus] = useState<OrderStatus | ''>('')
  const [page, setPage] = useState(0)
  const branches = useApi(fetchBranches, 'branches')
  const history = useApi(
    () => fetchOrderHistory({ branchId, status: status || undefined, page }),
    `history:${branchId ?? 'all'}:${status}:${page}`,
  )
  const data = history.data

  return (
    <div>
      <h1 className="text-2xl font-bold">Order history</h1>
      <div className="mt-3 flex flex-wrap gap-3">
        <label className="flex items-center gap-2 text-sm">
          Branch
          <select className={select} value={branchId ?? ''}
            onChange={(e) => { setBranchId(e.target.value ? Number(e.target.value) : undefined); setPage(0) }}>
            <option value="">All branches</option>
            {branches.data?.map((b) => <option key={b.id} value={b.id}>{b.name}</option>)}
          </select>
        </label>
        <label className="flex items-center gap-2 text-sm">
          Status
          <select className={select} value={status}
            onChange={(e) => { setStatus(e.target.value as OrderStatus | ''); setPage(0) }}>
            <option value="">Any status</option>
            {STATUSES.map((s) => <option key={s.value} value={s.value}>{s.label}</option>)}
          </select>
        </label>
      </div>

      <StatusMessage loading={history.loading} error={history.error} />
      {data && data.totalOrders === 0 && <p className="mt-4 text-gray-600">No orders match.</p>}
      {data && data.totalOrders > 0 && (
        <>
          <div className="mt-4 overflow-x-auto rounded-xl border border-gray-200">
            <table className="w-full text-left text-sm">
              <caption className="sr-only">Orders, newest first</caption>
              <thead className="border-b border-gray-200">
                <tr>
                  {['Order', 'Placed', 'Customer', 'Branch', 'Items', 'Status', 'Total'].map((h) => (
                    <th key={h} scope="col" className="px-3 py-2 font-semibold">{h}</th>
                  ))}
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-200">
                {data.orders.map((o) => (
                  <tr key={o.id}>
                    <td className="px-3 py-2 font-medium">#{o.id}</td>
                    <td className="whitespace-nowrap px-3 py-2">{formatDateTime(o.createdAt)}</td>
                    <td className="px-3 py-2">{o.customerName}</td>
                    <td className="px-3 py-2">{o.branchName}</td>
                    <td className="px-3 py-2">{o.items.map((i) => `${i.quantity}× ${i.name}`).join(', ')}</td>
                    <td className="px-3 py-2"><OrderStatusBadge status={o.status} /></td>
                    <td className="px-3 py-2 text-right font-medium">{formatPrice(o.total)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="mt-3 flex flex-wrap items-center gap-3 text-sm">
            <button type="button" className={pageButton} disabled={page === 0} onClick={() => setPage(page - 1)}>Newer</button>
            <span>Page {data.page + 1} of {data.totalPages} · {data.totalOrders} orders</span>
            <button type="button" className={pageButton} disabled={page + 1 >= data.totalPages} onClick={() => setPage(page + 1)}>Older</button>
          </div>
        </>
      )}
    </div>
  )
}
