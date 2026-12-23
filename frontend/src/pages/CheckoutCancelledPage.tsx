import { Link } from 'react-router-dom'

export default function CheckoutCancelledPage() {
  return (
    <div>
      <h1 className="text-2xl font-bold">Payment cancelled</h1>
      <p id="checkout-cancelled" className="mt-3 text-gray-600">
        No payment was taken. Your cart is still here.{' '}
        <Link to="/cart" className="text-orange-700 underline">Back to cart</Link>
      </p>
    </div>
  )
}
