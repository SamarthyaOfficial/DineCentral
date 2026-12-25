import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'

import { isDiet, type Diet } from '../lib/diet'

const KEY = 'dinecentral.diet'

interface DietApi {
  diet: Diet
  setDiet: (d: Diet) => void
}

const DietContext = createContext<DietApi | null>(null)

/** Remembers the visitor's veg / non-veg choice across pages and visits. */
export function DietProvider({ children }: { children: ReactNode }) {
  const [diet, setDiet] = useState<Diet>(() => {
    try {
      const saved = localStorage.getItem(KEY)
      return isDiet(saved) ? saved : 'all'
    } catch {
      return 'all'
    }
  })

  useEffect(() => {
    try {
      localStorage.setItem(KEY, diet)
    } catch {
      // ignore: the filter still works for this visit
    }
  }, [diet])

  const value = useMemo(() => ({ diet, setDiet }), [diet])
  return <DietContext.Provider value={value}>{children}</DietContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useDiet(): DietApi {
  const ctx = useContext(DietContext)
  if (!ctx) throw new Error('useDiet must be used inside <DietProvider>')
  return ctx
}
