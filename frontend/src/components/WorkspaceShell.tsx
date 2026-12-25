import { Link, NavLink } from 'react-router-dom'
import { useAuth } from '../auth/AuthProvider'
import { roleLabel } from '../lib/roles'
import PageTransition from './PageTransition'
import ThemeToggle from './ThemeToggle'

interface NavItem {
  to: string
  label: string
}

/**
 * The frame for a restaurant-team area (kitchen, counter, manager). Each role gets its own
 * title and navigation, so it feels like a different app, built from the same pieces.
 */
export default function WorkspaceShell({ title, nav }: { title: string; nav: NavItem[] }) {
  const { user, signOut } = useAuth()

  return (
    <div className="min-h-screen">
      <header className="border-b border-gray-200">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center gap-4 p-4">
          <span className="text-xl font-bold text-orange-700">🍽️ DineCentral</span>
          <span className="rounded-full bg-orange-100 px-3 py-0.5 text-sm font-medium text-orange-800" id="workspace-title">
            {title}
          </span>
          <nav aria-label="Workspace" className="flex items-center gap-4 text-sm">
            {nav.map((n) => (
              <NavLink key={n.to} to={n.to} data-track="workspace-nav"
                className={({ isActive }) => (isActive ? 'font-semibold underline' : 'hover:underline')}>
                {n.label}
              </NavLink>
            ))}
          </nav>
          <div className="ml-auto flex items-center gap-3 text-sm">
            <ThemeToggle />
            {user && (
              <span className="text-gray-600" id="workspace-user">
                {user.fullName} · {roleLabel(user.role)}
                {user.branchId !== null && ` · branch #${user.branchId}`}
              </span>
            )}
            <Link to="/" id="nav-start" className="hover:underline">Start page</Link>
            <button type="button" id="nav-logout" onClick={signOut}
              className="rounded border border-gray-300 px-2 py-1 hover:bg-gray-50">
              Log out
            </button>
          </div>
        </div>
      </header>
      <main id="main" className="mx-auto max-w-6xl overflow-x-clip p-4">
        <PageTransition />
      </main>
    </div>
  )
}
