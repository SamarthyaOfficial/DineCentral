// ANALYTICS-READY, BUT NOT COUPLED.
// The ClickStream tracker (added later via <Analytics />) will define window.clickstream.
// Until then, track() quietly does nothing, so the app never depends on it.

// Tell TypeScript that `window` MAY have a `clickstream` object (hence the `?`).
declare global {
  interface Window {
    clickstream?: {
      track: (name: string, props?: Record<string, unknown>) => void
    }
  }
}

// The exact event names and the ONLY props each one may carry.
// Props are small, typed and non-identifying: no emails, names or card details, ever.
export interface TrackEvents {
  view_category: { category: string }
  view_item: { item_id: number; category: string; price: number }
  search: { query: string; results: number }
  add_to_cart: { item_id: number; category: string; price: number; quantity: number }
  remove_from_cart: { item_id: number }
  begin_checkout: { item_count: number; total: number }
  payment_submitted: { total: number }
  order_placed: { order_id: number; total: number }
  order_tracking_viewed: { order_id: number }
}

// GENERIC with a constraint: E must be one of the keys above, and `props` must then match
// that event's shape. track('add_to_cart', { query: 'x' }) is a compile-time error.
export function track<E extends keyof TrackEvents>(name: E, props: TrackEvents[E]): void {
  try {
    window.clickstream?.track(name, props)
  } catch {
    // Analytics must never break the app.
  }
}
