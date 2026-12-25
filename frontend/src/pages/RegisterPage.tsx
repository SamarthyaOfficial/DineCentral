import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { useAuth } from '../auth/AuthProvider'
import AuthForm from '../components/AuthForm'
import GoogleSignIn from '../components/GoogleSignIn'
import { safeNext } from '../lib/safeNext'

export default function RegisterPage() {
  const { signUp } = useAuth()
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const next = safeNext(params.get('next'))

  return (
    <>
    <div className="pt-2"><GoogleSignIn onSignedIn={() => navigate(next, { replace: true })} /></div>
    <AuthForm
      title="Create your account"
      submitLabel="Sign up"
      fullNameField
      onSubmit={async ({ email, password, fullName }) => {
        await signUp(email, password, fullName)
        navigate(next, { replace: true })
      }}
      footer={
        <>
          Already have an account?{' '}
          <Link to={`/login?next=${encodeURIComponent(next)}`} className="text-orange-700 underline">
            Log in
          </Link>
        </>
      }
    />
    </>
  )
}
