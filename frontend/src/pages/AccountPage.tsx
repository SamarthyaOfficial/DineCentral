import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../auth/AuthProvider'
import Avatar from '../components/Avatar'
import OrderStatusBadge from '../components/OrderStatusBadge'
import StatusMessage from '../components/StatusMessage'
import { changePassword, fetchOrders, renameMe } from '../lib/api'
import { loadSession, saveSession } from '../lib/authStore'
import { formatDateTime } from '../lib/format'
import { formatPrice } from '../lib/money'
import { roleLabel } from '../lib/roles'
import { useApi } from '../lib/useApi'

const RECENT = 5
const input = 'mt-1 w-full rounded-lg border border-gray-300 px-3 py-2'
const button = 'btn-3d rounded-lg bg-orange-600 px-4 py-2 font-medium text-white hover:bg-orange-700 disabled:opacity-60'

/** The signed-in person's own page: who they are, their recent orders, and changes to their account. */
export default function AccountPage() {
  const { user, signOut } = useAuth()
  const orders = useApi(fetchOrders, 'orders')
  const [name, setName] = useState(user?.fullName ?? '')
  const [current, setCurrent] = useState('')
  const [next, setNext] = useState('')
  const [message, setMessage] = useState<{ ok: boolean; text: string } | null>(null)

  if (!user) return null // the route is protected; this is only for the instant after signing out

  async function run(action: () => Promise<void>, success: string) {
    setMessage(null)
    try {
      await action()
      setMessage({ ok: true, text: success })
    } catch (e) {
      setMessage({ ok: false, text: e instanceof Error ? e.message : 'Something went wrong' })
    }
  }

  const saveName = () =>
    run(async () => {
      const updated = await renameMe(name.trim())
      const session = loadSession()
      if (session) saveSession({ ...session, user: updated }) // so the header shows the new initial at once
    }, 'Name updated')

  const savePassword = () =>
    run(async () => {
      await changePassword(current, next)
      setCurrent('')
      setNext('')
    }, 'Password changed')

  return (
    <div className="mx-auto max-w-4xl">
      <header className="flex flex-wrap items-center gap-4">
        <Avatar name={user.fullName} size={72} />
        <div>
          <h1 className="text-2xl font-bold">{user.fullName}</h1>
          <p className="text-gray-600">{user.email} · {roleLabel(user.role)}</p>
        </div>
        <button type="button" id="nav-logout" data-track="nav-logout" onClick={signOut}
          className="ml-auto rounded-lg border border-gray-300 px-4 py-2 hover:bg-gray-50">
          Log out
        </button>
      </header>

      {message && (
        <p role={message.ok ? 'status' : 'alert'}
          className={`mt-4 rounded-lg p-3 ${message.ok ? 'bg-green-50 text-green-700' : 'bg-red-50 text-red-700'}`}>
          {message.text}
        </p>
      )}

      <section aria-labelledby="history-h" className="mt-8">
        <div className="flex items-baseline justify-between">
          <h2 id="history-h" className="text-xl font-semibold">Order history</h2>
          <Link to="/orders" className="text-orange-700 underline">See all orders</Link>
        </div>
        <StatusMessage loading={orders.loading} error={orders.error} />
        {orders.data?.length === 0 && <p className="mt-3 text-gray-600">No orders yet.</p>}
        <ul className="mt-3 space-y-2">
          {orders.data?.slice(0, RECENT).map((o) => (
            <li key={o.id} className="card-3d flex flex-wrap items-center justify-between gap-2 rounded-lg border border-gray-200 p-3">
              <div className="min-w-0">
                <Link to={`/orders/${o.id}`} className="font-semibold hover:underline">Order #{o.id}</Link>
                <p className="text-sm text-gray-600">
                  {formatDateTime(o.createdAt)} · {o.items.map((i) => `${i.quantity}× ${i.name}`).join(', ')}
                </p>
              </div>
              <div className="flex items-center gap-3">
                <OrderStatusBadge status={o.status} />
                <span className="font-medium">{formatPrice(o.total)}</span>
              </div>
            </li>
          ))}
        </ul>
      </section>

      <div className="mt-8 grid gap-6 sm:grid-cols-2">
        <form onSubmit={(e) => { e.preventDefault(); void saveName() }} className="card-3d rounded-xl border border-gray-200 p-4">
          <h2 className="text-lg font-semibold">Your name</h2>
          <label htmlFor="account-name" className="mt-3 block text-sm">Full name</label>
          <input id="account-name" required maxLength={100} value={name} onChange={(e) => setName(e.target.value)} className={input} />
          <button type="submit" className={`mt-3 ${button}`} disabled={!name.trim() || name.trim() === user.fullName}>Save name</button>
        </form>

        {user.googleLinked ? (
          <section className="card-3d rounded-xl border border-gray-200 p-4">
            <h2 className="text-lg font-semibold">Sign-in</h2>
            <p className="mt-3 text-sm text-gray-600">You sign in with Google, so there is no password to manage here.</p>
          </section>
        ) : (
        <form onSubmit={(e) => { e.preventDefault(); void savePassword() }} className="card-3d rounded-xl border border-gray-200 p-4">
          <h2 className="text-lg font-semibold">Password</h2>
          <label htmlFor="account-current" className="mt-3 block text-sm">Current password</label>
          <input id="account-current" type="password" autoComplete="current-password" required value={current}
            onChange={(e) => setCurrent(e.target.value)} className={input} />
          <label htmlFor="account-new" className="mt-3 block text-sm">New password (8 characters or more)</label>
          <input id="account-new" type="password" autoComplete="new-password" required minLength={8} maxLength={72} value={next}
            onChange={(e) => setNext(e.target.value)} className={input} />
          <button type="submit" className={`mt-3 ${button}`} disabled={!current || next.length < 8}>Change password</button>
        </form>
        )}
      </div>
    </div>
  )
}
