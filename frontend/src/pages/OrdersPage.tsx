import { Link } from 'react-router-dom'
import OrderStatusBadge from '../components/OrderStatusBadge'
import StatusMessage from '../components/StatusMessage'
import { fetchOrders } from '../lib/api'
import { formatDateTime } from '../lib/format'
import { formatPrice } from '../lib/money'
import { useApi } from '../lib/useApi'

export default function OrdersPage() {
  const { data, loading, error } = useApi(fetchOrders, 'orders')
  return (
    <div>
      <h1 className="text-2xl font-bold">Your orders</h1>
      <StatusMessage loading={loading} error={error} />
      {data && data.length === 0 && (
        <p id="orders-empty" className="mt-3 text-gray-600">
          No orders yet. <Link to="/menu" className="text-orange-700 underline">Browse the menu</Link>.
        </p>
      )}
      <ul className="mt-4 space-y-3">
        {data?.map((o) => (
          <li key={o.id}>
            <article id={`order-${o.id}`} className="flex flex-wrap items-center justify-between gap-2 card-3d rounded-lg border border-gray-200 p-4">
              <div>
                <Link to={`/orders/${o.id}`} data-track="order-link" className="font-semibold hover:underline">
                  Order #{o.id}
                </Link>
                <p className="text-sm text-gray-600">{formatDateTime(o.createdAt)} · {o.branchName}</p>
              </div>
              <div className="flex items-center gap-3">
                <OrderStatusBadge status={o.status} />
                <span className="font-medium">{formatPrice(o.total)}</span>
              </div>
            </article>
          </li>
        ))}
      </ul>
    </div>
  )
}
