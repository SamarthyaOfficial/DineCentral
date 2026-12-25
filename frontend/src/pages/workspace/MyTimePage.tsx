import StatusMessage from '../../components/StatusMessage'
import { fetchMyClock, fetchMyShifts } from '../../lib/api'
import { formatDateTime, formatMinutes, formatTime } from '../../lib/format'
import { useApi } from '../../lib/useApi'

/** An employee's own record: recent work sessions and upcoming shifts. */
export default function MyTimePage() {
  const clock = useApi(fetchMyClock, 'my-clock-page')
  const shifts = useApi(fetchMyShifts, 'my-shifts')

  return (
    <div className="max-w-3xl">
      <h1 className="text-2xl font-bold">My time</h1>

      <section aria-labelledby="shifts-h" className="mt-6">
        <h2 id="shifts-h" className="text-xl font-semibold">Upcoming shifts</h2>
        <StatusMessage loading={shifts.loading} error={shifts.error} />
        {shifts.data?.length === 0 && <p id="no-shifts" className="mt-2 text-gray-600">No shifts planned in the next two weeks.</p>}
        <ul className="mt-2 space-y-2">
          {shifts.data?.map((s) => (
            <li key={s.id} className="card-3d rounded-lg border border-gray-200 p-3 text-sm">
              <strong>{formatDateTime(s.startsAt)}</strong> to {formatTime(s.endsAt)}
              {s.note && <span className="text-gray-600"> · {s.note}</span>}
            </li>
          ))}
        </ul>
      </section>

      <section aria-labelledby="sessions-h" className="mt-8">
        <h2 id="sessions-h" className="text-xl font-semibold">Recent work sessions</h2>
        <StatusMessage loading={clock.loading} error={clock.error} />
        {clock.data?.recent.length === 0 && <p className="mt-2 text-gray-600">No sessions yet. Use the Clock in button at the top.</p>}
        <ul className="mt-2 divide-y divide-gray-200 rounded-lg border border-gray-200">
          {clock.data?.recent.map((s) => (
            <li key={s.id} className="flex justify-between p-3 text-sm">
              <span>{formatDateTime(s.clockIn)} {s.clockOut ? `to ${formatTime(s.clockOut)}` : '(in progress)'}</span>
              <span className="font-medium">{formatMinutes(s.minutes)}</span>
            </li>
          ))}
        </ul>
      </section>
    </div>
  )
}
