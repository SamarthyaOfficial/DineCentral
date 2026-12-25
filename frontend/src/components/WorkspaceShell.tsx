import { Link, NavLink } from 'react-router-dom'
import { useAuth } from '../auth/AuthProvider'
import { roleLabel } from '../lib/roles'
import type { Role } from '../lib/types'
import ClockWidget from './ClockWidget'
import Logo from './Logo'
import PageTransition from './PageTransition'
import ThemeToggle from './ThemeToggle'

interface NavItem {
  to: string
  label: string
}

// Each role gets its own title and navigation: the same shell, a different "app".
const SHELLS: Record<Exclude<Role, 'CUSTOMER'>, { title: string; nav: NavItem[] }> = {
  KITCHEN: { title: 'Kitchen', nav: [{ to: '/kitchen', label: 'Kitchen display' }, { to: '/my-time', label: 'My time' }] },
  STAFF: { title: 'Counter', nav: [{ to: '/counter', label: 'Counter' }, { to: '/my-time', label: 'My time' }] },
  RIDER: { title: 'Rider', nav: [{ to: '/rider', label: 'Deliveries' }] },
  MANAGER: {
    title: 'Manager',
    nav: [
      { to: '/manager', label: 'Dashboard' },
      { to: '/manager/orders', label: 'Orders' },
      { to: '/manager/employees', label: 'Employees' },
      { to: '/manager/schedule', label: 'Schedule' },
      { to: '/manager/cameras', label: 'Cameras' },
      { to: '/kitchen', label: 'Kitchen' },
      { to: '/counter', label: 'Counter' },
    ],
  },
}

/** The frame for the restaurant-team areas. Which title, links and widgets appear depends on the person's role. */
export default function WorkspaceShell() {
  const { user, signOut } = useAuth()
  const shell = user && user.role !== 'CUSTOMER' ? SHELLS[user.role] : { title: 'Team', nav: [] }

  return (
    <div className="min-h-screen">
      <header className="border-b border-gray-200">
        <div className="mx-auto w-full max-w-[1920px] flex flex-wrap items-center gap-4 px-4 py-4 sm:px-8 lg:px-12">
          <Link to="/" id="nav-home" aria-label="DineCentral, start page" title="Start page">
            <Logo />
          </Link>
          <span className="rounded-full bg-orange-100 px-3 py-0.5 text-sm font-medium text-orange-800" id="workspace-title">
            {shell.title}
          </span>
          <nav aria-label="Workspace" className="flex flex-wrap items-center gap-4 text-sm">
            {shell.nav.map((n) => (
              <NavLink key={n.to} to={n.to} end data-track="workspace-nav"
                className={({ isActive }) => (isActive ? 'font-semibold underline' : 'hover:underline')}>
                {n.label}
              </NavLink>
            ))}
          </nav>
          <div className="ml-auto flex flex-wrap items-center gap-3 text-sm">
            {(user?.role === 'KITCHEN' || user?.role === 'STAFF') && <ClockWidget />}
            <ThemeToggle />
            {user && (
              <span className="text-gray-600" id="workspace-user">
                {user.fullName} · {roleLabel(user.role)}
                {user.branchId !== null && ` · branch #${user.branchId}`}
              </span>
            )}
            <button type="button" id="nav-logout" onClick={signOut}
              className="rounded border border-gray-300 px-2 py-1 hover:bg-gray-50">
              Log out
            </button>
          </div>
        </div>
      </header>
      <main id="main" className="mx-auto w-full max-w-[1920px] overflow-x-clip px-4 py-4 sm:px-8 lg:px-12">
        <PageTransition />
      </main>
    </div>
  )
}
