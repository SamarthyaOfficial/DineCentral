import { useState, type FormEvent } from 'react'
import BranchPicker from '../../components/BranchPicker'
import { createShift, deleteShift, fetchAttendance, fetchEmployees, fetchShifts } from '../../lib/api'
import { formatDateTime, formatMinutes, formatTime } from '../../lib/format'
import { roleLabel } from '../../lib/roles'
import { useLiveData } from '../../lib/useLiveData'
import { useManagerBranch } from '../../lib/useManagerBranch'

const input = 'mt-1 w-full rounded-lg border border-gray-300 px-3 py-2'
const isoDay = (d: Date) => d.toISOString().slice(0, 10)

/** Plan shifts for the week, and see who actually worked on a given day. */
export default function SchedulePage() {
  const [branch, setBranch] = useManagerBranch(true)
  const [date, setDate] = useState(() => isoDay(new Date()))
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const ready = branch !== null

  // The 7-day window is decided once, when the page opens (not on every redraw).
  const [week] = useState(() => {
    const from = new Date()
    const to = new Date()
    to.setDate(to.getDate() + 6)
    return { from: isoDay(from), to: isoDay(to) }
  })

  const people = useLiveData(() => (ready ? fetchEmployees(branch!) : Promise.resolve([])), `sched-emp:${branch}`, null)
  const shifts = useLiveData(() => (ready ? fetchShifts(branch!, week.from, week.to) : Promise.resolve([])), `sched-shifts:${branch}`, null)
  const report = useLiveData(() => (ready ? fetchAttendance(branch!, date) : Promise.resolve(null)), `sched-att:${branch}:${date}`, null)

  async function add(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const form = e.currentTarget
    const f = new FormData(form)
    setBusy(true)
    setError(null)
    try {
      await createShift({
        userId: Number(f.get('userId')),
        startsAt: new Date(String(f.get('startsAt'))).toISOString(), // the picker gives LOCAL time; the server stores UTC
        endsAt: new Date(String(f.get('endsAt'))).toISOString(),
        note: String(f.get('note') || '') || undefined,
      })
      form.reset()
      shifts.refresh()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not add the shift')
    } finally {
      setBusy(false)
    }
  }

  async function remove(id: number) {
    try {
      await deleteShift(id)
      shifts.refresh()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not delete the shift')
    }
  }

  const active = (people.data ?? []).filter((p) => p.active)
  return (
    <div>
      <div className="flex flex-wrap items-center gap-3">
        <h1 className="text-2xl font-bold">Schedule and attendance</h1>
        <BranchPicker value={branch} onChange={setBranch} />
      </div>
      {error && <p role="alert" id="schedule-error" className="mt-3 rounded-lg bg-red-50 p-3 text-red-700">{error}</p>}

      <div className="mt-4 grid gap-6 lg:grid-cols-2">
        <section aria-labelledby="shifts-h">
          <h2 id="shifts-h" className="text-xl font-semibold">Shifts, next 7 days</h2>
          {shifts.data?.length === 0 && <p className="mt-2 text-gray-600">No shifts planned.</p>}
          <ul id="shift-list" className="mt-2 space-y-2">
            {shifts.data?.map((s) => (
              <li key={s.id} className="card-3d flex items-center justify-between gap-2 rounded-lg border border-gray-200 p-3 text-sm">
                <span><strong>{s.fullName}</strong><br />{formatDateTime(s.startsAt)} to {formatTime(s.endsAt)}{s.note ? ` · ${s.note}` : ''}</span>
                <button type="button" data-track="shift-delete" aria-label={`Delete shift for ${s.fullName}`} onClick={() => void remove(s.id)}
                  className="rounded border border-gray-300 px-2 py-1 hover:bg-gray-50">Delete</button>
              </li>
            ))}
          </ul>

          <form onSubmit={(e) => void add(e)} className="card-3d mt-4 grid gap-3 rounded-xl border border-gray-200 p-4 sm:grid-cols-2">
            <h3 className="font-semibold sm:col-span-2">Add a shift</h3>
            <label className="sm:col-span-2">Employee
              <select name="userId" required className={input}>
                {active.map((p) => <option key={p.id} value={p.id}>{p.fullName} ({roleLabel(p.role)})</option>)}
              </select>
            </label>
            <label>Starts<input name="startsAt" type="datetime-local" required className={input} /></label>
            <label>Ends<input name="endsAt" type="datetime-local" required className={input} /></label>
            <label className="sm:col-span-2">Note (optional)<input name="note" maxLength={200} className={input} /></label>
            <button type="submit" id="shift-submit" disabled={busy || active.length === 0}
              className="btn-3d rounded-lg bg-orange-600 py-2 font-medium text-white hover:bg-orange-700 disabled:opacity-60 sm:col-span-2">
              Add shift
            </button>
          </form>
        </section>

        <section aria-labelledby="att-h">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 id="att-h" className="text-xl font-semibold">Attendance</h2>
            <label className="text-sm">Day <input type="date" value={date} onChange={(e) => setDate(e.target.value)} className="rounded-lg border border-gray-300 px-2 py-1" /></label>
          </div>
          {report.data && (
            <p id="attendance-summary" className="mt-2 text-sm text-gray-600">
              {report.data.rows.length} session(s) · {formatMinutes(report.data.totalMinutes)} worked · {report.data.stillClockedIn} still clocked in
            </p>
          )}
          {report.data?.rows.length === 0 && <p className="mt-2 text-gray-600">Nobody clocked in on this day.</p>}
          <ul id="attendance-list" className="mt-2 divide-y divide-gray-200 rounded-lg border border-gray-200">
            {report.data?.rows.map((r) => (
              <li key={`${r.userId}-${r.clockIn}`} className="flex items-center justify-between p-3 text-sm">
                <span><strong>{r.fullName}</strong> <span className="text-gray-500">({roleLabel(r.role)})</span><br />
                  {formatTime(r.clockIn)} to {r.clockOut ? formatTime(r.clockOut) : 'still in'}</span>
                <span className="font-medium">{formatMinutes(r.minutes)}</span>
              </li>
            ))}
          </ul>
        </section>
      </div>
    </div>
  )
}
