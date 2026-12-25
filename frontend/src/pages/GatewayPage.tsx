import { Link } from 'react-router-dom'
import { useAuth } from '../auth/AuthProvider'
import { LogoMark } from '../components/Logo'
import ThemeToggle from '../components/ThemeToggle'
import { homeFor, roleLabel } from '../lib/roles'

interface Door {
  id: string
  to: string
  emoji: string
  title: string
  text: string
}

const DOORS: Door[] = [
  { id: 'role-customer', to: '/store', emoji: '🛒', title: 'Customer', text: 'Browse the menu, order and track your food.' },
  { id: 'role-team', to: '/team/login', emoji: '👩‍🍳', title: 'Restaurant team', text: 'Kitchen and counter staff sign in here.' },
  { id: 'role-manager', to: '/manager/login', emoji: '📊', title: 'Manager', text: 'Branches, staff, attendance and sales.' },
]

/**
 * The first screen. The three doors are plain links. Choosing a door only picks WHICH sign-in
 * page to show; the server decides what the account is really allowed to do.
 */
export default function GatewayPage() {
  const { user, signOut } = useAuth()

  return (
    <main id="main" className="hero-glow relative mx-auto flex min-h-screen max-w-4xl flex-col justify-center p-6">
      <div className="absolute right-4 top-4">
        <ThemeToggle />
      </div>
      <div className="flex justify-center">
        <LogoMark size={76} />
      </div>
      {/* One heading, styled in two lines: small spaced capitals, then the big stylised name. */}
      {/* aria-label: the styled pieces below would otherwise be read as "Welcome toDineCentral" */}
      <h1 aria-label="Welcome to DineCentral" className="mt-6 text-center">
        <span className="block font-sans text-sm font-semibold uppercase tracking-[0.5em] text-gray-600 sm:text-base">
          Welcome to
        </span>
        <span className="mt-3 flex items-baseline justify-center gap-2 leading-none sm:gap-4">
          <span className="text-brand-gradient font-display text-6xl font-bold italic tracking-tight sm:text-8xl">Dine</span>
          <span className="font-sans text-2xl font-semibold uppercase tracking-[0.25em] sm:text-4xl">Central</span>
        </span>
      </h1>
      <p className="mt-5 text-center text-gray-600">One platform for every branch of the restaurant.</p>

      {user && (
        <p id="welcome-back" className="card-3d mx-auto mt-6 rounded-lg border border-gray-200 p-3 text-center text-sm">
          Signed in as <strong>{user.fullName}</strong> ({roleLabel(user.role)}).{' '}
          <Link to={homeFor(user.role)} id="continue-link" data-track="role-continue" className="text-orange-700 underline">
            Continue
          </Link>{' '}
          or{' '}
          <button type="button" onClick={signOut} className="text-orange-700 underline">sign out</button>
        </p>
      )}

      <h2 className="mt-10 text-center text-2xl font-semibold">Who are you?</h2>
      <ul className="mt-6 grid gap-4 sm:grid-cols-3">
        {DOORS.map((d) => (
          <li key={d.id}>
            <Link to={d.to} id={d.id} data-track={d.id}
              className="card-3d block h-full rounded-xl border border-gray-200 p-6 text-center hover:bg-orange-50">
              <span aria-hidden="true" className="text-4xl">{d.emoji}</span>
              <span className="mt-3 block text-lg font-semibold">{d.title}</span>
              <span className="mt-1 block text-sm text-gray-600">{d.text}</span>
            </Link>
          </li>
        ))}
      </ul>
    </main>
  )
}
