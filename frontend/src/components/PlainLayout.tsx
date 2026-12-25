import { Link } from 'react-router-dom'
import PageTransition from './PageTransition'
import ThemeToggle from './ThemeToggle'

/** Minimal frame for the team/manager sign-in pages: just a way back to the start page. */
export default function PlainLayout() {
  return (
    <div className="min-h-screen">
      <header className="border-b border-gray-200">
        <div className="mx-auto flex max-w-5xl items-center justify-between p-4">
          <Link to="/" id="nav-start" data-track="nav-start" className="text-xl font-bold text-orange-700">
            🍽️ DineCentral
          </Link>
          <ThemeToggle />
        </div>
      </header>
      <main id="main" className="mx-auto max-w-5xl overflow-x-clip p-6">
        <PageTransition />
      </main>
    </div>
  )
}
