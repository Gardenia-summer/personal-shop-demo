import { http } from './http'
import type { ApiResponse } from './types'
import type { OrderStatus, PaymentStatus } from './orders'

export interface Payment {
  paymentNo: string
  orderNo: string
  userId: number
  provider: 'MOCK'
  status: PaymentStatus
  amount: number
  paidAt: string | null
  orderStatus: OrderStatus
}

export interface MockPaymentRequest {
  paymentNo: string
  amount: number
}

export interface MockPaymentResult {
  payment: Payment
  idempotent: boolean
  resultMessage: string
}

export const getPayment = (paymentNo: string) =>
  http.get<ApiResponse<Payment>>(`/payments/${encodeURIComponent(paymentNo)}`)

export const mockPaymentSuccess = (payload: MockPaymentRequest) =>
  http.post<ApiResponse<MockPaymentResult>>('/payments/mock/success', payload)

export const mockPaymentFail = (payload: MockPaymentRequest) =>
  http.post<ApiResponse<MockPaymentResult>>('/payments/mock/fail', payload)

export const mockPaymentTimeout = (payload: MockPaymentRequest) =>
  http.post<ApiResponse<MockPaymentResult>>('/payments/mock/timeout', payload)
