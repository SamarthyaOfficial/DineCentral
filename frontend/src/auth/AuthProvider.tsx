import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import * as api from '../lib/api'
import { clearSession, loadSession, saveSession, type Session } from '../lib/authStore'
import { wrongDoorMessage } from '../lib/roles'
import type { Role, User } from '../lib/types'

interface AuthApi {
  user: User | null
  /** Logs in and returns the user. If `allowedRoles` is given and the account's REAL role is not in it, nothing is saved and an error is thrown. */
  signIn: (email: string, password: string, allowedRoles?: Role[]) => Promise<User>
  signUp: (email: string, password: string, fullName: string) => Promise<void>
  signInWithGoogle: (credential: string) => Promise<void>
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

  const signIn = useCallback(async (email: string, password: string, allowedRoles?: Role[]) => {
    const res = await api.login(email, password)
    // The door is only a hint: the server told us the real role, and we check it BEFORE keeping the session.
    if (allowedRoles && !allowedRoles.includes(res.user.role)) {
      throw new Error(wrongDoorMessage(res.user.role))
    }
    saveSession({ token: res.token, user: res.user })
    return res.user
  }, [])

  const signUp = useCallback(async (email: string, password: string, fullName: string) => {
    const res = await api.register(email, password, fullName)
    saveSession({ token: res.token, user: res.user })
  }, [])

  const signInWithGoogle = useCallback(async (credential: string) => {
    const res = await api.loginWithGoogle(credential)
    saveSession({ token: res.token, user: res.user })
  }, [])

  const value = useMemo<AuthApi>(
    () => ({ user: session?.user ?? null, signIn, signUp, signInWithGoogle, signOut: clearSession }),
    [session, signIn, signUp, signInWithGoogle],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth(): AuthApi {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>')
  return ctx
}
