import { Route, Routes } from 'react-router-dom'
import { AuthProvider } from './auth/AuthProvider'
import { CartProvider } from './cart/CartProvider'
import Analytics from './components/Analytics'
import Layout from './components/Layout'
import ProtectedRoute from './components/ProtectedRoute'
import BranchesPage from './pages/BranchesPage'
import CartPage from './pages/CartPage'
import CheckoutCancelledPage from './pages/CheckoutCancelledPage'
import CheckoutPage from './pages/CheckoutPage'
import CheckoutSuccessPage from './pages/CheckoutSuccessPage'
import HomePage from './pages/HomePage'
import ItemPage from './pages/ItemPage'
import LoginPage from './pages/LoginPage'
import MenuPage from './pages/MenuPage'
import NotFoundPage from './pages/NotFoundPage'
import OrderDetailPage from './pages/OrderDetailPage'
import OrdersPage from './pages/OrdersPage'
import RegisterPage from './pages/RegisterPage'
import SearchPage from './pages/SearchPage'

export default function App() {
  return (
    <AuthProvider>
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
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          {/* Everything below requires a logged-in user */}
          <Route element={<ProtectedRoute />}>
            <Route path="/checkout" element={<CheckoutPage />} />
            <Route path="/checkout/success" element={<CheckoutSuccessPage />} />
            <Route path="/checkout/cancelled" element={<CheckoutCancelledPage />} />
            <Route path="/orders" element={<OrdersPage />} />
            <Route path="/orders/:id" element={<OrderDetailPage />} />
          </Route>
          <Route path="/branches" element={<BranchesPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Routes>
    </CartProvider>
    </AuthProvider>
  )
}
