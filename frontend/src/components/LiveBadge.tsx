/** A small "Live / Reconnecting" light so staff know the screen is really up to date. */
export default function LiveBadge({ connected }: { connected: boolean }) {
  return (
    <span
      id="live-badge"
      role="status"
      className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-medium ${
        connected ? 'bg-green-100 text-green-800' : 'bg-yellow-100 text-yellow-800'
      }`}
    >
      <span aria-hidden="true" className={`h-2 w-2 rounded-full ${connected ? 'animate-pulse bg-green-600' : 'bg-yellow-600'}`} />
      {connected ? 'Live' : 'Reconnecting…'}
    </span>
  )
}
