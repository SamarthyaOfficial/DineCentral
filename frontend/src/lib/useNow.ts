import { useEffect, useState } from 'react'

/** The current time, refreshed every `everyMs`, so "5 min ago" labels keep counting up. */
export function useNow(everyMs = 30_000): number {
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => {
    const id = setInterval(() => setNow(Date.now()), everyMs)
    return () => clearInterval(id)
  }, [everyMs])
  return now
}

export function minutesAgo(iso: string | null, now: number): string {
  if (!iso) return ''
  const mins = Math.max(0, Math.floor((now - new Date(iso).getTime()) / 60_000))
  return mins < 1 ? 'just now' : `${mins} min ago`
}
