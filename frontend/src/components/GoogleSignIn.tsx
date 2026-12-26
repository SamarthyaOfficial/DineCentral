import { useEffect, useRef, useState } from 'react'
import { useAuth } from '../auth/AuthProvider'
import { fetchConfig } from '../lib/api'

interface GoogleAccounts {
  initialize: (o: { client_id: string; callback: (r: { credential: string }) => void }) => void
  renderButton: (el: HTMLElement, o: Record<string, unknown>) => void
}
declare global {
  interface Window {
    google?: { accounts: { id: GoogleAccounts } }
  }
}

const SCRIPT = 'https://accounts.google.com/gsi/client'
/** Pauses between attempts to read the settings: the free server can take over a minute to wake. */
const RETRY_MS = [3000, 7000, 15000, 30000, 45000, 60000]

function loadGoogleScript(): Promise<void> {
  if (window.google) return Promise.resolve()
  return new Promise((resolve, reject) => {
    const script = document.createElement('script')
    script.src = SCRIPT
    script.async = true
    script.onload = () => resolve()
    script.onerror = () => {
      script.remove() // so a later visit can try again
      reject(new Error('Could not reach Google'))
    }
    document.head.appendChild(script)
  })
}

/**
 * Google's own "Sign in with Google" button. Google shows the account chooser and hands us a signed token,
 * which our SERVER verifies; we never see the person's Google password. Shows nothing if not configured.
 */
export default function GoogleSignIn({ onSignedIn }: { onSignedIn: () => void }) {
  const { signInWithGoogle } = useAuth()
  const box = useRef<HTMLDivElement>(null)
  const [clientId, setClientId] = useState<string | null | undefined>(undefined)
  const [error, setError] = useState<string | null>(null)
  // The latest callbacks, so Google's button does not have to be drawn again when they change.
  const handle = useRef<(credential: string) => void>(() => {})

  useEffect(() => {
    handle.current = (credential) => {
      setError(null)
      signInWithGoogle(credential)
        .then(onSignedIn)
        .catch((e: Error) => setError(e.message))
    }
  })

  // undefined = still asking; null = Google sign-in is not set up (or we gave up)
  useEffect(() => {
    let live = true
    let timer: ReturnType<typeof setTimeout> | undefined
    let attempt = 0
    const ask = () => {
      fetchConfig()
        .then((c) => live && setClientId(c.googleClientId))
        .catch(() => {
          if (!live) return
          if (attempt < RETRY_MS.length) timer = setTimeout(ask, RETRY_MS[attempt++])
          else setClientId(null)
        })
    }
    ask()
    return () => {
      live = false
      clearTimeout(timer)
    }
  }, [])

  useEffect(() => {
    if (!clientId) return
    let live = true
    loadGoogleScript()
      .then(() => {
        if (!live || !box.current || !window.google) return
        window.google.accounts.id.initialize({ client_id: clientId, callback: (r) => handle.current(r.credential) })
        window.google.accounts.id.renderButton(box.current, { theme: 'outline', size: 'large', width: 320, text: 'continue_with' })
      })
      .catch((e: Error) => live && setError(e.message))
    return () => {
      live = false
    }
  }, [clientId])

  if (clientId === null) return null
  if (clientId === undefined) {
    return <p role="status" className="mb-4 text-center text-sm text-gray-500">Loading Google sign-in… (the server may be waking up)</p>
  }
  return (
    <div className="mx-auto mb-4 flex max-w-sm flex-col items-center">
      <div ref={box} id="google-signin" />
      {error && <p role="alert" className="mt-2 rounded-lg bg-red-50 p-2 text-sm text-red-700">{error}</p>}
      <p className="mt-3 text-sm text-gray-500">or use your email</p>
    </div>
  )
}
