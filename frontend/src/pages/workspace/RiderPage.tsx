import { useState } from 'react'
import LiveBadge from '../../components/LiveBadge'
import OrderChat from '../../components/OrderChat'
import OrderStatusBadge from '../../components/OrderStatusBadge'
import { fetchRiderBoard, riderAction } from '../../lib/api'
import { formatPrice } from '../../lib/money'
import type { RiderBoard, RiderDelivery } from '../../lib/types'
import { useLiveData } from '../../lib/useLiveData'

const button = 'btn-3d mt-3 w-full rounded-lg bg-orange-600 py-2 font-medium text-white hover:bg-orange-700 disabled:opacity-60'

/** The rider's phone screen: take a delivery, pick it up once the kitchen has finished, mark it delivered. */
export default function RiderPage() {
  const [busy, setBusy] = useState<number | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)
  const { data, error, connected, refresh } = useLiveData<RiderBoard>(fetchRiderBoard, 'rider', '/api/rider/stream')

  async function act(id: number, action: 'accept' | 'picked-up' | 'delivered') {
    setBusy(id)
    setActionError(null)
    try {
      await riderAction(id, action)
    } catch (e) {
      setActionError(e instanceof Error ? e.message : 'Could not update the delivery')
    } finally {
      setBusy(null)
      refresh()
    }
  }

  const card = (d: RiderDelivery) => (
    <li key={d.id}>
      <article id={`delivery-${d.id}`} className="card-3d rounded-xl border border-gray-200 p-4">
        <p className="flex items-center justify-between font-semibold">
          <span>Order #{d.id}</span>
          <OrderStatusBadge status={d.status} />
        </p>
        <p className="mt-2 text-lg">{d.address}</p>
        {d.phone && <p><a href={`tel:${d.phone}`} className="text-orange-700 underline">{d.phone}</a></p>}
        <p className="mt-1 text-sm text-gray-600">
          {d.items.map((i) => `${i.quantity}× ${i.name}`).join(', ')} · {formatPrice(d.total)} · {d.branchName}
        </p>
        {!d.mine && (
          <button type="button" className={button} disabled={busy === d.id} onClick={() => void act(d.id, 'accept')}>
            Accept delivery
          </button>
        )}
        {d.mine && d.status === 'READY' && (
          <button type="button" className={button} disabled={busy === d.id} onClick={() => void act(d.id, 'picked-up')}>
            I have picked it up
          </button>
        )}
        {d.mine && d.status === 'OUT_FOR_DELIVERY' && (
          <button type="button" className={button} disabled={busy === d.id} onClick={() => void act(d.id, 'delivered')}>
            Delivered
          </button>
        )}
        {d.mine && (d.status === 'PAID' || d.status === 'PREPARING') && (
          <p className="mt-2 text-sm text-gray-600">The kitchen is still working on it.</p>
        )}
        {d.mine && <OrderChat orderId={d.id} viewer="staff" />}
      </article>
    </li>
  )

  const shown = actionError ?? error
  return (
    <div className="mx-auto max-w-3xl">
      <div className="flex items-center gap-3">
        <h1 className="text-2xl font-bold">Deliveries</h1>
        <LiveBadge connected={connected} />
      </div>
      {shown && <p role="alert" className="mt-3 rounded-lg bg-red-50 p-3 text-red-700">{shown}</p>}

      <h2 className="mt-5 text-lg font-semibold">My deliveries</h2>
      {data && data.mine.length === 0 && <p className="mt-2 text-sm text-gray-600">You have no delivery at the moment.</p>}
      <ul className="mt-2 space-y-3">{data?.mine.map(card)}</ul>

      <h2 className="mt-8 text-lg font-semibold">Waiting for a rider</h2>
      {data && data.open.length === 0 && <p className="mt-2 text-sm text-gray-600">Nothing is waiting.</p>}
      <ul className="mt-2 space-y-3">{data?.open.map(card)}</ul>
    </div>
  )
}
