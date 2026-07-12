import { http } from './http'
import type { ApiResponse } from './types'

export interface Address {
  id: number
  receiverName: string
  receiverPhone: string
  province: string
  city: string
  district: string
  detailAddress: string
  isDefault: boolean
}

export interface AddressRequest {
  receiverName: string
  receiverPhone: string
  province: string
  city: string
  district: string
  detailAddress: string
  isDefault?: boolean
}

export const getAddresses = () =>
  http.get<ApiResponse<Address[]>>('/addresses')

export const createAddress = (payload: AddressRequest) =>
  http.post<ApiResponse<Address>>('/addresses', payload)

export const updateAddress = (id: number, payload: AddressRequest) =>
  http.put<ApiResponse<Address>>(`/addresses/${id}`, payload)

export const deleteAddress = (id: number) =>
  http.delete<ApiResponse<null>>(`/addresses/${id}`)

export const setDefaultAddress = (id: number) =>
  http.put<ApiResponse<Address>>(`/addresses/${id}/default`)
