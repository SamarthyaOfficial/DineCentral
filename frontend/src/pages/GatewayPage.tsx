import { Link } from 'react-router-dom'
import { useAuth } from '../auth/AuthProvider'
import { LogoMark, Wordmark } from '../components/Logo'
import RoleIcon from '../components/RoleIcon'
import ThemeToggle from '../components/ThemeToggle'
import { homeFor, roleLabel } from '../lib/roles'

interface Door {
  id: string
  to: string
  icon: 'customer' | 'team' | 'manager'
  title: string
  text: string
}

const DOORS: Door[] = [
  { id: 'role-customer', to: '/store', icon: 'customer', title: 'Customer', text: 'Browse the menu, order and track your food.' },
  { id: 'role-team', to: '/team/login', icon: 'team', title: 'Restaurant team', text: 'Kitchen, counter and delivery staff sign in here.' },
  { id: 'role-manager', to: '/manager/login', icon: 'manager', title: 'Manager', text: 'Branches, staff, attendance and sales.' },
]

/**
 * The first screen. The three doors are plain links. Choosing a door only picks WHICH sign-in
 * page to show; the server decides what the account is really allowed to do.
 */
export default function GatewayPage() {
  const { user, signOut } = useAuth()

  return (
    <main id="main" className="hero-glow relative flex min-h-screen w-full flex-col justify-center p-6 sm:px-12">
      <div className="absolute right-4 top-4">
        <ThemeToggle />
      </div>
      <div className="flex justify-center">
        <LogoMark size={130} />
      </div>
      {/* One heading, styled in two lines: small spaced capitals, then the big stylised name. */}
      {/* aria-label: the styled pieces below would otherwise be read as "Welcome toDineCentral" */}
      <h1 aria-label="Welcome to DineCentral" className="mt-6 text-center">
        <span className="block font-sans text-sm font-semibold uppercase tracking-[0.5em] text-gray-600 sm:text-base">
          Welcome to
        </span>
        <span className="mt-4 flex justify-center">
          <Wordmark height={72} />
        </span>
      </h1>
      <p className="mt-5 text-center font-display text-2xl italic sm:text-3xl">
        From first craving to final plate, <span className="text-orange-700">all in one place.</span>
      </p>
      <p className="mt-2 text-center text-base text-gray-600 sm:text-lg">Ordering, kitchen, staff and sales for every branch.</p>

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

      <h2 className="mt-10 text-center text-3xl font-semibold">Who are you?</h2>
      <ul className="mx-auto mt-6 grid w-full max-w-6xl gap-4 sm:grid-cols-3">
        {DOORS.map((d) => (
          <li key={d.id}>
            <Link to={d.to} id={d.id} data-track={d.id}
              className="card-3d block h-full rounded-2xl border border-gray-200 p-8 text-center hover:bg-orange-50">
              <RoleIcon role={d.icon} />
              <span className="mt-4 block text-2xl font-semibold sm:text-3xl">{d.title}</span>
              <span className="mt-2 block text-base text-gray-600 sm:text-lg">{d.text}</span>
            </Link>
          </li>
        ))}
      </ul>
      {/* The one place the photographers are credited: their licences require it. */}
      <p className="mt-10 text-center">
        <Link to="/credits" id="nav-credits" data-track="nav-credits" className="text-xs text-gray-500 hover:underline">Image credits</Link>
      </p>
    </main>
  )
}
