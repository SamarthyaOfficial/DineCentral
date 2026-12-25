import { useState } from 'react'
import { useAuth } from '../../auth/AuthProvider'
import BranchPicker from '../../components/BranchPicker'
import LiveBadge from '../../components/LiveBadge'
import OrderChat from '../../components/OrderChat'
import { completeCounterOrder, fetchCounterOrders } from '../../lib/api'
import type { KitchenOrder } from '../../lib/types'
import { useLiveData } from '../../lib/useLiveData'
import { useManagerBranch } from '../../lib/useManagerBranch'

/** The counter: food that is ready, waiting to be handed to its customer. Updates live. */
export default function CounterPage() {
  const { user } = useAuth()
  const isManager = user?.role === 'MANAGER'
  const [picked, setPicked] = useManagerBranch(isManager)
  const [actionError, setActionError] = useState<string | null>(null)
  const [busy, setBusy] = useState<number | null>(null)

  const branchParam = isManager ? (picked ?? undefined) : undefined
  const ready = !isManager || picked !== null
  const query = branchParam ? `?branchId=${branchParam}` : ''

  const { data: orders, error, connected, refresh } = useLiveData<KitchenOrder[]>(
    () => (ready ? fetchCounterOrders(branchParam) : Promise.resolve([])),
    `counter:${branchParam ?? 'own'}:${ready}`,
    ready ? `/api/counter/stream${query}` : null,
  )

  async function handOver(o: KitchenOrder) {
    setBusy(o.id)
    setActionError(null)
    try {
      await completeCounterOrder(o.id)
      refresh()
    } catch (e) {
      setActionError(e instanceof Error ? e.message : 'Could not update the order')
    } finally {
      setBusy(null)
    }
  }

  const shownError = actionError ?? error
  return (
    <div>
      <div className="flex flex-wrap items-center gap-3">
        <h1 className="text-2xl font-bold">Counter</h1>
        <LiveBadge connected={connected} />
        {isManager && <BranchPicker value={picked} onChange={setPicked} />}
      </div>
      {shownError && <p role="alert" id="counter-error" className="mt-3 rounded-lg bg-red-50 p-3 text-red-700">{shownError}</p>}
      {orders !== null && orders.length === 0 && (
        <p id="counter-empty" className="mt-4 text-gray-600">No orders waiting for pick-up.</p>
      )}
      <ul className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
        {orders?.map((o) => (
          <li key={o.id}>
            <article id={`counter-order-${o.id}`} className="card-3d rounded-xl border border-gray-200 p-4">
              <p className="text-lg font-semibold">Order #{o.id}</p>
              <ul className="mt-2 space-y-1">
                {o.items.map((i) => (
                  <li key={i.name}><strong>{i.quantity}×</strong> {i.name}</li>
                ))}
              </ul>
              <OrderChat orderId={o.id} viewer="staff" />
              {o.fulfilmentType === 'DELIVERY' ? (
                <p className="mt-3 text-sm font-medium text-orange-700">🛵 Delivery: hand it to the rider</p>
              ) : (
              <button type="button" data-track="counter-complete" disabled={busy === o.id} onClick={() => void handOver(o)}
                className="btn-3d mt-3 w-full rounded-lg bg-orange-600 py-2 font-medium text-white hover:bg-orange-700 disabled:opacity-60">
                Handed to customer
              </button>
              )}
            </article>
          </li>
        ))}
      </ul>
    </div>
  )
}
