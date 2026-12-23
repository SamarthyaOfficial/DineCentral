import { Route, Routes } from 'react-router-dom'
import { CartProvider } from './cart/CartProvider'
import Analytics from './components/Analytics'
import Layout from './components/Layout'
import BranchesPage from './pages/BranchesPage'
import CartPage from './pages/CartPage'
import CheckoutPage from './pages/CheckoutPage'
import HomePage from './pages/HomePage'
import ItemPage from './pages/ItemPage'
import MenuPage from './pages/MenuPage'
import NotFoundPage from './pages/NotFoundPage'
import SearchPage from './pages/SearchPage'

export default function App() {
  return (
    <CartProvider>
      {/* Does nothing unless VITE_CLICKSTREAM_URL is set */}
      <Analytics />
      <Routes>
        <Route element={<Layout />}>
          <Route path="/" element={<HomePage />} />
          <Route path="/menu" element={<MenuPage />} />
          <Route path="/category/:slug" element={<MenuPage />} />
          <Route path="/search" element={<SearchPage />} />
          <Route path="/items/:id" element={<ItemPage />} />
          <Route path="/cart" element={<CartPage />} />
          <Route path="/checkout" element={<CheckoutPage />} />
          <Route path="/branches" element={<BranchesPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Routes>
    </CartProvider>
  )
}
