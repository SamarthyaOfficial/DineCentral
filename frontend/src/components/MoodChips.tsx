import { Link } from 'react-router-dom'

// One-tap "what are you in the mood for?" suggestions. Real links to real search URLs.
const MOODS: { label: string; q: string }[] = [
  { label: '🌶️ Spicy', q: 'spicy' },
  { label: '🍋 Tangy', q: 'tangy' },
  { label: '🍰 Sugar rush', q: 'sugar rush' },
  { label: '🥶 Refreshing', q: 'refreshing cold drink' },
  { label: '🍲 Comfort food', q: 'comfort food' },
  { label: '🥗 Light & fresh', q: 'light and fresh' },
  { label: '☕ Wake me up', q: 'wake me up' },
]

export default function MoodChips() {
  return (
    <section id="mood-chips" aria-labelledby="mood-chips-heading" className="mt-3">
      <h2 id="mood-chips-heading" className="text-sm text-gray-600">In the mood for something?</h2>
      <ul className="mt-2 flex flex-wrap gap-2">
        {MOODS.map((m) => (
          <li key={m.q}>
            <Link
              to={`/search?q=${encodeURIComponent(m.q)}`}
              data-track="mood-chip"
              className="block rounded-full border border-gray-300 px-3 py-1 text-sm hover:bg-orange-50"
            >
              {m.label}
            </Link>
          </li>
        ))}
      </ul>
    </section>
  )
}
