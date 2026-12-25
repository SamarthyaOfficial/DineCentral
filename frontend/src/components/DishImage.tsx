import { useState } from 'react'
import type { MenuItem } from '../lib/types'

// Placeholder art: a colour gradient per category with the dish's emoji on top.
const GRADIENTS: Record<string, [string, string]> = {
  starters: ['#bbf7d0', '#fde68a'],
  pizza: ['#fecaca', '#fed7aa'],
  pasta: ['#fde68a', '#fdba74'],
  mains: ['#fda4af', '#fcd34d'],
  desserts: ['#fbcfe8', '#ddd6fe'],
  drinks: ['#bae6fd', '#a5f3fc'],
}
const FALLBACK: [string, string] = ['#e5e7eb', '#d1d5db']

type Size = 'thumb' | 'hero'

/**
 * Shows the dish photo if the dish has one (and it loads); otherwise placeholder art.
 * Swapping in real photos later needs no code change: put the file in public/dishes/ and set the
 * dish's image_url. Fixed width/height stop the page jumping while images load.
 */
export default function DishImage({ item, size }: { item: MenuItem; size: Size }) {
  const [failed, setFailed] = useState(false)
  const thumb = size === 'thumb'
  const box = thumb ? 'h-20 w-20' : 'aspect-[4/3] w-full max-w-md'
  const showPhoto = item.imageUrl && !failed

  if (showPhoto) {
    return (
      <img
        src={item.imageUrl!}
        alt={item.name}
        width={thumb ? 80 : 640}
        height={thumb ? 80 : 480}
        loading={thumb ? 'lazy' : 'eager'}
        decoding="async"
        onError={() => setFailed(true)}
        className={`${box} shrink-0 rounded-lg object-cover`}
      />
    )
  }

  const [from, to] = GRADIENTS[item.categorySlug] ?? FALLBACK
  return (
    <div
      role="img"
      aria-label={`${item.name} (illustration)`}
      style={{ backgroundImage: `linear-gradient(135deg, ${from}, ${to})` }}
      className={`${box} flex shrink-0 items-center justify-center rounded-lg ${thumb ? 'text-4xl' : 'text-8xl'}`}
    >
      <span aria-hidden="true">{item.emoji ?? '🍽️'}</span>
    </div>
  )
}
