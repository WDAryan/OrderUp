export type UserRole =
  | 'STUDENT'
  | 'STAFF'
  | 'CANTEEN_ADMIN'
  | 'KITCHEN_STAFF'
  | 'PICKUP_STAFF'

export type MealSessionName = 'BREAKFAST' | 'LUNCH' | 'DINNER'

export type OrderStatus =
  | 'PENDING_PAYMENT'
  | 'CONFIRMED'
  | 'PREPARING'
  | 'READY'
  | 'COLLECTED'
  | 'CANCELLED'
  | 'PAYMENT_FAILED'

export interface AuthResponse {
  userId: number
  name: string
  email: string
  role: UserRole
  accessToken: string
  tokenType: string
  expiresInSeconds: number
}

export interface MenuItem {
  id: number
  foodItemId: number
  name: string
  description: string | null
  category: string
  price: number
  available: boolean
}

export interface DailyMenu {
  id: number
  menuDate: string
  session: MealSessionName
  serviceStartAt: string
  orderingCutoffAt: string
  settlementDeadlineAt: string
  status: 'DRAFT' | 'PUBLISHED' | 'CLOSED' | 'COMPLETED'
  items: MenuItem[]
}

export interface FoodItem {
  id: number
  name: string
  description: string | null
  category: string
  active: boolean
}

export interface MealSession {
  id: number
  name: MealSessionName
  defaultStartTime: string | null
  defaultEndTime: string | null
  active: boolean
}

export interface OrderItem {
  menuItemId: number
  name: string
  quantity: number
  unitPrice: number
  lineTotal: number
}

export interface CustomerOrder {
  id: number
  menuId: number
  menuDate: string
  session: MealSessionName
  totalAmount: number
  status: OrderStatus
  orderingCutoffAt: string
  createdAt: string | null
  items: OrderItem[]
}

export interface AdminOrder extends CustomerOrder {
  customerName: string
  customerEmail: string
}

export interface OperationalAccount {
  id: number
  name: string
  email: string
  role: UserRole
}

export interface DemandItem {
  menuItemId: number
  name: string
  quantity: number
  totalValue: number
}

export interface DemandReport {
  date: string
  session: MealSessionName
  generatedAt: string
  confirmedOrderCount: number
  items: DemandItem[]
}

export interface SessionDashboardSummary {
  session: MealSessionName
  totalOrders: number
  confirmedOrders: number
  collectedOrders: number
}

export interface DashboardData {
  date: string
  totalOrders: number
  confirmedOrders: number
  pendingPaymentOrders: number
  collectedOrders: number
  mealsServed: number
  confirmedRevenue: number
  sessions: SessionDashboardSummary[]
}

export interface PickupToken {
  orderId: number
  token: string
}

export interface PickupResult {
  orderId: number
  customerName: string
  status: OrderStatus
  collectedAt: string
  verifiedBy: string
}
