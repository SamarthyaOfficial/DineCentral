import credits from '../data/photoCredits.json'

interface Credit {
  dish: string
  title: string
  author: string
  license: string
  licenseUrl: string
  source: string
}

/** Photos are from Wikimedia Commons under free licences; several require credit, so we list them all. */
export default function CreditsPage() {
  const list = credits as Credit[]
  return (
    <div className="mx-auto max-w-4xl">
      <h1 className="text-3xl font-bold">Photo credits</h1>
      <p className="mt-2 text-gray-600">
        Dish photographs are from{' '}
        <a href="https://commons.wikimedia.org" className="text-orange-700 underline" rel="noreferrer">Wikimedia Commons</a>{' '}
        and used under the free licences shown. Photos were cropped and resized. Thank you to the photographers.
      </p>
      {list.length === 0 ? (
        <p id="credits-empty" className="mt-6 text-gray-600">Dishes currently use illustrations, so there are no photo credits yet.</p>
      ) : (
        <ul id="credits-list" className="mt-6 divide-y divide-gray-200 rounded-lg border border-gray-200">
          {list.map((c) => (
            <li key={c.dish} className="p-3 text-sm">
              <p className="font-semibold">{c.dish}</p>
              <p className="text-gray-600">
                “{c.title}” by {c.author} ·{' '}
                {c.licenseUrl ? (
                  <a href={c.licenseUrl} className="text-orange-700 underline" rel="noreferrer">{c.license}</a>
                ) : (
                  c.license
                )}{' '}
                ·{' '}
                <a href={c.source} className="text-orange-700 underline" rel="noreferrer">source</a>
              </p>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
