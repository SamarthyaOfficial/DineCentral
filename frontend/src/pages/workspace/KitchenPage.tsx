import { useState } from 'react'
import { useAuth } from '../../auth/AuthProvider'
import BranchPicker from '../../components/BranchPicker'
import LiveBadge from '../../components/LiveBadge'
import OrderChat from '../../components/OrderChat'
import { fetchKitchenOrders, moveKitchenOrder } from '../../lib/api'
import type { KitchenOrder, OrderStatus } from '../../lib/types'
import { useLiveData } from '../../lib/useLiveData'
import { useManagerBranch } from '../../lib/useManagerBranch'
import { minutesAgo, useNow } from '../../lib/useNow'

const COLUMNS: { status: OrderStatus; title: string; next?: { to: 'PREPARING' | 'READY' | 'COMPLETED'; label: string } }[] = [
  { status: 'PAID', title: 'New', next: { to: 'PREPARING', label: 'Start preparing' } },
  { status: 'PREPARING', title: 'Preparing', next: { to: 'READY', label: 'Mark ready' } },
  { status: 'READY', title: 'Ready for pick-up', next: { to: 'COMPLETED', label: 'Collected by customer' } },
]

/**
 * The kitchen display. New paid orders appear by themselves (live stream); cooks tap to move an order
 * along. The server decides what is allowed; this screen just shows the queue and sends the taps.
 */
export default function KitchenPage() {
  const { user } = useAuth()
  const isManager = user?.role === 'MANAGER'
  const [picked, setPicked] = useManagerBranch(isManager)
  const [actionError, setActionError] = useState<string | null>(null)
  const [busy, setBusy] = useState<number | null>(null)
  const now = useNow()
  // Orders where the customer wrote and we have not opened the chat yet (shown as a badge on the card).
  const [waiting, setWaiting] = useState<Set<number>>(new Set())

  // Kitchen staff always work with their own branch (the server knows it); managers choose one.
  const branchParam = isManager ? (picked ?? undefined) : undefined
  const ready = !isManager || picked !== null
  const query = branchParam ? `?branchId=${branchParam}` : ''

  const { data: orders, error, connected, refresh } = useLiveData<KitchenOrder[]>(
    () => (ready ? fetchKitchenOrders(branchParam) : Promise.resolve([])),
    `kitchen:${branchParam ?? 'own'}:${ready}`,
    ready ? `/api/kitchen/stream${query}` : null,
    (e) => {
      if (e.senderRole === 'CUSTOMER') setWaiting((w) => new Set(w).add(e.orderId))
    },
  )

  async function move(order: KitchenOrder, to: 'PREPARING' | 'READY' | 'COMPLETED') {
    setBusy(order.id)
    setActionError(null)
    try {
      await moveKitchenOrder(order.id, to)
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
        <h1 className="text-2xl font-bold">Kitchen display</h1>
        <LiveBadge connected={connected} />
        {isManager && <BranchPicker value={picked} onChange={setPicked} />}
      </div>

      {shownError && <p role="alert" id="kitchen-error" className="mt-3 rounded-lg bg-red-50 p-3 text-red-700">{shownError}</p>}

      <div className="mt-4 grid gap-4 md:grid-cols-3">
        {COLUMNS.map((col) => {
          const list = (orders ?? []).filter((o) => o.status === col.status)
          return (
            <section key={col.status} id={`col-${col.status.toLowerCase()}`} aria-labelledby={`h-${col.status}`}
              className="card-3d rounded-xl border border-gray-200 p-3">
              <h2 id={`h-${col.status}`} className="flex items-center justify-between text-lg font-semibold">
                {col.title}
                <span className="rounded-full bg-gray-100 px-2 text-sm">{list.length}</span>
              </h2>
              {orders !== null && list.length === 0 && <p className="mt-3 text-sm text-gray-500">Nothing here.</p>}
              <ul className="mt-3 space-y-3">
                {list.map((o) => (
                  <li key={o.id}>
                    <article id={`kitchen-order-${o.id}`} className="rounded-lg border border-gray-200 p-3">
                      <p className="flex justify-between font-semibold">
                        <span>
                          Order #{o.id}
                          {waiting.has(o.id) && (
                            <span id={`chat-waiting-${o.id}`} className="ml-2 rounded-full bg-orange-600 px-2 py-0.5 text-xs font-normal text-white">
                              💬 new message
                            </span>
                          )}
                        </span>
                        <span className="text-xs font-normal text-gray-500">{minutesAgo(o.paidAt, now)}</span>
                      </p>
                      <ul className="mt-2 space-y-1">
                        {o.items.map((i) => (
                          <li key={i.name} className="text-lg"><strong>{i.quantity}×</strong> {i.name}</li>
                        ))}
                      </ul>
                      <OrderChat orderId={o.id} viewer="staff"
                        onOpen={() => setWaiting((w) => { const n = new Set(w); n.delete(o.id); return n })} />
                      {o.fulfilmentType === 'DELIVERY' && (
                        <p className="mt-2 text-sm font-medium text-orange-700">
                          🛵 Delivery{o.status === 'READY' ? ': waiting for the rider' : ''}
                        </p>
                      )}
                      {col.next && !(col.next.to === 'COMPLETED' && o.fulfilmentType === 'DELIVERY') && (
                        <button type="button" data-track="kitchen-advance" disabled={busy === o.id}
                          onClick={() => void move(o, col.next!.to)}
                          className="btn-3d mt-3 w-full rounded-lg bg-orange-600 py-2 font-medium text-white hover:bg-orange-700 disabled:opacity-60">
                          {col.next.label}
                        </button>
                      )}
                    </article>
                  </li>
                ))}
              </ul>
            </section>
          )
        })}
      </div>
    </div>
  )
}
