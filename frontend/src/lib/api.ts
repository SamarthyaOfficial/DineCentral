// A TYPE describes the shape of data. This one says: the backend's /api/hello
// answer is an object with a text `message` and a text `servedAt` timestamp.
// TypeScript will now yell at us (before we even run the app) if we try to
// use `hello.mesage` (typo) or treat `message` as a number.
export interface HelloResponse {
  message: string
  servedAt: string
}

// `Promise<HelloResponse>` = "this function is async and will eventually
// give you a HelloResponse". The `: HelloResponse` after a name is a type annotation.
export async function fetchHello(): Promise<HelloResponse> {
  const res = await fetch('/api/hello')
  if (!res.ok) {
    throw new Error(`Backend answered with HTTP ${res.status}`)
  }
  return (await res.json()) as HelloResponse
}
