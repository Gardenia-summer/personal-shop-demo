import { http } from './http'
import type { ApiResponse } from './types'

export type ProductStatus = 'DRAFT' | 'ON_SALE' | 'OFF_SALE'

export interface Product {
  id: number
  name: string
  subtitle: string | null
  description: string | null
  categoryId: number
  categoryName: string | null
  price: number
  stock: number
  coverImage: string | null
  status: ProductStatus
  sort: number
  createdAt: string
  updatedAt: string
}

export interface ProductCategory {
  id: number
  name: string
  parentId: number
}

export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
  pages: number
}

export interface ProductQuery {
  page?: number
  size?: number
  keyword?: string
  categoryId?: number
  status?: ProductStatus
}

export interface ProductCreateRequest {
  name: string
  subtitle?: string
  description?: string
  categoryId: number
  price: number
  stock: number
  coverImage?: string
  sort?: number
}

export type ProductUpdateRequest = Omit<ProductCreateRequest, 'stock'>

export const getProducts = (params: ProductQuery) =>
  http.get<ApiResponse<PageResult<Product>>>('/products', { params })

export const getProduct = (id: number) =>
  http.get<ApiResponse<Product>>(`/products/${id}`)

export const getProductCategories = () =>
  http.get<ApiResponse<ProductCategory[]>>('/products/categories')

export const getAdminProducts = (params: ProductQuery) =>
  http.get<ApiResponse<PageResult<Product>>>('/admin/products', { params })

export const getAdminProduct = (id: number) =>
  http.get<ApiResponse<Product>>(`/admin/products/${id}`)

export const createProduct = (payload: ProductCreateRequest) =>
  http.post<ApiResponse<Product>>('/admin/products', payload)

export const updateProduct = (id: number, payload: ProductUpdateRequest) =>
  http.put<ApiResponse<Product>>(`/admin/products/${id}`, payload)

export const deleteProduct = (id: number) =>
  http.delete<ApiResponse<null>>(`/admin/products/${id}`)

export const updateProductStatus = (id: number, status: ProductStatus) =>
  http.put<ApiResponse<Product>>(`/admin/products/${id}/status`, { status })

export const updateProductStock = (id: number, stock: number) =>
  http.put<ApiResponse<Product>>(`/admin/products/${id}/stock`, { stock })
