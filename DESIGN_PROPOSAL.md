# Geo-Trails — Complete Redesign Proposal

## Color Palette Options

### Option A — "Alpine Dusk" (Warm, Bold, Light-First)

Inspired by desert trails and canyon landscapes. Distinctive from AllTrails/Komoot/Strava.

| Role | Light | Dark |
|------|-------|------|
| Primary | `#C2512B` (Deep Terracotta) | `#FFB59C` (Soft Peach) |
| Primary Container | `#FDDCB5` (Warm Sand) | `#5C1900` (Dark Terracotta) |
| Secondary | `#2B3A4E` (Slate Navy) | `#B8C7DC` (Light Slate) |
| Secondary Container | `#D4E3F8` (Pale Slate) | `#3A4A5E` (Mid Slate) |
| Tertiary | `#D4952B` (Burnt Gold) | `#FFCF8B` (Light Gold) |
| Background | `#FFF8F2` (Warm White) | `#1A1714` (Charcoal) |
| Surface | `#FFF8F2` | `#1A1714` |
| Error | `#BA1A1A` | `#FFB4AB` |

### Option B — "Nordic Trail" (Cool, Minimal, Premium)

Indigo-based, tech-forward. Underused in outdoor apps. Pairs well with satellite maps.

| Role | Light | Dark |
|------|-------|------|
| Primary | `#3D4DB7` (Deep Indigo) | `#BEC2FF` (Light Indigo) |
| Primary Container | `#DEE0FF` (Lavender Mist) | `#242777` (Dark Indigo) |
| Secondary | `#585E71` (Warm Graphite) | `#C1C6DD` (Light Graphite) |
| Secondary Container | `#DDE1F9` (Pale Graphite) | `#404659` (Mid Graphite) |
| Tertiary | `#00696E` (Teal Accent) | `#4CDBE1` (Light Teal) |
| Background | `#FAFBFF` (Cool White) | `#111318` (Deep Navy) |
| Surface | `#FAFBFF` | `#111318` |
| Error | `#BA1A1A` | `#FFB4AB` |

### Option C — "Volcanic" (Dark-First, High Energy)

Dark-first like Strava but with amber energy. Maximum OLED battery savings. High outdoor visibility.

| Role | Light | Dark |
|------|-------|------|
| Primary | `#7D5700` (Deep Amber) | `#FFAB00` (Electric Amber) |
| Primary Container | `#FFDEAA` (Light Amber) | `#3D2E00` (Dark Amber) |
| Secondary | `#6B6459` (Warm Gray) | `#C4C6CF` (Cool Gray) |
| Secondary Container | `#F0E1D0` | `#4A4458` |
| Tertiary | `#C04030` (Warm Red) | `#E05040` (Bright Red) |
| Background | `#FFFBF7` (Cream) | `#0E0E11` (True Dark) |
| Surface | `#FFFBF7` | `#131316` (Near Black) |
| Error | `#BA1A1A` | `#FFB4AB` |

---

## Typography

| Role | Font | Weight | Size |
|------|------|--------|------|
| Display (hero stats) | Plus Jakarta Sans | Bold (700) | 48-72sp |
| Headline | Plus Jakarta Sans | SemiBold (600) | 24-32sp |
| Title | Plus Jakarta Sans | Medium (500) | 16-22sp |
| Body | Inter | Regular (400) | 14-16sp |
| Label | Inter | Medium (500) | 11-14sp |
| Stat Values | Inter (tabular figures) | Bold (700) | 32-48sp |

- Plus Jakarta Sans: geometric, modern, excellent weight range — for headings
- Inter: highly legible, great tabular figures for real-time stats — for body/numbers
- Both are free Google Fonts

---

## Navigation

### Bottom Nav — 4 Tabs + Center FAB

```
[ Explore ]  [ Activity ]  ( ● Track )  [ Stats ]  [ Profile ]
```

- **Center Track FAB**: Primary color, elevated above nav bar — the core action
- Outlined icons for inactive, filled for active (Material 3 standard)
- M3 pill-shaped indicator behind active icon
- Labels always visible on all tabs

| Tab | Purpose | Icon |
|-----|---------|------|
| Explore | Discover trails, map browse | `explore` |
| Activity | Trail diary, history | `timeline` |
| **Track** (FAB) | Start new adventure | `near_me` / `play_arrow` |
| Stats | Dashboard, weekly summary | `bar_chart` |
| Profile | Settings, account, goals | `person` |

---

## Screen Designs

### Login
- Full-bleed nature background image (blurred) with overlay
- Centered card with email/password fields
- Primary color CTA button
- "Forgot password?" and "Create account" links below
- Smooth keyboard handling (scroll when keyboard opens)

### Dashboard / Stats
**Bento grid layout:**
- **Top**: Weekly activity bar chart (distance per day)
- **Row 1**: Two stat cards — Total Distance | Total Time this week
- **Row 2**: Daily quest progress rings (calories, distance)
- **Bottom**: Recent activity list (last 3 trails as horizontal carousel)
- All colors from theme, zero hardcoded values

### Explore
- Full-screen map as background
- Search bar at top with filter chips (difficulty, distance, terrain type)
- Bottom sheet (peek/half/full) with trail cards
- Trail cards: thumbnail, name, distance, elevation, difficulty badge
- "New adventure" FAB (or center nav FAB handles this)

### Activity / Trail Diary
- Grouped by date: Today, This Week, This Month, Older
- Trail cards:
  - Route mini-map thumbnail
  - Trail name, distance, duration, elevation gain
  - Difficulty badge (color-coded pill)
  - Timestamp
- Swipe to delete/share
- Empty state: illustration + "Start your first adventure" CTA

### Trail Detail
- Full-bleed photo carousel (hero)
- Stat pills row: `[4.2 mi]` `[1,230 ft]` `[2h 15m]`
- Elevation profile chart
- Map with route polyline
- Photo gallery grid
- Share button in top bar

### Map / Tracking (Active)
- Map fills 60-70% of screen
- Route polyline: 4-6dp stroke with subtle glow, gradient-colored by speed
- Bottom sheet with live stats:
  - Large: distance, time, pace
  - Small: calories, elevation
- Control buttons: Start/Pause, Stop, Camera, Lock
- Floating controls top-right: compass, map layers, center-on-me
- "Glance mode": tap to minimize UI, show only distance + time in large text

### Profile
- **Header**: Avatar circle + name + email
- **Stats row**: 3 cards — Total Distance | Total Trails | Total Time
- **Settings sections** (grouped cards in LazyColumn):
  - **Fitness Goals**: Calories target, distance target (tap to edit)
  - **Appearance**: Dark mode toggle, map style preference
  - **Account**: Edit profile, logout (red/destructive style button)
- Logout: confirmation dialog before clearing credentials

### Activity Summary (Post-Track)
- Screenshot-worthy design (users share these)
- Large stat display: distance, time, elevation, calories
- Mini route map
- Photo grid from the trail
- "Save" and "Share" buttons

---

## Component System

### New Components Needed
| Component | Purpose |
|-----------|---------|
| `StatCard` | Displays a single metric (value + label + optional icon) |
| `StatPill` | Compact rounded chip for inline metrics |
| `SectionCard` | Grouped settings card with title + content |
| `EmptyState` | Illustration + message + CTA button |
| `DifficultyBadge` | Color-coded pill (Easy/Moderate/Hard/Extreme) |
| `ElevationProfile` | Mini elevation chart for trail cards |
| `ProgressRing` | Circular progress for daily goals |
| `TrailCard` | Reusable trail list item with thumbnail + stats |
| `DestructiveButton` | Red-styled button for logout/delete actions |

### Existing Components to Keep
- `Button` (FilledButton) — good, keep as-is
- `TextField` / `PasswordTextField` — excellent, keep
- `FieldMessage` — excellent animations, keep
- `Alert` — good, keep
- `ToolBar` — good, keep
- `Icons` — good pattern, expand the set

---

## Shape System (Material 3)

| Token | Radius | Usage |
|-------|--------|-------|
| Small | 8dp | Chips, badges, small buttons |
| Medium | 12dp | Cards, text fields, dialogs |
| Large | 16dp | Bottom sheets, large cards |
| Extra Large | 24dp | FABs, full-screen modals |

---

## Dark Mode Best Practices

- Background: use near-black (not pure `#000000`) for elevated surfaces to show hierarchy
- Text: use `#E4E4E4` instead of pure white to reduce glare
- Minimum 7:1 contrast ratio for tracking stats (sunlight readability)
- Desaturated primary colors in dark mode (e.g., terracotta `#C2512B` → peach `#FFB59C`)
- During active tracking: offer high-contrast "glance mode"
- Difficulty badges: distinct colors in both light and dark themes

---

## Accessibility

- Add `contentDescription` to all icons (15+ currently missing)
- Minimum 48dp touch targets on all interactive elements
- Support dynamic text scaling
- Color is never the only indicator (always pair with text/icon)
- Test with TalkBack screen reader

---

## Priority Roadmap

| Phase | Tasks |
|-------|-------|
| **Phase 1: Foundation** | New color palette, typography, shapes, fix bottom nav bug |
| **Phase 2: Core Screens** | Login redesign, Profile redesign, Dashboard build-out |
| **Phase 3: Trail Experience** | Trail diary list, trail detail, explore screen |
| **Phase 4: Tracking Polish** | Tracking UI improvements, activity summary, glance mode |
| **Phase 5: Delight** | Animations, empty states, onboarding, share-ready summaries |

---

## Competitor Reference

| App | Signature Style | What to Learn |
|-----|----------------|---------------|
| AllTrails | Neutral + green accent, map-first | Trail card design, bottom sheet UX |
| Strava | Deep orange on dark, social feed | Activity cards, stat layout, dark mode |
| Komoot | Teal/slate, European premium | Tour planning UX, layered bottom sheets |
| Nike Run Club | Volt on black, oversized stats | Bold typography, screenshot-worthy summaries |
| Adidas Running | Warm corals, lifestyle | Onboarding flow, goal-setting UX |
