import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import * as api from '../lib/api'
import { clearSession, loadSession, saveSession, type Session } from '../lib/authStore'
import type { User } from '../lib/types'

interface AuthApi {
  user: User | null
  signIn: (email: string, password: string) => Promise<void>
  signUp: (email: string, password: string, fullName: string) => Promise<void>
  signOut: () => void
}

const AuthContext = createContext<AuthApi | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<Session | null>(loadSession)

  // Keep React in sync when the session changes outside React (e.g. api.ts clears an expired token,
  // or another browser tab logs out).
  useEffect(() => {
    const sync = () => setSession(loadSession())
    window.addEventListener('dinecentral:auth-changed', sync)
    window.addEventListener('storage', sync)
    return () => {
      window.removeEventListener('dinecentral:auth-changed', sync)
      window.removeEventListener('storage', sync)
    }
  }, [])

  const signIn = useCallback(async (email: string, password: string) => {
    const res = await api.login(email, password)
    saveSession({ token: res.token, user: res.user })
  }, [])

  const signUp = useCallback(async (email: string, password: string, fullName: string) => {
    const res = await api.register(email, password, fullName)
    saveSession({ token: res.token, user: res.user })
  }, [])

  const value = useMemo<AuthApi>(
    () => ({ user: session?.user ?? null, signIn, signUp, signOut: clearSession }),
    [session, signIn, signUp],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth(): AuthApi {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>')
  return ctx
}
