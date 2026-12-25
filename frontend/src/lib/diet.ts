export type Diet = 'all' | 'veg' | 'nonveg'

export const isDiet = (v: unknown): v is Diet => v === 'all' || v === 'veg' || v === 'nonveg'

/** What to send to the API: nothing at all for "everything". */
export const dietParam = (d: Diet): 'veg' | 'nonveg' | undefined => (d === 'all' ? undefined : d)
