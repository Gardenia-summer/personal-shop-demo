import { http } from './http'
import type { ApiResponse } from './types'

export type OrderStatus =
  | 'PENDING_PAYMENT'
  | 'PAID'
  | 'SHIPPED'
  | 'COMPLETED'
  | 'CANCELLED'
  | 'REFUNDED'

export type PaymentStatus = 'INIT' | 'SUCCESS' | 'FAILED' | 'TIMEOUT' | 'CLOSED'

export interface OrderCreateItemRequest {
  productId: number
  quantity: number
}

export interface OrderCreateRequest {
  addressId: number
  items: OrderCreateItemRequest[]
}

export interface OrderCreateResult {
  orderNo: string
  paymentNo: string
  payAmount: number
}

export interface OrderItem {
  id: number
  productId: number
  productName: string
  productImage: string | null
  unitPrice: number
  quantity: number
  subtotal: number
}

export interface OrderSummary {
  orderNo: string
  userId: number
  username: string | null
  status: OrderStatus
  totalAmount: number
  payAmount: number
  paymentNo: string
  totalQuantity: number
  itemCount: number
  firstProductName: string | null
  firstProductImage: string | null
  createdAt: string
}

export interface OrderDetail {
  orderNo: string
  userId: number
  username: string | null
  status: OrderStatus
  totalAmount: number
  payAmount: number
  receiverName: string
  receiverPhone: string
  receiverAddress: string
  shippingCompany: string | null
  trackingNo: string | null
  paymentNo: string
  paymentProvider: 'MOCK' | null
  paymentStatus: PaymentStatus | null
  paidAt: string | null
  shippedAt: string | null
  completedAt: string | null
  cancelledAt: string | null
  createdAt: string
  items: OrderItem[]
}

export interface OrderPage<T> {
  records: T[]
  total: number
  page: number
  size: number
  pages: number
}

export interface OrderQuery {
  page?: number
  size?: number
  status?: OrderStatus
  orderNo?: string
}

export interface OrderShipRequest {
  shippingCompany: string
  trackingNo: string
}

export const createOrder = (payload: OrderCreateRequest) =>
  http.post<ApiResponse<OrderCreateResult>>('/orders', payload)

export const getOrders = (params: OrderQuery) =>
  http.get<ApiResponse<OrderPage<OrderSummary>>>('/orders', { params })

export const getOrder = (orderNo: string) =>
  http.get<ApiResponse<OrderDetail>>(`/orders/${encodeURIComponent(orderNo)}`)

export const cancelOrder = (orderNo: string) =>
  http.put<ApiResponse<OrderDetail>>(`/orders/${encodeURIComponent(orderNo)}/cancel`)

export const confirmOrder = (orderNo: string) =>
  http.put<ApiResponse<OrderDetail>>(`/orders/${encodeURIComponent(orderNo)}/confirm`)

export const getAdminOrders = (params: OrderQuery) =>
  http.get<ApiResponse<OrderPage<OrderSummary>>>('/admin/orders', { params })

export const getAdminOrder = (orderNo: string) =>
  http.get<ApiResponse<OrderDetail>>(`/admin/orders/${encodeURIComponent(orderNo)}`)

export const shipAdminOrder = (orderNo: string, payload: OrderShipRequest) =>
  http.put<ApiResponse<OrderDetail>>(
    `/admin/orders/${encodeURIComponent(orderNo)}/ship`,
    payload
  )
