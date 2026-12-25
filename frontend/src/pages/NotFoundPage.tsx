import { Link } from 'react-router-dom'

export default function NotFoundPage() {
  return (
    <div>
      <h1 className="text-2xl font-bold">Page not found</h1>
      <p className="mt-2">
        <Link to="/" className="text-orange-700 underline">Go back to the start page</Link>
      </p>
    </div>
  )
}
