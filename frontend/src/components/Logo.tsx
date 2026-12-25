/**
 * The DineCentral logo: a serving cloche drawn as a connected network, and the script wordmark.
 *
 * Each piece exists twice (files in public/brand/): the orange is the same, the second colour is charcoal
 * for the light theme and cream for the dark one, so nothing disappears into the background. Both images
 * are in the page and CSS shows the one that matches the theme (see .logo-light / .logo-dark in index.css).
 */
function Art({ piece, height }: { piece: 'mark' | 'word'; height: number }) {
  // The intrinsic sizes keep the layout from jumping while the image loads.
  const [w, h] = piece === 'mark' ? [530, 338] : [703, 119]
  return (
    <>
      {(['light', 'dark'] as const).map((theme) => (
        <img key={theme} src={`/brand/${piece}-${theme}.png`} alt="" width={Math.round((height * w) / h)} height={height}
          style={{ height, width: 'auto' }} className={`logo-${theme} max-w-full shrink-0`} />
      ))}
    </>
  )
}

export function LogoMark({ size = 40 }: { size?: number }) {
  return <Art piece="mark" height={size} />
}

export function Wordmark({ height = 26 }: { height?: number }) {
  return <Art piece="word" height={height} />
}

/** Drawing + name side by side, for headers. The name is an image, so it is also given as real (hidden) text. */
export default function Logo({ size = 'md' }: { size?: 'md' | 'lg' }) {
  const lg = size === 'lg'
  return (
    <span className="inline-flex items-center gap-2">
      <LogoMark size={lg ? 60 : 38} />
      <Wordmark height={lg ? 40 : 24} />
      <span className="sr-only">DineCentral</span>
    </span>
  )
}
