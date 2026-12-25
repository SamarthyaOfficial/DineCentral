import { useState } from 'react'
import BranchPicker from '../../components/BranchPicker'
import { useManagerBranch } from '../../lib/useManagerBranch'
import { useNow } from '../../lib/useNow'

const CAMERAS = ['Entrance', 'Dining room', 'Counter', 'Kitchen', 'Storage', 'Back door']

/** Each camera gets a few figures with different speeds and start points, so the feeds do not look identical. */
function figuresFor(index: number) {
  return [0, 1, 2].map((k) => ({
    top: 28 + ((index * 17 + k * 23) % 40),
    delay: -((index + 1) * (k + 2) * 1.7),
    dur: 9 + ((index * 5 + k * 7) % 11),
    span: 250 + ((index + k) % 3) * 120,
    left: 4 + ((index * 13 + k * 31) % 30),
  }))
}

/**
 * Simulated CCTV wall. There are NO real cameras and NO video here: every "feed" is an animation, and
 * the page says so. It shows how a multi-branch monitoring screen would be laid out.
 */
export default function CamerasPage() {
  const [branch, setBranch] = useManagerBranch(true)
  const [expanded, setExpanded] = useState<number | null>(null)
  const [paused, setPaused] = useState(false)
  const now = useNow(1000)
  const stamp = new Date(now).toISOString().replace('T', ' ').slice(0, 19) + ' UTC'

  return (
    <div className={paused ? 'cctv-paused' : ''}>
      <div className="flex flex-wrap items-center gap-3">
        <h1 className="text-2xl font-bold">Cameras</h1>
        <span id="cctv-simulated" className="rounded-full bg-yellow-100 px-3 py-0.5 text-xs font-semibold uppercase tracking-wide text-yellow-800">
          Simulated · no real cameras
        </span>
        <BranchPicker value={branch} onChange={setBranch} />
        <button type="button" id="cctv-pause" aria-pressed={paused} onClick={() => setPaused((p) => !p)}
          className="rounded border border-gray-300 px-2 py-1 text-sm hover:bg-gray-50">
          {paused ? 'Resume feeds' : 'Pause feeds'}
        </button>
      </div>

      <ul id="camera-grid" className={`mt-4 grid gap-3 ${expanded === null ? 'sm:grid-cols-2 lg:grid-cols-3' : 'grid-cols-1'}`}>
        {CAMERAS.map((name, i) => (expanded !== null && expanded !== i ? null : (
          <li key={name}>
            <figure className="overflow-hidden rounded-xl border border-gray-700 bg-black shadow-lg">
              <div className={`cctv-feed ${expanded === i ? 'aspect-video' : 'aspect-[4/3]'}`} role="img" aria-label={`Simulated feed: ${name}, branch ${branch ?? ''}`}>
                {figuresFor(i).map((f, k) => (
                  <span key={k} className="cctv-figure"
                    style={{ top: `${f.top}%`, left: `${f.left}%`, ['--delay' as string]: `${f.delay}s`, ['--dur' as string]: `${f.dur}s`, ['--span' as string]: `${f.span}%` }} />
                ))}
                <span className="absolute left-2 top-2 flex items-center gap-1.5 font-mono text-xs text-red-300">
                  <span aria-hidden="true" className="h-2 w-2 animate-pulse rounded-full bg-red-500" /> REC
                </span>
                <span className="absolute right-2 top-2 font-mono text-[10px] text-white/70">CAM {String(i + 1).padStart(2, '0')}</span>
                <span className="absolute bottom-2 left-2 font-mono text-[10px] text-white/80">{stamp}</span>
                <span className="absolute bottom-2 right-2 font-mono text-[10px] uppercase tracking-widest text-yellow-300/80">simulated</span>
              </div>
              <figcaption className="flex items-center justify-between bg-gray-900 px-3 py-2 text-sm text-gray-100">
                <span>{name}</span>
                <button type="button" data-track="camera-expand" onClick={() => setExpanded(expanded === i ? null : i)}
                  className="rounded border border-gray-500 px-2 py-0.5 text-xs hover:bg-gray-800">
                  {expanded === i ? 'Back to grid' : 'Enlarge'}
                </button>
              </figcaption>
            </figure>
          </li>
        )))}
      </ul>
    </div>
  )
}
