import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { useAuth } from '../auth/AuthProvider'
import AuthForm from '../components/AuthForm'
import GoogleSignIn from '../components/GoogleSignIn'
import { safeNext } from '../lib/safeNext'

export default function LoginPage() {
  const { signIn } = useAuth()
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const next = safeNext(params.get('next'))

  return (
    <>
    <div className="pt-2"><GoogleSignIn onSignedIn={() => navigate(next, { replace: true })} /></div>
    <AuthForm
      title="Log in"
      submitLabel="Log in"
      onSubmit={async ({ email, password }) => {
        await signIn(email, password, ['CUSTOMER']) // staff and managers use their own entrances
        navigate(next, { replace: true })
      }}
      footer={
        <>
          New here?{' '}
          <Link to={`/register?next=${encodeURIComponent(next)}`} className="text-orange-700 underline">
            Create an account
          </Link>
        </>
      }
    />
    </>
  )
}
