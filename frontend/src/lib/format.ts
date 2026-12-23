import type { OrderStatus } from './types'

export const formatDateTime = (iso: string): string =>
  new Date(iso).toLocaleString('en-US', { dateStyle: 'medium', timeStyle: 'short' })

// Record<K, V> = an object with a key for EVERY K. If we add a status to the type and forget
// it here, TypeScript refuses to compile. Exhaustiveness checking for free.
const LABELS: Record<OrderStatus, string> = {
  PENDING_PAYMENT: 'Awaiting payment',
  PAID: 'Paid, waiting for the kitchen',
  PREPARING: 'Being prepared',
  READY: 'Ready for pickup',
  COMPLETED: 'Completed',
  CANCELLED: 'Cancelled',
}

export const statusLabel = (s: OrderStatus): string => LABELS[s]
