import { useEffect, useRef } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { useCart } from '../cart/CartProvider'
import StatusMessage from '../components/StatusMessage'
import { confirmPayment } from '../lib/api'
import { formatPrice } from '../lib/money'
import { track } from '../lib/track'
import { useApi } from '../lib/useApi'

/**
 * The payment provider sends the browser back here. We do NOT trust the URL alone: we send the
 * session reference to OUR server, which asks the provider whether it was really paid.
 */
export default function CheckoutSuccessPage() {
  const [params] = useSearchParams()
  const orderId = Number(params.get('order'))
  const reference = params.get('session_id') ?? ''
  const cart = useCart()
  const tracked = useRef(false) // StrictMode runs effects twice in dev; track only once

  const { data: order, loading, error } = useApi(
    () => confirmPayment(orderId, reference),
    `confirm:${orderId}:${reference}`,
  )

  useEffect(() => {
    if (order && order.status !== 'PENDING_PAYMENT' && !tracked.current) {
      tracked.current = true
      cart.clear()
      track('order_placed', { order_id: order.id, total: order.total })
    }
  }, [order, cart])

  return (
    <div className="mx-auto max-w-2xl">
      <h1 className="text-2xl font-bold">Payment</h1>
      <StatusMessage loading={loading} error={error} />
      {order && (
        <div id="order-confirmation" className="mt-4 card-3d rounded-lg border border-green-200 bg-green-50 p-4">
          <p className="font-semibold text-green-800">Thank you! Your order #{order.id} is paid.</p>
          <p className="mt-1 text-sm">Total {formatPrice(order.total)} · pick up at {order.branchName}</p>
          <p className="mt-3">
            <Link to={`/orders/${order.id}`} data-track="view-order" className="text-orange-700 underline">
              View your order
            </Link>
          </p>
        </div>
      )}
    </div>
  )
}
