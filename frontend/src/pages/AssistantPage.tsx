import { useEffect, useRef, useState } from 'react'
import ItemCard from '../components/ItemCard'
import { askAssistant, fetchAssistantConditions } from '../lib/api'
import type { AssistantCondition, AssistantDish, AssistantTurn } from '../lib/types'

interface Bubble {
  role: 'user' | 'assistant'
  text: string
  dishes?: AssistantDish[]
  aiPowered?: boolean
}

const STARTERS = [
  'What can I eat with diabetes?',
  'Something mild and not spicy',
  'Low-salt dishes please',
  'A light dessert I can have',
]

/** Only the last few turns are sent: enough context, and a bound on cost and on what is shared. */
const HISTORY_TURNS = 8

/**
 * The food assistant. The person ticks any conditions (or just writes them), and gets dishes from OUR menu
 * that suit them, with the reasons. The server decides which dishes are allowed for a condition; the AI model,
 * when it is switched on, only chooses and words the answer from that already-filtered list.
 */
export default function AssistantPage() {
  const [conditions, setConditions] = useState<AssistantCondition[]>([])
  const [chosen, setChosen] = useState<Set<string>>(new Set())
  const [bubbles, setBubbles] = useState<Bubble[]>([])
  const [draft, setDraft] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [disclaimer, setDisclaimer] = useState('Not medical advice. Dish details are estimates: always confirm allergens with our staff.')
  const endRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    fetchAssistantConditions().then(setConditions).catch(() => setConditions([]))
  }, [])
  useEffect(() => {
    endRef.current?.scrollIntoView?.({ block: 'end' })
  }, [bubbles, busy])

  const toggle = (code: string) =>
    setChosen((c) => {
      const next = new Set(c)
      if (next.has(code)) next.delete(code)
      else next.add(code)
      return next
    })

  async function send(text: string) {
    const message = text.trim()
    if (!message || busy) return
    const history: AssistantTurn[] = [
      ...bubbles.map((b) => ({ role: b.role, content: b.text })),
      { role: 'user' as const, content: message },
    ].slice(-HISTORY_TURNS)
    setBubbles((b) => [...b, { role: 'user', text: message }])
    setDraft('')
    setError(null)
    setBusy(true)
    try {
      const res = await askAssistant(history, [...chosen])
      setDisclaimer(res.disclaimer)
      setBubbles((b) => [...b, { role: 'assistant', text: res.reply, dishes: res.dishes, aiPowered: res.aiPowered }])
    } catch (e) {
      setError(e instanceof Error ? e.message : 'The assistant could not answer. Please try again.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="mx-auto max-w-4xl">
      <h1 className="text-2xl font-bold">Food assistant</h1>
      <p className="mt-1 text-gray-600">
        Tell us about any health condition or allergy, and we suggest dishes from our menu that fit.
      </p>

      <p id="assistant-disclaimer" role="note" className="mt-3 rounded-lg border border-amber-300 bg-amber-50 p-3 text-sm text-amber-900">
        {disclaimer} When the AI helper is switched on, what you type here is sent to an outside AI service to write the answer.
      </p>

      <fieldset className="mt-4">
        <legend className="font-medium">Your conditions (tick any that apply)</legend>
        <div className="mt-2 flex flex-wrap gap-2">
          {conditions.map((c) => {
            const on = chosen.has(c.code)
            return (
              <label key={c.code} title={c.description}
                className={`cursor-pointer rounded-full border px-3 py-1 text-sm has-[:focus-visible]:ring-2 has-[:focus-visible]:ring-orange-500 ${
                  on ? 'border-orange-600 bg-orange-600 text-white' : 'border-gray-300 hover:bg-gray-50'
                }`}>
                <input type="checkbox" className="sr-only" checked={on} onChange={() => toggle(c.code)} />
                {c.label}
              </label>
            )
          })}
        </div>
      </fieldset>

      <div className="mt-5 space-y-4" role="log" aria-live="polite" aria-label="Conversation">
        {bubbles.length === 0 && (
          <div>
            <p className="text-sm text-gray-600">Try asking:</p>
            <div className="mt-2 flex flex-wrap gap-2">
              {STARTERS.map((s) => (
                <button key={s} type="button" onClick={() => void send(s)}
                  className="rounded-full border border-gray-300 px-3 py-1 text-sm hover:bg-gray-50">
                  {s}
                </button>
              ))}
            </div>
          </div>
        )}
        {bubbles.map((b, i) => (
          <div key={i} className={b.role === 'user' ? 'flex justify-end' : ''}>
            <div className={b.role === 'user' ? 'max-w-[85%] rounded-lg bg-orange-600 px-3 py-2 text-white' : 'w-full'}>
              <p className="whitespace-pre-wrap">{b.text}</p>
              {b.role === 'assistant' && (
                <p className="mt-1 text-xs text-gray-500">{b.aiPowered ? 'Written by the AI helper' : 'Built-in suggestions'}</p>
              )}
              {b.dishes && b.dishes.length > 0 && (
                <ul className="mt-3 grid gap-3 sm:grid-cols-2">
                  {b.dishes.map((d) => (
                    <li key={d.id}><ItemCard item={d} reasons={d.reasons} /></li>
                  ))}
                </ul>
              )}
            </div>
          </div>
        ))}
        {busy && <p className="text-sm text-gray-500" aria-live="polite">Thinking…</p>}
        <div ref={endRef} />
      </div>

      {error && <p role="alert" className="mt-3 rounded-lg bg-red-50 p-3 text-red-700">{error}</p>}

      <form onSubmit={(e) => { e.preventDefault(); void send(draft) }} className="mt-4 flex gap-2">
        <label htmlFor="assistant-input" className="sr-only">Ask the food assistant</label>
        <input id="assistant-input" value={draft} onChange={(e) => setDraft(e.target.value)} maxLength={500}
          autoComplete="off" placeholder="e.g. I have high blood pressure, what do you recommend?"
          className="min-w-0 flex-1 rounded-lg border border-gray-300 px-3 py-2" />
        <button type="submit" id="assistant-send" disabled={busy || !draft.trim()}
          className="btn-3d rounded-lg bg-orange-600 px-4 py-2 font-medium text-white hover:bg-orange-700 disabled:opacity-60">
          Ask
        </button>
      </form>
    </div>
  )
}
