import { http } from './http'
import type { ApiResponse } from './types'

export interface CartItem {
  id: number
  productId: number
  productName: string
  productImage: string | null
  unitPrice: number
  quantity: number
  subtotal: number
  selected: boolean
  stock: number
  available: boolean
  productStatus: string
}

export interface CartData {
  items: CartItem[]
  totalQuantity: number
  selectedQuantity: number
  selectedAmount: number
}

export interface CartItemUpdate {
  quantity?: number
  selected?: boolean
}

export const getCart = () =>
  http.get<ApiResponse<CartData>>('/cart')

export const addCartItem = (productId: number, quantity: number) =>
  http.post<ApiResponse<CartData>>('/cart/items', { productId, quantity })

export const updateCartItem = (id: number, payload: CartItemUpdate) =>
  http.put<ApiResponse<CartData>>(`/cart/items/${id}`, payload)

export const deleteCartItem = (id: number) =>
  http.delete<ApiResponse<CartData>>(`/cart/items/${id}`)

export const clearCartItems = () =>
  http.delete<ApiResponse<CartData>>('/cart')
