import { Link } from 'react-router-dom'

/** Placeholder: real checkout (login, order creation, Stripe) arrives in Phase 2. */
export default function CheckoutPage() {
  return (
    <div>
      <h1 className="text-2xl font-bold">Checkout</h1>
      <p id="checkout-placeholder" className="mt-3 text-gray-600">
        Online checkout is coming soon. <Link to="/cart" className="text-orange-700 underline">Back to cart</Link>
      </p>
    </div>
  )
}
