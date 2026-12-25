# 0010: Dark mode by swapping colour variables; short, optional motion

**Status:** accepted

**Decision:**
- Tailwind colours are CSS variables. Dark mode adds a `dark` class on `<html>` and overrides the variables we use, so existing classes adapt without per-component `dark:` variants.
- Theme = saved choice, else the system preference. A tiny inline script in `index.html` applies it before first paint (no light flash).
- "3D" surfaces are pure CSS (stacked soft shadows, an inset highlight, a hover lift; solid bottom edge on primary buttons). No WebGL.
- Page transitions use the Motion library with `AnimatePresence` (short, 0.18 s). Both hover lift and page slide are disabled when the user prefers reduced motion.

**Why:** one place to maintain the palette; no per-component dark styles to forget; accessible by default.

**Trade-offs:** remapping a shared palette means a colour has one dark value everywhere (e.g. orange-700 is brighter in dark, which also brightens button hover); selecting by utility variable ties dark mode to Tailwind's variable names; a transition adds ~0.2 s before a new page appears.
