import type { OrderStatus } from '../lib/types'

const STEPS: { status: OrderStatus; label: string }[] = [
  { status: 'PAID', label: 'Paid' },
  { status: 'PREPARING', label: 'Being prepared' },
  { status: 'READY', label: 'Ready for pick-up' },
  { status: 'COMPLETED', label: 'Collected' },
]

/** The customer's progress bar. It is a real ordered list, so screen readers hear "step 2 of 4, current". */
export default function OrderProgress({ status }: { status: OrderStatus }) {
  if (status === 'CANCELLED') {
    return <p className="mt-4 rounded-lg bg-red-50 p-3 text-red-700">This order was cancelled.</p>
  }
  if (status === 'PENDING_PAYMENT') {
    return <p className="mt-4 rounded-lg bg-yellow-100 p-3 text-yellow-800">Waiting for payment before we start cooking.</p>
  }
  const current = STEPS.findIndex((s) => s.status === status)
  return (
    <ol id="order-progress" aria-label="Order progress" className="mt-4 grid grid-cols-4 gap-2">
      {STEPS.map((s, i) => {
        const done = i < current
        const active = i === current
        return (
          <li key={s.status} aria-current={active ? 'step' : undefined}
            className={`rounded-lg border p-2 text-center text-xs sm:text-sm ${
              active ? 'border-orange-600 bg-orange-100 font-semibold text-orange-800'
              : done ? 'border-green-200 bg-green-50 text-green-700'
              : 'border-gray-200 text-gray-500'
            }`}>
            <span aria-hidden="true" className="block text-lg">{done ? '✓' : active ? '●' : '○'}</span>
            {s.label}
          </li>
        )
      })}
    </ol>
  )
}
