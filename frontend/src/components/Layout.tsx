import { Link, Outlet, useLocation } from 'react-router-dom'
import { useCart } from '../cart/CartProvider'
import SearchBar from './SearchBar'

/** Page frame shared by every route. <Outlet /> is where the current page renders. */
export default function Layout() {
  const { count } = useCart()
  const { pathname } = useLocation()
  // The home page has its own large search bar, so we don't show two on one page.
  const showHeaderSearch = pathname !== '/'

  return (
    <div className="min-h-screen">
      <a href="#main" className="sr-only focus:not-sr-only focus:absolute focus:p-2">
        Skip to content
      </a>
      <header className="border-b border-gray-200">
        <div className="mx-auto flex max-w-5xl flex-wrap items-center gap-4 p-4">
          <Link to="/" id="nav-home" data-track="nav-home" className="text-xl font-bold text-orange-700">
            🍽️ DineCentral
          </Link>
          <nav aria-label="Main" className="flex items-center gap-4 text-sm">
            <Link to="/menu" id="nav-menu" data-track="nav-menu" className="hover:underline">
              Full menu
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
          <Link
            to="/cart"
            id="nav-cart"
            data-track="nav-cart"
            aria-label={`Cart, ${count} items`}
            className="ml-auto rounded-lg border border-gray-300 px-3 py-1.5 text-sm hover:bg-gray-50"
          >
            🛒 Cart ({count})
          </Link>
        </div>
      </header>
      <main id="main" className="mx-auto max-w-5xl p-4">
        <Outlet />
      </main>
    </div>
  )
}
