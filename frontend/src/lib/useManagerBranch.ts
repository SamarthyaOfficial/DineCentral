import { useEffect, useState } from 'react'
import { fetchBranches } from './api'

/** For managers: which branch are we looking at? Starts on the first one once the list arrives. */
export function useManagerBranch(enabled: boolean): [number | null, (id: number) => void] {
  const [branch, setBranch] = useState<number | null>(null)
  useEffect(() => {
    if (!enabled) return
    let cancelled = false
    fetchBranches().then((list) => {
      if (!cancelled) setBranch((current) => current ?? list[0]?.id ?? null)
    })
    return () => {
      cancelled = true
    }
  }, [enabled])
  return [branch, setBranch]
}
