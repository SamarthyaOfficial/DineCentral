import { useEffect, useRef } from 'react'
import { Link, useParams } from 'react-router-dom'
import LiveBadge from '../components/LiveBadge'
import OrderChat from '../components/OrderChat'
import OrderProgress from '../components/OrderProgress'
import OrderStatusBadge from '../components/OrderStatusBadge'
import StatusMessage from '../components/StatusMessage'
import { fetchOrder } from '../lib/api'
import { formatDateTime } from '../lib/format'
import { formatPrice } from '../lib/money'
import { track } from '../lib/track'
import type { Order } from '../lib/types'
import { useLiveData } from '../lib/useLiveData'

/** Order details with LIVE tracking: the progress bar moves by itself as the kitchen works. */
export default function OrderDetailPage() {
  const { id } = useParams()
  const orderId = Number(id)
  const tracked = useRef(false)

  // Follow the live stream only while the order is still in progress.
  const { data: order, error, connected } = useLiveData<Order>(
    () => fetchOrder(orderId),
    `order:${orderId}`,
    (o) => (o && (o.status === 'COMPLETED' || o.status === 'CANCELLED') ? null : `/api/orders/${orderId}/stream`),
  )

  useEffect(() => {
    if (order && !tracked.current) {
      tracked.current = true
      track('order_tracking_viewed', { order_id: order.id })
    }
  }, [order])

  const finished = order?.status === 'COMPLETED' || order?.status === 'CANCELLED'

  return (
    <div className="max-w-xl">
      <p className="text-sm">
        <Link to="/orders" className="text-orange-700 hover:underline">← All orders</Link>
      </p>
      <StatusMessage loading={!order && !error} error={error} />
      {order && (
        <article id="order-detail" className="mt-2">
          <div className="flex flex-wrap items-center gap-3">
            <h1 className="text-2xl font-bold">Order #{order.id}</h1>
            <OrderStatusBadge status={order.status} />
            {!finished && <LiveBadge connected={connected} />}
          </div>
          <p className="mt-1 text-sm text-gray-600">
            Placed {formatDateTime(order.createdAt)} · {order.branchName}
            {order.paidAt && ` · paid ${formatDateTime(order.paidAt)}`}
          </p>
          <OrderProgress status={order.status} />
          <ul className="mt-4 divide-y divide-gray-200 rounded-lg border border-gray-200">
            {order.items.map((l) => (
              <li key={`${l.menuItemId}`} className="flex justify-between p-3 text-sm">
                <span>{l.quantity} × {l.name}</span>
                <span>{formatPrice(l.lineTotal)}</span>
              </li>
            ))}
          </ul>
          <p className="mt-3 text-right text-lg font-semibold">Total {formatPrice(order.total)}</p>
          {/* Chat opens once the order is paid; after hand-over it stays readable but closed. */}
          {order.status !== 'PENDING_PAYMENT' && order.status !== 'CANCELLED' && (
            <OrderChat orderId={order.id} viewer="customer" connectWhenClosed />
          )}
        </article>
      )}
    </div>
  )
}
