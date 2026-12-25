import { Link, useParams } from 'react-router-dom'
import OrderStatusBadge from '../components/OrderStatusBadge'
import StatusMessage from '../components/StatusMessage'
import { fetchOrder } from '../lib/api'
import { formatDateTime } from '../lib/format'
import { formatPrice } from '../lib/money'
import { useApi } from '../lib/useApi'

export default function OrderDetailPage() {
  const { id } = useParams()
  const { data: order, loading, error } = useApi(() => fetchOrder(Number(id)), `order:${id}`)

  return (
    <div className="max-w-xl">
      <p className="text-sm">
        <Link to="/orders" className="text-orange-700 hover:underline">← All orders</Link>
      </p>
      <StatusMessage loading={loading} error={error} />
      {order && (
        <article id="order-detail" className="mt-2">
          <div className="flex flex-wrap items-center gap-3">
            <h1 className="text-2xl font-bold">Order #{order.id}</h1>
            <OrderStatusBadge status={order.status} />
          </div>
          <p className="mt-1 text-sm text-gray-600">
            Placed {formatDateTime(order.createdAt)} · {order.branchName}
            {order.paidAt && ` · paid ${formatDateTime(order.paidAt)}`}
          </p>
          <ul className="mt-4 divide-y divide-gray-200 card-3d rounded-lg border border-gray-200">
            {order.items.map((l) => (
              <li key={`${l.menuItemId}`} className="flex justify-between p-3 text-sm">
                <span>{l.quantity} × {l.name}</span>
                <span>{formatPrice(l.lineTotal)}</span>
              </li>
            ))}
          </ul>
          <p className="mt-3 text-right text-lg font-semibold">Total {formatPrice(order.total)}</p>
        </article>
      )}
    </div>
  )
}
