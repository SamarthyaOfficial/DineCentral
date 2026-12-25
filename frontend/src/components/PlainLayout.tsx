import { Link } from 'react-router-dom'
import Logo from './Logo'
import PageTransition from './PageTransition'
import ThemeToggle from './ThemeToggle'

/** Minimal frame for the team/manager sign-in pages: just a way back to the start page. */
export default function PlainLayout() {
  return (
    <div className="min-h-screen">
      <header className="border-b border-gray-200">
        <div className="mx-auto w-full max-w-[1920px] flex items-center justify-between px-4 py-4 sm:px-8 lg:px-12">
          <Link to="/" id="nav-start" data-track="nav-start" aria-label="DineCentral, start page">
            <Logo />
          </Link>
          <ThemeToggle />
        </div>
      </header>
      <main id="main" className="mx-auto w-full max-w-[1920px] overflow-x-clip p-6">
        <PageTransition />
      </main>
    </div>
  )
}
