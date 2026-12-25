import { useState, type FormEvent } from 'react'
import StatusMessage from '../../components/StatusMessage'
import { createEmployee, fetchBranches, fetchEmployees, updateEmployee } from '../../lib/api'
import { roleLabel } from '../../lib/roles'
import { useApi } from '../../lib/useApi'
import { useLiveData } from '../../lib/useLiveData'

const input = 'mt-1 w-full rounded-lg border border-gray-300 px-3 py-2'

/** Managers create and look after the accounts of kitchen and counter staff. */
export default function EmployeesPage() {
  const branches = useApi(fetchBranches, 'branches')
  const { data: employees, error, refresh } = useLiveData(() => fetchEmployees(), 'employees', null)
  const branchName = (id: number | null) => branches.data?.find((b) => b.id === id)?.name ?? (id ? `#${id}` : 'All')

  const [message, setMessage] = useState<string | null>(null)
  const [formError, setFormError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const form = e.currentTarget
    const f = new FormData(form)
    setBusy(true)
    setFormError(null)
    setMessage(null)
    try {
      const created = await createEmployee({
        email: String(f.get('email')),
        fullName: String(f.get('fullName')),
        role: String(f.get('role')) as 'KITCHEN' | 'STAFF' | 'RIDER',
        branchId: Number(f.get('branchId')),
        password: String(f.get('password')),
        jobTitle: String(f.get('jobTitle') || '') || undefined,
        phone: String(f.get('phone') || '') || undefined,
      })
      setMessage(`Created ${created.fullName}. Give them the email and the password you chose; they sign in through the "Restaurant team" door.`)
      form.reset()
      refresh()
    } catch (err) {
      setFormError(err instanceof Error ? err.message : 'Could not create the employee')
    } finally {
      setBusy(false)
    }
  }

  async function toggleActive(id: number, active: boolean) {
    try {
      await updateEmployee(id, { active })
      refresh()
    } catch (err) {
      setFormError(err instanceof Error ? err.message : 'Could not update the employee')
    }
  }

  return (
    <div>
      <h1 className="text-2xl font-bold">Employees</h1>
      <StatusMessage loading={!employees && !error} error={error} />

      <ul id="employee-list" className="mt-4 grid gap-3 md:grid-cols-2">
        {employees?.map((emp) => (
          <li key={emp.id}>
            <article id={`employee-${emp.id}`} className={`card-3d rounded-xl border border-gray-200 p-4 ${emp.active ? '' : 'opacity-60'}`}>
              <div className="flex items-start justify-between gap-2">
                <div>
                  <p className="font-semibold">{emp.fullName}</p>
                  <p className="text-sm text-gray-600">{roleLabel(emp.role)}{emp.jobTitle ? ` · ${emp.jobTitle}` : ''} · {branchName(emp.branchId)}</p>
                  <p className="text-xs text-gray-500">{emp.email}{emp.phone ? ` · ${emp.phone}` : ''}</p>
                </div>
                <span className={`rounded-full px-2 py-0.5 text-xs font-medium ${emp.clockedIn ? 'bg-green-100 text-green-800' : 'bg-gray-100 text-gray-700'}`}>
                  {!emp.active ? 'Inactive' : emp.clockedIn ? 'Clocked in' : 'Off'}
                </span>
              </div>
              <button type="button" data-track="employee-toggle" onClick={() => void toggleActive(emp.id, !emp.active)}
                className="mt-3 rounded border border-gray-300 px-2 py-1 text-sm hover:bg-gray-50">
                {emp.active ? 'Deactivate' : 'Reactivate'}
              </button>
            </article>
          </li>
        ))}
      </ul>

      <section aria-labelledby="add-h" className="card-3d mt-8 max-w-2xl rounded-xl border border-gray-200 p-4">
        <h2 id="add-h" className="text-xl font-semibold">Add an employee</h2>
        <form onSubmit={(e) => void submit(e)} className="mt-3 grid gap-3 sm:grid-cols-2">
          <label>Full name<input name="fullName" required className={input} /></label>
          <label>Email<input name="email" type="email" required className={input} /></label>
          <label>Role
            <select name="role" className={input} defaultValue="KITCHEN">
              <option value="KITCHEN">Kitchen (cook)</option>
              <option value="STAFF">Counter staff</option>
              <option value="RIDER">Delivery rider</option>
            </select>
          </label>
          <label>Branch
            <select name="branchId" className={input} required>
              {branches.data?.map((b) => <option key={b.id} value={b.id}>{b.name}</option>)}
            </select>
          </label>
          <label>First password<input name="password" type="password" required minLength={8} autoComplete="new-password" className={input} /></label>
          <label>Job title (optional)<input name="jobTitle" className={input} /></label>
          <label className="sm:col-span-2">Phone (optional)<input name="phone" className={input} /></label>
          {formError && <p role="alert" id="employee-error" className="rounded-lg bg-red-50 p-3 text-sm text-red-700 sm:col-span-2">{formError}</p>}
          {message && <p role="status" id="employee-created" className="rounded-lg bg-green-50 p-3 text-sm text-green-700 sm:col-span-2">{message}</p>}
          <button type="submit" id="employee-submit" disabled={busy}
            className="btn-3d rounded-lg bg-orange-600 py-2 font-medium text-white hover:bg-orange-700 disabled:opacity-60 sm:col-span-2">
            {busy ? 'Creating…' : 'Create account'}
          </button>
        </form>
      </section>
    </div>
  )
}
