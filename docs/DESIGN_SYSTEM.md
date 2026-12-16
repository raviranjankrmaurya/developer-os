# Design System — Raviranjan.OS

The specification forbids generic AI-dashboard aesthetics and asks for a premium, editorial,
engineered product. The repository already contains the beginnings of a real token layer; the job
is to complete it and reuse it, not to replace it.

## 1. What exists today

`frontend/public/design-system.css` defines a CSS custom-property layer:

- **Typography:** `Inter` (UI/body) and `JetBrains Mono` (technical metadata, numbers), loaded
  from Google Fonts in `index.html` and `admin_cms.html`. Weights 400/500/600/700.
- **Brand:** `--brand: #5E5CE6` (contrast 5.1:1 with white), `--brand-hover: #4F4DD6`,
  `--violet: #7C3AED` (5.7:1).
- **State colours:** success `#16A34A`, warning `#D97706`, error `#DC2626`, info `#0284C7`.
- **Spacing scale:** 4 / 8 / 12 / 16 / 20 / 24 / 32 / 40 / 48 / 64 / 80 / 96 px.
- **Radii:** 6 / 12 (input, button) / 20 (card) / 24 (dialog) / 28 (sheet) / 999 (pill).
- **Motion:** 150 ms hover, 190 ms dropdown, 230 ms modal, 300 ms page; easing
  `cubic-bezier(.16,1,.3,1)` and `cubic-bezier(.7,0,.84,0)`.
- **Surfaces (dark):** canvas `#0A0A12`, subtle `#0F0F1A`, card `#141421`, raised `#1E1E2E`,
  line `#2A2A3E`, foreground `#F4F4FC`, secondary `#AAAAc0`, tertiary `#8F8FA8`.
- **Heatmap ramp** for contribution graphs: `#2A2A3E` → `#0E4429` → `#006D32` → `#26A641` → `#39D355`.

This is a coherent, dark-first, ink-navy system with one accent. Keep that direction: it satisfies
the spec's "deep ink / warm off-white / muted neutral / one strong accent" brief.

## 2. What the spec asks for that is missing

| Requirement | Gap |
|---|---|
| Light mode | `design-system.css` does carry an `html.light` token set, but nothing in the product switches to it and the new `web/` app only ships the dark palette |
| Display face | No editorial/display family (spec suggests Instrument Serif or Space Grotesk) |
| Icon set | Icons are inline SVG/emoji in places; no consistent Lucide/Phosphor set |
| Semantic component tokens | Buttons/inputs/cards exist as classes, not as component-level tokens |
| Focus/disabled/error states | Partial; not systematic across components |
| Empty states | Ad-hoc; spec requires designed empty-state illustrations |
| Reduced motion | No `prefers-reduced-motion` handling found in the CSS |

## 3. Decisions to make before the dashboard is built

1. **Primary family:** keep `Inter` (already loaded, already the UI face) — do not introduce a
   third family. Add **one** display face only if an editorial template needs it
   (`Instrument Serif` for headings in the editorial template, not in the dashboard).
2. **Icons:** adopt `lucide` (SVG, consistent 1.5px stroke, tree-shakeable) and remove emoji used
   as UI icons. Keep any illustrative emoji out of chrome.
3. **Two-mode strategy:** define light tokens now, before components multiply. Suggested light
   canvas `#FBFAF7` (warm off-white), surface `#FFFFFF`, line `#E4E1DA`, ink `#12121A`, and the
   same `--brand` with a darkened `--brand-fg` for text-on-light contrast.
4. **Shape language:** keep the current radii but forbid "everything is a pill". Pills are for
   badges and status only.
5. **Motion budget:** 150–300 ms, transform/opacity only, `prefers-reduced-motion: reduce`
   disables all non-essential transitions.

## 4. Token structure to grow into

```
tokens/
  primitives.css      # raw scale: colour ramp, space, radii, type scale, durations
  semantic.css        # --surface-canvas, --surface-card, --text-primary, --border-subtle, ...
  components.css      # --btn-bg, --btn-bg-hover, --input-border-focus, --card-padding, ...
  themes/dark.css     # semantic values for dark
  themes/light.css    # semantic values for light
```

Components consume component tokens only; component tokens map to semantic tokens; semantic
tokens map to primitives. That keeps a theme change to two files.

## 5. Typography roles

| Role | Face | Size / weight |
|---|---|---|
| Display (public portfolio headings) | Inter 600 (or display face in editorial template) | clamp(2.5rem, 5vw, 4rem), tracking -0.02em |
| Section heading | Inter 600 | 1.5–1.75rem, tracking -0.01em |
| UI label / body | Inter 400–500 | 0.875–1rem, line-height 1.55 |
| Metadata, numbers, telemetry | JetBrains Mono 400–500 | 0.75–0.8125rem, tabular numerals |
| Code / identifiers | JetBrains Mono | 0.8125rem |

Never more than two families on a screen. Numbers in tables and stat blocks use
`font-variant-numeric: tabular-nums`.

## 6. Rules carried from the specification

- No purple-blue gradient backgrounds, no glassmorphism as a default surface, no floating
  decorative circles, no neon borders.
- Cards are not all identical rounded rectangles; group by surface and spacing instead.
- Every interactive element has hover, focus-visible, active and disabled states.
- Contrast: body text ≥ 4.5:1, large text ≥ 3:1, UI borders ≥ 3:1 against adjacent surface.
- Empty states are designed, not blank panels: one line of explanation, one primary action.
- Charts: no fabricated series. If data is missing, show the empty state, not a demo line.

## 5a. Templates are the design system's second axis

Two templates ship, and they are deliberately not variations of one layout:

- **reference** — the original: dark ink canvas, one accent, Inter + JetBrains Mono, cards.
- **editorial** — warm near-black canvas, `Instrument Serif` display type, hairline rules, a
  numbered section index and a two-column reading rhythm. No cards at all.

A new `--font-display` token carries the serif, and it is used only by the editorial template —
the dashboard and the reference template stay on Inter. Adding a template means a component plus a
catalogue entry, not a new stylesheet fork.

## 6a. Where the tokens live now

`web/app/globals.css` (the Next.js dashboard) carries the same primitives — `--brand #5E5CE6`,
`--canvas #0A0A12`, the spacing and radius scales, Inter + JetBrains Mono — plus the component
layer the dashboard needs (buttons, fields, cards, tables, sidebar, stat tiles, empty states).
`frontend/public/design-system.css` stays the source for the static site.

Two rules the dashboard follows: no emoji used as an icon (Lucide at 15–16 px), and no button that
does nothing — where a feature does not exist yet, the UI says so in text instead.

## 7. Migration note

`design-system.css` is duplicated between `frontend/public/` and
`backend/src/main/resources/static/`. When the Next.js frontend lands, the token layer moves to
`frontend/styles/tokens/` and the static copy is deleted; the backend should stop serving UI.
