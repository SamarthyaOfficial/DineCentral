import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useCart } from '../cart/CartProvider'
import StatusMessage from '../components/StatusMessage'
import { createOrder, fetchBranches, fetchConfig, startCheckout } from '../lib/api'
import { formatPrice } from '../lib/money'
import { track } from '../lib/track'
import { useApi } from '../lib/useApi'

export default function CheckoutPage() {
  const cart = useCart()
  const branches = useApi(fetchBranches, 'branches')
  const [branchId, setBranchId] = useState<number | null>(null)
  const config = useApi(fetchConfig, 'config')
  const [how, setHow] = useState<'PICKUP' | 'DELIVERY'>('PICKUP')
  const [address, setAddress] = useState('')
  const [phone, setPhone] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const delivering = how === 'DELIVERY'
  const fee = delivering ? (config.data?.deliveryFee ?? 0) : 0
  const incomplete = delivering && (address.trim().length < 10 || phone.trim().length < 7)

  // Default to the first branch until the user picks one.
  const selectedBranch = branchId ?? branches.data?.[0]?.id ?? null

  if (cart.lines.length === 0) {
    return (
      <div>
        <h1 className="text-2xl font-bold">Checkout</h1>
        <p id="checkout-empty" className="mt-3 text-gray-600">
          Your cart is empty. <Link to="/menu" className="text-orange-700 underline">Browse the menu</Link>.
        </p>
      </div>
    )
  }

  async function pay() {
    if (selectedBranch === null) return
    setBusy(true)
    setError(null)
    try {
      // 1. Create the order. We send ONLY ids + quantities; the server prices everything.
      const order = await createOrder({
        branchId: selectedBranch,
        items: cart.lines.map((l) => ({ menuItemId: l.itemId, quantity: l.quantity })),
        ...(delivering ? { delivery: { address: address.trim(), phone: phone.trim() } } : {}),
      })
      track('payment_submitted', { total: order.total })
      // 2. Ask the server for a payment page, then send the browser there.
      const checkout = await startCheckout(order.id)
      window.location.assign(checkout.checkoutUrl)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not start checkout')
      setBusy(false)
    }
  }

  return (
    <div className="mx-auto max-w-2xl">
      <h1 className="text-2xl font-bold">Checkout</h1>

      <section aria-labelledby="summary-heading" className="mt-4">
        <h2 id="summary-heading" className="font-semibold">Order summary</h2>
        <ul className="mt-2 divide-y divide-gray-200 card-3d rounded-lg border border-gray-200">
          {cart.lines.map((l) => (
            <li key={l.itemId} className="flex justify-between p-3 text-sm">
              <span>{l.quantity} × {l.name}</span>
              <span>{formatPrice(l.price * l.quantity)}</span>
            </li>
          ))}
        </ul>
        <p className="mt-2 text-right text-lg font-semibold" id="checkout-total">
          Estimated total: {formatPrice(cart.total + fee)}
        </p>
        {delivering && <p className="text-right text-sm text-gray-600">Includes delivery fee {formatPrice(fee)}</p>}
        <p className="text-right text-xs text-gray-500">The final total is calculated by our server.</p>
      </section>

      <fieldset className="mt-6">
        <legend className="font-semibold">How would you like it?</legend>
        <div className="mt-2 grid grid-cols-2 gap-3">
          {([['PICKUP', 'Pick up', 'Collect it at the branch'], ['DELIVERY', 'Home delivery', 'A rider brings it to you']] as const).map(
            ([value, title, text]) => (
              <label key={value} className={`cursor-pointer rounded-lg border p-3 has-[:focus-visible]:ring-2 has-[:focus-visible]:ring-orange-500 ${
                how === value ? 'border-orange-600 bg-orange-50' : 'border-gray-300'
              }`}>
                <input type="radio" name="how" className="sr-only" checked={how === value} onChange={() => setHow(value)} />
                <span className="block font-medium">{title}</span>
                <span className="block text-sm text-gray-600">{text}</span>
              </label>
            ),
          )}
        </div>
        {delivering && (
          <div className="mt-3 space-y-3">
            <label className="block text-sm">
              Delivery address
              <textarea id="delivery-address" value={address} onChange={(e) => setAddress(e.target.value)} rows={2} maxLength={250}
                autoComplete="street-address" placeholder="Flat, building, street, area, city, postcode"
                className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2" />
            </label>
            <label className="block text-sm">
              Phone number
              <input id="delivery-phone" type="tel" value={phone} onChange={(e) => setPhone(e.target.value)} maxLength={20}
                autoComplete="tel" className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-2" />
            </label>
          </div>
        )}
      </fieldset>

      <section aria-labelledby="branch-heading" className="mt-6">
        <h2 id="branch-heading" className="font-semibold">{delivering ? 'Cooked at' : 'Pick-up branch'}</h2>
        <StatusMessage loading={branches.loading} error={branches.error} />
        {branches.data && (
          <div className="mt-2">
            <label htmlFor="branch-select" className="sr-only">Pick-up branch</label>
            <select id="branch-select" value={selectedBranch ?? ''} onChange={(e) => setBranchId(Number(e.target.value))}
              className="w-full rounded-lg border border-gray-300 px-3 py-2">
              {branches.data.map((b) => (
                <option key={b.id} value={b.id}>{b.name}, {b.address}</option>
              ))}
            </select>
          </div>
        )}
      </section>

      {error && (
        <p role="alert" id="checkout-error" className="mt-4 rounded-lg bg-red-50 p-3 text-red-700">{error}</p>
      )}

      <button type="button" id="pay-button" data-track="pay-button" onClick={pay}
        disabled={busy || selectedBranch === null || incomplete}
        className="mt-6 w-full rounded-lg btn-3d bg-orange-600 py-3 font-medium text-white hover:bg-orange-700 disabled:opacity-60">
        {busy ? 'Preparing payment…' : 'Pay now'}
      </button>
      <p className="mt-2 text-center text-xs text-gray-500">
        No real money is charged yet.
      </p>
    </div>
  )
}
