import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../auth/AuthProvider'

/**
 * Wraps routes that need a login. Not logged in -> redirect to /login and remember where the
 * user wanted to go (?next=...). NOTE: this is a UX convenience only. Real protection is on the
 * server (Spring Security); anyone can edit frontend code, nobody can edit the server.
 */
export default function ProtectedRoute() {
  const { user } = useAuth()
  const location = useLocation()
  if (!user) {
    const next = encodeURIComponent(location.pathname + location.search)
    return <Navigate to={`/login?next=${next}`} replace />
  }
  return <Outlet />
}
