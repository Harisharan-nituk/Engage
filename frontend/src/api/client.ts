import axios, { AxiosError } from 'axios'
import type { ApiResponse } from './types'

const ACCESS_KEY = 'engage.accessToken'
const REFRESH_KEY = 'engage.refreshToken'

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080',
  headers: { 'Content-Type': 'application/json' },
})

export function getAccessToken() {
  return localStorage.getItem(ACCESS_KEY)
}

export function getRefreshToken() {
  return localStorage.getItem(REFRESH_KEY)
}

export function storeTokens(accessToken: string, refreshToken: string) {
  localStorage.setItem(ACCESS_KEY, accessToken)
  localStorage.setItem(REFRESH_KEY, refreshToken)
}

export function clearTokens() {
  localStorage.removeItem(ACCESS_KEY)
  localStorage.removeItem(REFRESH_KEY)
}

api.interceptors.request.use((config) => {
  const token = getAccessToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

let refreshPromise: Promise<string | null> | null = null

api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError<ApiResponse<unknown>>) => {
    const original = error.config
    if (!original || error.response?.status !== 401 || original.url?.includes('/api/v1/auth/')) {
      return Promise.reject(error)
    }
    if (!refreshPromise) {
      refreshPromise = refreshAccessToken().finally(() => {
        refreshPromise = null
      })
    }
    const nextToken = await refreshPromise
    if (!nextToken) {
      clearTokens()
      return Promise.reject(error)
    }
    original.headers.Authorization = `Bearer ${nextToken}`
    return api(original)
  },
)

async function refreshAccessToken() {
  const refreshToken = getRefreshToken()
  if (!refreshToken) {
    return null
  }
  try {
    const response = await axios.post<ApiResponse<{ accessToken: string; refreshToken: string }>>(
      `${api.defaults.baseURL}/api/v1/auth/refresh`,
      { refreshToken },
    )
    storeTokens(response.data.data.accessToken, response.data.data.refreshToken)
    return response.data.data.accessToken
  } catch {
    return null
  }
}

export function apiErrorMessage(error: unknown) {
  if (axios.isAxiosError<ApiResponse<unknown>>(error)) {
    return error.response?.data?.message ?? error.message
  }
  if (error instanceof Error) {
    return error.message
  }
  return 'Something went wrong'
}
