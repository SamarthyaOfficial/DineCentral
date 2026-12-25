import { CATEGORY_IMAGES } from '../lib/categoryImages'

/** A small real photo for a category. Decorative (the category name is always shown next to it). */
export default function CategoryImage({ slug, size = 64 }: { slug: string; size?: number }) {
  const src = CATEGORY_IMAGES[slug]
  if (!src) return null
  return (
    <img
      src={src}
      alt=""
      width={size}
      height={size}
      loading="lazy"
      decoding="async"
      style={{ width: size, height: size }}
      className="shrink-0 rounded-lg object-cover"
    />
  )
}
