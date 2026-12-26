import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { api, clearTokens, getAccessToken, storeTokens } from '../api/client'
import type { ApiResponse, AuthSession } from '../api/types'

type AuthContextValue = {
  session: AuthSession | null
  loading: boolean
  login: (email: string, password: string, totpCode?: string) => Promise<void>
  register: (payload: {
    firstName: string
    lastName: string
    email: string
    password: string
    organizationName: string
  }) => Promise<void>
  acceptInvitation: (payload: {
    token: string
    firstName?: string
    lastName?: string
    password: string
  }) => Promise<void>
  logout: () => Promise<void>
  applySession: (session: AuthSession) => void
  hasPermission: (permission: string) => boolean
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<AuthSession | null>(null)
  const [loading, setLoading] = useState(() => Boolean(getAccessToken()))

  useEffect(() => {
    const token = getAccessToken()
    if (!token) {
      setLoading(false)
      return
    }
    api.get<ApiResponse<AuthSession>>('/api/v1/auth/me')
      .then((response) => setSession(response.data.data))
      .catch(() => {
        clearTokens()
        setSession(null)
      })
      .finally(() => setLoading(false))
  }, [])

  const value = useMemo<AuthContextValue>(() => ({
    session,
    loading,
    async login(email, password, totpCode) {
      const response = await api.post<ApiResponse<AuthSession>>('/api/v1/auth/login', { email, password, totpCode: totpCode || undefined })
      apply(response.data.data)
    },
    async register(payload) {
      const response = await api.post<ApiResponse<AuthSession>>('/api/v1/auth/register', payload)
      apply(response.data.data)
    },
    async acceptInvitation(payload) {
      const response = await api.post<ApiResponse<AuthSession>>('/api/v1/auth/invitations/accept', payload)
      apply(response.data.data)
    },
    async logout() {
      const refreshToken = localStorage.getItem('engage.refreshToken')
      try {
        await api.post('/api/v1/auth/logout', { refreshToken })
      } finally {
        clearTokens()
        setSession(null)
      }
    },
    applySession(next) {
      apply(next)
    },
    hasPermission(permission) {
      return session?.permissions.includes(permission) ?? false
    },
  }), [session])

  function apply(next: AuthSession) {
    if (next.accessToken && next.refreshToken) {
      storeTokens(next.accessToken, next.refreshToken)
    }
    setSession(next)
  }

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth must be used within AuthProvider')
  }
  return context
}
