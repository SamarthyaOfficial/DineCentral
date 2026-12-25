import { Link } from 'react-router-dom'
import { useCart } from '../cart/CartProvider'
import { MAX_QUANTITY } from '../cart/cartLogic'
import { formatPrice } from '../lib/money'
import { track } from '../lib/track'

export default function CartPage() {
  const cart = useCart()

  if (cart.lines.length === 0) {
    return (
      <div>
        <h1 className="text-2xl font-bold">Your cart</h1>
        <p id="cart-empty" className="mt-3 text-gray-600">
          Your cart is empty. <Link to="/menu" className="text-orange-700 underline">Browse the menu</Link>.
        </p>
      </div>
    )
  }

  return (
    <div>
      <h1 className="text-2xl font-bold">Your cart</h1>
      <ul className="mt-4 divide-y divide-gray-200 card-3d rounded-lg border border-gray-200">
        {cart.lines.map((l) => (
          <li key={l.itemId} id={`cart-line-${l.itemId}`} className="flex flex-wrap items-center gap-3 p-3">
            <Link to={`/items/${l.itemId}`} className="flex-1 font-medium hover:underline">
              {l.name}
            </Link>
            <span className="text-sm text-gray-600">{formatPrice(l.price)} each</span>
            <label className="text-sm">
              <span className="sr-only">Quantity for {l.name}</span>
              <input
                type="number"
                min={1}
                max={MAX_QUANTITY}
                value={l.quantity}
                onChange={(e) => cart.setQty(l.itemId, Number(e.target.value))}
                className="w-16 rounded border border-gray-300 px-2 py-1"
              />
            </label>
            <button
              type="button"
              data-track="remove-from-cart"
              aria-label={`Remove ${l.name} from cart`}
              onClick={() => {
                cart.remove(l.itemId)
                track('remove_from_cart', { item_id: l.itemId })
              }}
              className="rounded border border-gray-300 px-2 py-1 text-sm hover:bg-gray-50"
            >
              Remove
            </button>
          </li>
        ))}
      </ul>

      <p className="mt-4 text-right text-xl font-semibold" id="cart-total">
        Total: {formatPrice(cart.total)}
      </p>
      <p className="text-right text-xs text-gray-500">
        Display only. The server will recalculate the real total from its own prices at checkout.
      </p>

      <div className="mt-4 text-right">
        {/* A real link to a real route, styled as a button */}
        <Link
          to="/checkout"
          id="checkout-button"
          data-track="checkout-button"
          onClick={() => track('begin_checkout', { item_count: cart.count, total: cart.total })}
          className="inline-block rounded-lg btn-3d bg-orange-600 px-5 py-2 font-medium text-white hover:bg-orange-700"
        >
          Checkout
        </Link>
      </div>
    </div>
  )
}
