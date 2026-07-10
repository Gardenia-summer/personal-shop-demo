import { http } from './http'
import type { ApiResponse } from './types'

export interface UserInfo {
  id: number
  username: string
  email: string | null
  phone: string | null
  role: 'ADMIN' | 'USER'
}

export interface LoginRequest {
  username: string
  password: string
}

export interface RegisterRequest extends LoginRequest {
  email?: string
  phone?: string
}

export interface LoginResult {
  token: string
  tokenType: string
  expiresIn: number
  user: UserInfo
}

export const login = (payload: LoginRequest) =>
  http.post<ApiResponse<LoginResult>>('/auth/login', payload)

export const register = (payload: RegisterRequest) =>
  http.post<ApiResponse<UserInfo>>('/auth/register', payload)

export const getCurrentUser = () =>
  http.get<ApiResponse<UserInfo>>('/auth/me')
