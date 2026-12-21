import { useEffect, useState } from 'react'
import { fetchHello, type HelloResponse } from './lib/api'

export default function App() {
  // useState<HelloResponse | null> = "this state holds either a HelloResponse or null".
  // `|` means "or" in a type (a "union type").
  const [hello, setHello] = useState<HelloResponse | null>(null)
  const [error, setError] = useState<string | null>(null)

  // useEffect with [] runs once, after the first render: perfect for "load data on page open".
  useEffect(() => {
    fetchHello()
      .then(setHello)
      .catch((e: Error) => setError(e.message))
  }, [])

  return (
    <main className="mx-auto max-w-xl p-8">
      <h1 className="text-3xl font-bold">DineCentral</h1>
      <p className="mt-1 text-gray-600">Phase 0: frontend ↔ backend ↔ database</p>

      <section
        aria-labelledby="hello-heading"
        className="mt-6 rounded-lg border border-gray-200 p-4"
      >
        <h2 id="hello-heading" className="font-semibold">
          Message from the backend
        </h2>
        {error && (
          <p role="alert" className="mt-2 text-red-600" id="hello-error">
            Could not reach the backend: {error}
          </p>
        )}
        {!error && !hello && <p className="mt-2 text-gray-500">Loading…</p>}
        {hello && (
          <div className="mt-2" id="hello-result">
            <p className="text-lg">{hello.message}</p>
            <p className="text-sm text-gray-500">Served at {hello.servedAt}</p>
          </div>
        )}
      </section>
    </main>
  )
}
