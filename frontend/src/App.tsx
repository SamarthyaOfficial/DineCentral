import { Route, Routes } from 'react-router-dom'
import { AuthProvider } from './auth/AuthProvider'
import { DietProvider } from './diet/DietProvider'
import { CartProvider } from './cart/CartProvider'
import { ThemeProvider } from './theme/ThemeProvider'
import Analytics from './components/Analytics'
import Layout from './components/Layout'
import PlainLayout from './components/PlainLayout'
import ProtectedRoute from './components/ProtectedRoute'
import RoleRoute from './components/RoleRoute'
import WorkspaceShell from './components/WorkspaceShell'
import RiderPage from './pages/workspace/RiderPage'
import AccountPage from './pages/AccountPage'
import ManagerOrdersPage from './pages/workspace/ManagerOrdersPage'
import AssistantPage from './pages/AssistantPage'
import BranchesPage from './pages/BranchesPage'
import CartPage from './pages/CartPage'
import CreditsPage from './pages/CreditsPage'
import CheckoutCancelledPage from './pages/CheckoutCancelledPage'
import CheckoutPage from './pages/CheckoutPage'
import CheckoutSuccessPage from './pages/CheckoutSuccessPage'
import DoorLoginPage from './pages/DoorLoginPage'
import GatewayPage from './pages/GatewayPage'
import HomePage from './pages/HomePage'
import ItemPage from './pages/ItemPage'
import LoginPage from './pages/LoginPage'
import MenuPage from './pages/MenuPage'
import NotFoundPage from './pages/NotFoundPage'
import OrderDetailPage from './pages/OrderDetailPage'
import OrdersPage from './pages/OrdersPage'
import RegisterPage from './pages/RegisterPage'
import SearchPage from './pages/SearchPage'
import CounterPage from './pages/workspace/CounterPage'
import EmployeesPage from './pages/workspace/EmployeesPage'
import KitchenPage from './pages/workspace/KitchenPage'
import MyTimePage from './pages/workspace/MyTimePage'
import SchedulePage from './pages/workspace/SchedulePage'
import CamerasPage from './pages/workspace/CamerasPage'
import DashboardPage from './pages/workspace/DashboardPage'

export default function App() {
  return (
    <ThemeProvider>
    <AuthProvider>
      <CartProvider>
      <DietProvider>
        {/* Does nothing unless VITE_CLICKSTREAM_URL is set */}
        <Analytics />
        <Routes>
          {/* The "Who are you?" first screen */}
          <Route path="/" element={<GatewayPage />} />

          {/* Sign-in pages for the team and manager doors */}
          <Route element={<PlainLayout />}>
            <Route path="/team/login" element={<DoorLoginPage door="team" />} />
            <Route path="/manager/login" element={<DoorLoginPage door="manager" />} />
          </Route>

          {/* Role areas. RoleRoute decides what to SHOW; the backend enforces the real lock.
              The shell (title, navigation, clock) is chosen from the person's role. */}
          <Route element={<RoleRoute allowed={['KITCHEN', 'MANAGER']} />}>
            <Route element={<WorkspaceShell />}>
              <Route path="/kitchen" element={<KitchenPage />} />
            </Route>
          </Route>
          <Route element={<RoleRoute allowed={['STAFF', 'MANAGER']} />}>
            <Route element={<WorkspaceShell />}>
              <Route path="/counter" element={<CounterPage />} />
            </Route>
          </Route>
          <Route element={<RoleRoute allowed={['RIDER']} />}>
            <Route element={<WorkspaceShell />}>
              <Route path="/rider" element={<RiderPage />} />
            </Route>
          </Route>
          <Route element={<RoleRoute allowed={['KITCHEN', 'STAFF']} />}>
            <Route element={<WorkspaceShell />}>
              <Route path="/my-time" element={<MyTimePage />} />
            </Route>
          </Route>
          <Route element={<RoleRoute allowed={['MANAGER']} />}>
            <Route element={<WorkspaceShell />}>
              <Route path="/manager" element={<DashboardPage />} />
              <Route path="/manager/cameras" element={<CamerasPage />} />
              <Route path="/manager/orders" element={<ManagerOrdersPage />} />
              <Route path="/manager/employees" element={<EmployeesPage />} />
              <Route path="/manager/schedule" element={<SchedulePage />} />
            </Route>
          </Route>

          {/* The customer storefront */}
          <Route element={<Layout />}>
            <Route path="/store" element={<HomePage />} />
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
              <Route path="/account" element={<AccountPage />} />
              <Route path="/assistant" element={<AssistantPage />} />
              <Route path="/orders" element={<OrdersPage />} />
              <Route path="/orders/:id" element={<OrderDetailPage />} />
            </Route>
            <Route path="/branches" element={<BranchesPage />} />
            <Route path="/credits" element={<CreditsPage />} />
            <Route path="*" element={<NotFoundPage />} />
          </Route>
        </Routes>
      </DietProvider>
      </CartProvider>
    </AuthProvider>
    </ThemeProvider>
  )
}
