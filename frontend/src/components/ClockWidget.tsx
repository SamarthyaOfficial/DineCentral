import { useState } from 'react'
import { clockIn, clockOut, fetchMyClock } from '../lib/api'
import { formatMinutes } from '../lib/format'
import { useLiveData } from '../lib/useLiveData'
import { useNow } from '../lib/useNow'

/** The always-visible time clock for kitchen and counter staff: one button, and how long they have been in. */
export default function ClockWidget() {
  const { data, error, refresh } = useLiveData(fetchMyClock, 'my-clock', null)
  const [busy, setBusy] = useState(false)
  const [actionError, setActionError] = useState<string | null>(null)
  const now = useNow(30_000)

  async function toggle() {
    if (!data) return
    setBusy(true)
    setActionError(null)
    try {
      await (data.clockedIn ? clockOut() : clockIn())
      refresh()
    } catch (e) {
      setActionError(e instanceof Error ? e.message : 'Could not update the time clock')
    } finally {
      setBusy(false)
    }
  }

  if (error && !data) return null // not an employee with a clock: show nothing
  const minutes = data?.since ? Math.max(0, Math.floor((now - new Date(data.since).getTime()) / 60_000)) : 0

  return (
    <div id="clock-widget" className="flex items-center gap-2 text-sm">
      <span id="clock-status" className={data?.clockedIn ? 'font-medium text-green-700' : 'text-gray-600'}>
        {data?.clockedIn ? `● Clocked in · ${formatMinutes(minutes)}` : '○ Not clocked in'}
      </span>
      <button type="button" id="clock-toggle" data-track="clock-toggle" disabled={busy || !data} onClick={() => void toggle()}
        className="rounded border border-gray-300 px-2 py-1 hover:bg-gray-50 disabled:opacity-60">
        {data?.clockedIn ? 'Clock out' : 'Clock in'}
      </button>
      {actionError && <span role="alert" className="text-xs text-red-700">{actionError}</span>}
    </div>
  )
}
