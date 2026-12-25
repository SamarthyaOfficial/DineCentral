import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'

/**
 * A real <form> with a labelled input, so it works with keyboard, screen readers and
 * automated browsers. We intercept submit to navigate within the SPA (no full page reload).
 */
export default function SearchBar({ large = false, initial = '' }: { large?: boolean; initial?: string }) {
  const [text, setText] = useState(initial)
  const navigate = useNavigate()

  function onSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const q = text.trim()
    if (q) navigate(`/search?q=${encodeURIComponent(q)}`)
  }

  return (
    <form role="search" action="/search" method="get" onSubmit={onSubmit} className="flex gap-2">
      <label htmlFor="search-input" className="sr-only">
        Search the menu
      </label>
      <input
        id="search-input"
        name="q"
        type="search"
        data-track="search-box"
        value={text}
        onChange={(e) => setText(e.target.value)}
        placeholder={large ? 'Search dishes or describe a mood: spicy, chatpata, sugar rush…' : 'Dish or mood, e.g. spicy'}
        className={`min-w-0 flex-1 rounded-lg border border-gray-300 px-3 ${large ? 'py-3 text-lg' : 'py-1.5'}`}
      />
      <button
        id="search-submit"
        type="submit"
        data-track="search-submit"
        className={`rounded-lg btn-3d bg-orange-600 px-4 font-medium text-white hover:bg-orange-700 ${large ? 'py-3' : 'py-1.5'}`}
      >
        Search
      </button>
    </form>
  )
}
