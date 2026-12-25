import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../auth/AuthProvider'
import { doorFor, homeFor, loginPathFor } from '../lib/roles'
import type { Role } from '../lib/types'

/**
 * Guards a whole area of the app: only the listed roles get in.
 *  - Not logged in      -> sent to that area's sign-in page.
 *  - Logged in, wrong role -> sent to their OWN interface.
 * Remember: this only decides what to SHOW. The real lock is on the server, which would answer
 * 403 even if someone bypassed this component.
 */
export default function RoleRoute({ allowed }: { allowed: Role[] }) {
  const { user } = useAuth()
  const location = useLocation()

  if (!user) {
    const next = encodeURIComponent(location.pathname)
    return <Navigate to={`${loginPathFor(doorFor(allowed[0]))}?next=${next}`} replace />
  }
  if (!allowed.includes(user.role)) {
    return <Navigate to={homeFor(user.role)} replace />
  }
  return <Outlet />
}
