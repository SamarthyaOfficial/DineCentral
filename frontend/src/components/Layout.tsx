import { Link, useLocation } from 'react-router-dom'
import { useAuth } from '../auth/AuthProvider'
import { useCart } from '../cart/CartProvider'
import Avatar from './Avatar'
import Logo from './Logo'
import PageTransition from './PageTransition'
import SearchBar from './SearchBar'
import ThemeToggle from './ThemeToggle'

/** Page frame shared by every route. <Outlet /> is where the current page renders. */
export default function Layout() {
  const { count } = useCart()
  const { user } = useAuth()
  const { pathname } = useLocation()
  // The home page has its own large search bar, so we don't show two on one page.
  const showHeaderSearch = pathname !== '/store'

  return (
    <div className="min-h-screen">
      <a href="#main" className="sr-only focus:not-sr-only focus:absolute focus:p-2">
        Skip to content
      </a>
      <header className="border-b border-gray-200">
        <div className="mx-auto w-full max-w-[1920px] flex flex-wrap items-center gap-4 px-4 py-4 sm:px-8 lg:px-12">
          <Link to="/" id="nav-home" data-track="nav-home" aria-label="DineCentral, start page" title="Start page">
            <Logo />
          </Link>
          <nav aria-label="Main" className="flex items-center gap-4 text-sm">
            <Link to="/menu" id="nav-menu" data-track="nav-menu" className="hover:underline">
              Full menu
            </Link>
            <Link to="/assistant" id="nav-assistant" data-track="nav-assistant" className="hover:underline">
              Food assistant
            </Link>
            <Link to="/branches" id="nav-branches" data-track="nav-branches" className="hover:underline">
              Branches
            </Link>
          </nav>
          {showHeaderSearch && (
            <div className="min-w-48 flex-1">
              <SearchBar />
            </div>
          )}
          <div className="ml-auto flex items-center gap-3 text-sm">
            <ThemeToggle />
            {user ? (
              <>
                <Link to="/orders" id="nav-orders" data-track="nav-orders" className="hover:underline">
                  My orders
                </Link>
                <Link to="/account" id="nav-account" data-track="nav-account" aria-label={`Account: ${user.fullName}`} title="Account"
                  className="rounded-full ring-orange-500 hover:ring-2">
                  <Avatar name={user.fullName} />
                </Link>
              </>
            ) : (
              <>
                <Link to="/login" id="nav-login" data-track="nav-login" className="hover:underline">Log in</Link>
                <Link to="/register" id="nav-register" data-track="nav-register" className="hover:underline">Sign up</Link>
              </>
            )}
          <Link
            to="/cart"
            id="nav-cart"
            data-track="nav-cart"
            aria-label={`Cart, ${count} items`}
            className="rounded-lg border border-gray-300 px-3 py-1.5 hover:bg-gray-50"
          >
            🛒 Cart ({count})
          </Link>
          </div>
        </div>
      </header>
      <main id="main" className="mx-auto w-full max-w-[1920px] overflow-x-clip px-4 py-4 sm:px-8 lg:px-12">
        <PageTransition />
      </main>
    </div>
  )
}
