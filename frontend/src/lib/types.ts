// These interfaces mirror the backend DTOs (CategoryDto, MenuItemDto, BranchDto).
// If the backend shape changes, TypeScript will point at every place that breaks.
export interface Category {
  id: number
  slug: string
  name: string
  emoji: string
}

export interface MenuItem {
  id: number
  name: string
  description: string
  price: number // dollars, e.g. 9.5. Display only; the SERVER recalculates real totals later.
  vegetarian: boolean
  categorySlug: string
  categoryName: string
  emoji: string | null // draws the placeholder art
  imageUrl: string | null // path of a real photo, or null for the placeholder
  details: string | null // longer "what is this dish" text
  tasteTags: string[] // e.g. ['spicy', 'tangy']
}

// One smart-search hit: the dish, how strong the match is, and WHY it matched.
export interface MoodResult {
  item: MenuItem
  score: number
  matchedTags: string[]
}

export interface Branch {
  id: number
  name: string
  address: string
  phone: string | null // `string | null` is a union type: it's a string OR null
}

// ---- Phase 2: auth, orders, payments (mirror the backend DTOs) ----
export type Role = 'CUSTOMER' | 'KITCHEN' | 'STAFF' | 'MANAGER' | 'RIDER' // a union of exact string values

export interface User {
  id: number
  email: string
  fullName: string
  role: Role
  branchId: number | null // which branch an employee works at; null for customers and managers
  googleLinked?: boolean
}

export interface AuthResponse {
  token: string
  expiresInSeconds: number
  user: User
}

export type OrderStatus = 'PENDING_PAYMENT' | 'PAID' | 'PREPARING' | 'READY' | 'OUT_FOR_DELIVERY' | 'COMPLETED' | 'CANCELLED'

export interface OrderLine {
  menuItemId: number
  name: string
  unitPrice: number
  quantity: number
  lineTotal: number
}

export interface Order {
  id: number
  status: OrderStatus
  total: number
  branchId: number
  branchName: string
  createdAt: string // ISO timestamp
  paidAt: string | null
  items: OrderLine[]
  fulfilmentType?: 'PICKUP' | 'DELIVERY'
  deliveryFee?: number
  deliveryAddress?: string | null
  deliveryPhone?: string | null
  riderName?: string | null
  trackingUrl?: string | null
  outForDeliveryAt?: string | null
  deliveredAt?: string | null
}

// The placeholder overview each role-locked area returns (real screens come in later phases).
export interface AreaOverview {
  area: string
  message: string
  branchId: number | null
}

// What the kitchen and counter screens receive: no prices, no customer details.
export interface KitchenOrder {
  id: number
  status: OrderStatus
  paidAt: string | null
  branchId: number
  items: { name: string; quantity: number }[]
  fulfilmentType?: 'PICKUP' | 'DELIVERY'
}

// ---- Phase 5: staff time, employees, shifts ----
export interface WorkSession {
  id: number
  clockIn: string
  clockOut: string | null
  minutes: number
}

export interface ClockStatus {
  clockedIn: boolean
  since: string | null
  recent: WorkSession[]
}

export interface Employee {
  id: number
  email: string
  fullName: string
  role: Role
  branchId: number | null
  phone: string | null
  jobTitle: string | null
  hiredOn: string | null
  active: boolean
  clockedIn: boolean
}

export interface Shift {
  id: number
  userId: number
  fullName: string
  branchId: number
  startsAt: string
  endsAt: string
  note: string | null
}

export interface AttendanceRow {
  userId: number
  fullName: string
  role: Role
  clockIn: string
  clockOut: string | null
  minutes: number
  open: boolean
}

export interface AttendanceReport {
  date: string
  branchId: number
  rows: AttendanceRow[]
  totalMinutes: number
  stillClockedIn: number
}

// ---- Phase 6: manager dashboard ----
export interface DashboardData {
  branchId: number | null
  days: number
  kpis: {
    ordersToday: number
    revenueToday: number
    ordersInRange: number
    revenueInRange: number
    averageOrderValue: number
    activeOrders: number
    staffClockedIn: number
  }
  daily: { date: string; orders: number; revenue: number }[]
  topDishes: { name: string; quantity: number; revenue: number }[]
  branches: { branchId: number; name: string; orders: number; revenue: number }[]
}

export interface CheckoutResponse {
  checkoutUrl: string
  provider: 'stripe' | 'mock'
}

// What we SEND when creating an order: ids and quantities only, never prices.
export interface CreateOrderPayload {
  branchId: number
  items: { menuItemId: number; quantity: number }[]
  delivery?: { address: string; phone: string } // leave out for pick-up
}

/** One message in an order's chat (customer <-> kitchen). */
export interface ChatMessage {
  id: number
  orderId: number
  senderId: number
  senderRole: Role
  senderName: string
  body: string
  createdAt: string
}

// ---- food assistant ----
/** A health condition or allergy the assistant can take into account (the server owns the list and the rules). */
export interface AssistantCondition {
  code: string
  label: string
  description: string
}

/** A suggested dish, with the plain-language reasons it fits the person's conditions. */
export interface AssistantDish extends MenuItem {
  reasons: string[]
}

export interface AssistantReply {
  reply: string
  dishes: AssistantDish[]
  /** The conditions that were applied (from the chips and from what the person wrote). */
  conditions: { code: string; label: string }[]
  /** True when the wording came from the AI model; false when it is the built-in rule-based answer. */
  aiPowered: boolean
  disclaimer: string
}

export interface AssistantTurn {
  role: 'user' | 'assistant'
  content: string
}

/** One page of the whole restaurant's order history (managers). */
export interface OrderHistory {
  orders: {
    id: number
    status: OrderStatus
    total: number
    branchName: string
    customerName: string
    createdAt: string
    paidAt: string | null
    items: { name: string; quantity: number }[]
  }[]
  page: number
  totalPages: number
  totalOrders: number
}

export interface PublicConfig {
  googleClientId: string | null
  deliveryFee: number
}

export interface RiderDelivery {
  id: number
  status: OrderStatus
  address: string
  phone: string | null // only for the rider who took the order
  total: number
  branchName: string
  mine: boolean
  items: { name: string; quantity: number }[]
}

export interface RiderBoard {
  open: RiderDelivery[]
  mine: RiderDelivery[]
}
