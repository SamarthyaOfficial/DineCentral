import { clearSession, getToken } from './authStore'
import { apiUrl } from './backend'
import type {
  AreaOverview,
  AssistantCondition,
  AssistantReply,
  AssistantTurn,
  AuthResponse,
  Branch,
  Category,
  AttendanceReport,
  CheckoutResponse,
  ClockStatus,
  DashboardData,
  Employee,
  CreateOrderPayload,
  KitchenOrder,
  MenuItem,
  MoodResult,
  Order,
  OrderHistory,
  OrderStatus,
  PublicConfig,
  RiderBoard,
  Shift,
  User,
} from './types'

/** An error that remembers the HTTP status, so the UI can react to 401/409/422 differently. */
export class ApiError extends Error {
  status: number
  fields: Record<string, string>

  constructor(status: number, message: string, fields: Record<string, string> = {}) {
    super(message)
    this.status = status
    this.fields = fields
  }
}

/** Turns the backend's problem-details JSON ({ detail, fields }) into a readable message. */
export function describeProblem(status: number, body: unknown): { message: string; fields: Record<string, string> } {
  const b = (body ?? {}) as { detail?: string; fields?: Record<string, string> }
  const fields = b.fields ?? {}
  const fieldText = Object.entries(fields)
    .map(([name, msg]) => `${name}: ${msg}`)
    .join('; ')
  const message = fieldText || b.detail || (status === 404 ? 'Not found' : `Server error (HTTP ${status})`)
  return { message, fields }
}

// One helper for every request. <T> = the type the caller expects back.
// If the user is logged in, the JWT goes in the Authorization header automatically.
async function request<T>(method: 'GET' | 'POST' | 'PATCH' | 'DELETE', url: string, body?: unknown): Promise<T> {
  const token = getToken()
  const res = await fetch(apiUrl(url), {
    method,
    headers: {
      ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body !== undefined ? JSON.stringify(body) : undefined,
  })

  if (!res.ok) {
    const parsed: unknown = await res.json().catch(() => null) // the error body may not be JSON
    // A 401 while holding a token means it expired or is invalid: drop it so the UI shows "log in".
    if (res.status === 401 && token) clearSession()
    const { message, fields } = describeProblem(res.status, parsed)
    throw new ApiError(res.status, message, fields)
  }
  if (res.status === 204) return undefined as T // "no content" (e.g. after a delete)
  return (await res.json()) as T
}

// ---- menu (public) ----
export const fetchCategories = () => request<Category[]>('GET', '/api/categories')

export interface ItemFilters {
  category?: string
  q?: string
  diet?: 'veg' | 'nonveg' // leave out for "everything"
}

export function fetchItems(filters: ItemFilters = {}): Promise<MenuItem[]> {
  const params = new URLSearchParams() // builds ?category=pizza&q=chicken and escapes safely
  if (filters.category) params.set('category', filters.category)
  if (filters.q) params.set('q', filters.q)
  if (filters.diet) params.set('diet', filters.diet)
  const qs = params.toString()
  return request<MenuItem[]>('GET', `/api/menu-items${qs ? `?${qs}` : ''}`)
}

/** "Smart" search by mood/taste. Returns dishes with the reasons they matched. */
export function fetchMoodSearch(q: string, diet?: 'veg' | 'nonveg'): Promise<MoodResult[]> {
  const params = new URLSearchParams({ q })
  if (diet) params.set('diet', diet)
  return request<MoodResult[]>('GET', `/api/search/mood?${params.toString()}`)
}

export const fetchItem = (id: number) => request<MenuItem>('GET', `/api/menu-items/${id}`)
export const fetchBranches = () => request<Branch[]>('GET', '/api/branches')

// ---- auth ----
export const register = (email: string, password: string, fullName: string) =>
  request<AuthResponse>('POST', '/api/auth/register', { email, password, fullName })

export const login = (email: string, password: string) =>
  request<AuthResponse>('POST', '/api/auth/login', { email, password })

export const fetchMe = () => request<User>('GET', '/api/auth/me')

// ---- kitchen and counter (role-locked; managers must pass a branchId) ----
const branchQuery = (branchId?: number) => (branchId ? `?branchId=${branchId}` : '')
export const fetchKitchenOrders = (branchId?: number) =>
  request<KitchenOrder[]>('GET', `/api/kitchen/orders${branchQuery(branchId)}`)
export const moveKitchenOrder = (orderId: number, status: 'PREPARING' | 'READY' | 'COMPLETED') =>
  request<KitchenOrder>('POST', `/api/kitchen/orders/${orderId}/status`, { status })
export const fetchCounterOrders = (branchId?: number) =>
  request<KitchenOrder[]>('GET', `/api/counter/orders${branchQuery(branchId)}`)
export const completeCounterOrder = (orderId: number) =>
  request<KitchenOrder>('POST', `/api/counter/orders/${orderId}/complete`)

// ---- my own time clock (kitchen and counter staff) ----
export const fetchMyClock = () => request<ClockStatus>('GET', '/api/me/clock')
export const clockIn = () => request<ClockStatus>('POST', '/api/me/clock/in')
export const clockOut = () => request<ClockStatus>('POST', '/api/me/clock/out')
export const fetchMyShifts = () => request<Shift[]>('GET', '/api/me/shifts')

// ---- manager: employees, shifts, attendance ----
export const fetchEmployees = (branchId?: number) =>
  request<Employee[]>('GET', `/api/manager/employees${branchQuery(branchId)}`)

export interface NewEmployee {
  email: string
  fullName: string
  role: 'KITCHEN' | 'STAFF' | 'RIDER'
  branchId: number
  password: string
  phone?: string
  jobTitle?: string
}
export const createEmployee = (e: NewEmployee) => request<Employee>('POST', '/api/manager/employees', e)
export const updateEmployee = (id: number, changes: { active?: boolean; phone?: string; jobTitle?: string; branchId?: number }) =>
  request<Employee>('PATCH', `/api/manager/employees/${id}`, changes)

export const fetchShifts = (branchId: number, from: string, to: string) =>
  request<Shift[]>('GET', `/api/manager/shifts?branchId=${branchId}&from=${from}&to=${to}`)
export const createShift = (s: { userId: number; startsAt: string; endsAt: string; note?: string }) =>
  request<Shift>('POST', '/api/manager/shifts', s)
export const deleteShift = (id: number) => request<void>('DELETE', `/api/manager/shifts/${id}`)
export const fetchAttendance = (branchId: number, date: string) =>
  request<AttendanceReport>('GET', `/api/manager/attendance?branchId=${branchId}&date=${date}`)

export const fetchDashboard = (days: number, branchId?: number) =>
  request<DashboardData>('GET', `/api/manager/dashboard?days=${days}${branchId ? `&branchId=${branchId}` : ''}`)

// ---- role-locked areas (the SERVER decides who may call these) ----
export const fetchOverview = (area: 'kitchen' | 'counter' | 'manager') =>
  request<AreaOverview>('GET', `/api/${area}/overview`)

// ---- orders (login required) ----
export const createOrder = (payload: CreateOrderPayload) => request<Order>('POST', '/api/orders', payload)
export const startCheckout = (orderId: number) =>
  request<CheckoutResponse>('POST', `/api/orders/${orderId}/checkout`)
export const confirmPayment = (orderId: number, reference: string) =>
  request<Order>('POST', `/api/orders/${orderId}/confirm-payment`, { reference })
export const fetchOrders = () => request<Order[]>('GET', '/api/orders')
export const fetchOrder = (id: number) => request<Order>('GET', `/api/orders/${id}`)

/** The customer confirms they picked up their own ready order. */
export const markOrderCollected = (orderId: number) => request<Order>('POST', `/api/orders/${orderId}/collected`)

// ---- public settings and Google sign-in ----
export const fetchConfig = () => request<PublicConfig>('GET', '/api/config')
export const loginWithGoogle = (credential: string) => request<AuthResponse>('POST', '/api/auth/google', { credential })

// ---- rider ----
export const fetchRiderBoard = () => request<RiderBoard>('GET', '/api/rider/orders')
export const riderAction = (orderId: number, action: 'accept' | 'picked-up' | 'delivered') =>
  request<void>('POST', `/api/rider/orders/${orderId}/${action}`)

// ---- my account ----
export const renameMe = (fullName: string) => request<User>('PATCH', '/api/auth/me', { fullName })
export const changePassword = (currentPassword: string, newPassword: string) =>
  request<void>('POST', '/api/auth/me/password', { currentPassword, newPassword })

// ---- manager: whole-restaurant order history ----
export function fetchOrderHistory(filters: { branchId?: number; status?: OrderStatus; page: number }): Promise<OrderHistory> {
  const params = new URLSearchParams({ page: String(filters.page) })
  if (filters.branchId) params.set('branchId', String(filters.branchId))
  if (filters.status) params.set('status', filters.status)
  return request<OrderHistory>('GET', `/api/manager/orders?${params.toString()}`)
}

// ---- food assistant (needs a login) ----
export const fetchAssistantConditions = () => request<AssistantCondition[]>('GET', '/api/assistant/conditions')
export const askAssistant = (messages: AssistantTurn[], conditions: string[]) =>
  request<AssistantReply>('POST', '/api/assistant/chat', { messages, conditions })
