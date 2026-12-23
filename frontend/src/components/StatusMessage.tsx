/** Consistent loading / error display used by every page that fetches data. */
export default function StatusMessage({ loading, error }: { loading: boolean; error: string | null }) {
  if (error) {
    return (
      <p role="alert" className="rounded-lg bg-red-50 p-3 text-red-700">
        Something went wrong: {error}
      </p>
    )
  }
  if (loading) {
    return (
      <p role="status" className="text-gray-500">
        Loading…
      </p>
    )
  }
  return null
}
