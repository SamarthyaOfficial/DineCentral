import { Link, Navigate, useNavigate, useSearchParams } from 'react-router-dom'
import { useAuth } from '../auth/AuthProvider'
import AuthForm from '../components/AuthForm'
import { doorAllows, doorLabel, doorRoles, homeFor, type Door } from '../lib/roles'
import { safeNext } from '../lib/safeNext'

/** Sign-in for the "Restaurant team" and "Manager" doors. No sign-up: these accounts are created for people. */
export default function DoorLoginPage({ door }: { door: Exclude<Door, 'customer'> }) {
  const { user, signIn } = useAuth()
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const next = params.get('next')

  // Already signed in with an account this door admits: skip the form.
  if (user && doorAllows(door, user.role)) {
    return <Navigate to={homeFor(user.role)} replace />
  }

  return (
    <AuthForm
      title={`${doorLabel(door)} sign-in`}
      submitLabel="Sign in"
      onSubmit={async ({ email, password }) => {
        const me = await signIn(email, password, doorRoles(door))
        // `next` is only honoured if it is a safe same-site path; otherwise go to this role's home.
        navigate(safeNext(next, homeFor(me.role)), { replace: true })
      }}
      footer={
        <>
          Accounts are created for you by your manager.{' '}
          <Link to="/" className="text-orange-700 underline">Back to the start page</Link>
        </>
      }
    />
  )
}
