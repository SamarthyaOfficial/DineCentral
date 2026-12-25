import { useState, type FormEvent, type ReactNode } from 'react'

interface Props {
  title: string
  submitLabel: string
  fullNameField?: boolean
  footer: ReactNode
  onSubmit: (values: { email: string; password: string; fullName: string }) => Promise<void>
}

/** Shared by the login and register pages: labelled inputs, inline error, disabled while sending. */
export default function AuthForm({ title, submitLabel, fullNameField = false, footer, onSubmit }: Props) {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [fullName, setFullName] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function handle(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    setBusy(true)
    setError(null)
    try {
      await onSubmit({ email, password, fullName })
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Something went wrong')
      setBusy(false)
    }
  }

  const input = 'mt-1 w-full rounded-lg border border-gray-300 px-3 py-2'
  return (
    <div className="mx-auto max-w-sm">
      <h1 className="text-2xl font-bold">{title}</h1>
      <form onSubmit={handle} className="mt-4 space-y-4" noValidate>
        {fullNameField && (
          <div>
            <label htmlFor="full-name">Full name</label>
            <input id="full-name" name="fullName" autoComplete="name" required className={input}
              value={fullName} onChange={(e) => setFullName(e.target.value)} />
          </div>
        )}
        <div>
          <label htmlFor="email">Email</label>
          <input id="email" name="email" type="email" autoComplete="email" required className={input}
            value={email} onChange={(e) => setEmail(e.target.value)} />
        </div>
        <div>
          <label htmlFor="password">Password</label>
          <input id="password" name="password" type="password" required minLength={8}
            autoComplete={fullNameField ? 'new-password' : 'current-password'} className={input}
            value={password} onChange={(e) => setPassword(e.target.value)} />
          {fullNameField && <p className="mt-1 text-xs text-gray-500">At least 8 characters.</p>}
        </div>
        {error && (
          <p role="alert" id="auth-error" className="rounded-lg bg-red-50 p-3 text-sm text-red-700">
            {error}
          </p>
        )}
        <button type="submit" id="auth-submit" data-track="auth-submit" disabled={busy}
          className="w-full rounded-lg btn-3d bg-orange-600 py-2 font-medium text-white hover:bg-orange-700 disabled:opacity-60">
          {busy ? 'Please wait…' : submitLabel}
        </button>
      </form>
      <p className="mt-4 text-sm text-gray-600">{footer}</p>
    </div>
  )
}
