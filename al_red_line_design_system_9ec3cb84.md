---
name: "AL RED LINE — Global Ranking System"
description: "A dark-obsidian, crimson-accented, metallic-edged visual system for AL RED LINE, a global spatiotemporal entity ranking and historical verification platform."
---

## Overview

AL RED LINE is a next-generation global classification and historical verification system built on two fundamental axes: **Space** (from City to World) and **Time** (from Half-Decade to Full History). Its visual identity embodies **Distinction (التميز)**, **Visibility (الظهور)**, and **Recognition (الاعتراف)**.

The aesthetic directly mirrors the **Orbital Gold & Deep Obsidian** visual language of the reference interface: deep obsidian surfaces (`#0B0B0E` to `#1B1B1E`), **Luminous Champagne Gold** (`#D4AF37` / `#F5D061`) driving orbital rings, structural borders, active indicators, and prestige crowns, and **Metallic Silver-Grey** (`#8D919A`) for secondary institutional neutrality.

- **Directionality:** Supports both Arabic (`dir="rtl"`) and English (`dir="ltr"`) seamlessly, using logical spacing and alignment.
- **Dark-First Polarity:** Deep obsidian neutrals eliminate pure-black halation while giving golden orbital indicators and hairline borders razor-sharp authority.

## Colors

Luminous Gold is the architectural thread—used in orbital rings, hairline dividers, active timeline markers, and rank crowns—matching the reference interface.

```yaml
colors:
  primary: "#D4AF37"
  on-primary: "#1A1400"
  primary-container: "#4A3A00"
  on-primary-container: "#FFE89E"
  red-line: "#F5D061"
  secondary: "#8D919A"
  on-secondary: "#0B0B0E"
  secondary-container: "#2C3138"
  on-secondary-container: "#DFE2EC"
  tertiary: "#FFE082"
  on-tertiary: "#241A00"
  tertiary-container: "#574500"
  on-tertiary-container: "#FFF0B8"
  background: "#111114"
  on-background: "#F2EFE9"
  surface: "#111114"
  surface-container-lowest: "#0A0A0D"
  surface-container-low: "#16161A"
  surface-container: "#1C1C21"
  surface-container-high: "#25252B"
  surface-container-highest: "#303038"
  on-surface: "#F2EFE9"
  on-surface-variant: "#C8C5CA"
  outline: "#6E6550"
  outline-variant: "#332E22"
  error: "#BA1A1A"
  on-error: "#FFFFFF"
  success: "#10B981"
  on-success: "#052E16"
  scrim: "#000000"
```

## Typography

**Titillium Web** delivers a sharp, engineered grotesque voice for display statements and category titles; **PT Sans** provides clean legibility for bilingual metadata and descriptions; **Spline Sans Mono** anchors tabular rank numbers, years, coordinates, and verification hashes. For Arabic script rendering, load **Cairo** alongside these families in HTML `<head>` as a script fallback.

```yaml
typography:
  display-lg:
    fontFamily: "Titillium Web"
    fontSize: 40px
    fontWeight: 700
    lineHeight: 46px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Titillium Web"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Titillium Web"
    fontSize: 34px
    fontWeight: 700
    lineHeight: 40px
    letterSpacing: -0.25px
  headline-lg-mobile:
    fontFamily: "Titillium Web"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 30px
    letterSpacing: -0.2px
  headline-md:
    fontFamily: "Titillium Web"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: 0px
  title-lg:
    fontFamily: "Titillium Web"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0px
  title-md:
    fontFamily: "PT Sans"
    fontSize: 16px
    fontWeight: 700
    lineHeight: 22px
    letterSpacing: 0px
  body-lg:
    fontFamily: "PT Sans"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "PT Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Titillium Web"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0.25px
  label-md:
    fontFamily: "PT Sans"
    fontSize: 12px
    fontWeight: 700
    lineHeight: 16px
    letterSpacing: 0.25px
  mono-md:
    fontFamily: "Spline Sans Mono"
    fontSize: 13px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0px
  mono-sm:
    fontFamily: "Spline Sans Mono"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

Mobile screens use a `390px` fluid single-column shell with `16px` horizontal page padding (`gutter-md`), a sticky orbital/brand `<header>`, and a sticky 5-slot bottom `<nav>` anchored by a central crimson/metallic action node. Desktop screens (`1280px`) expand into a 12-column fixed-max-width (`1280px`) grid with a persistent left navigation rail or top bar and `24px` gutters.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 16px
  gutter-lg: 24px
  gutter-xl: 32px
  section: 28px
  page-margin: 16px
```

## Elevation & Depth

Depth is achieved through **Tonal Layering** (`surface-container-lowest` `#0B0B0E` → `surface-container-low` `#1B1B1E` → `surface-container` `#1F1F22` → `surface-container-high` `#2A2A2D`) combined with **1px Metallic Hairline Borders** (`outline-variant` `#303033`) and **Surgical Crimson Edge Accents** (`primary` `#E11D2E` or `red-line` `#FF5353`) on active or #1-adjacent nodes. Avoid heavy drop shadows or frosted glass blurs; let crisp contrast and subtle crimson rim-lines define hierarchy.

## Shapes

Cards and structural panels use disciplined `12px` (`md`) and `16px` (`lg`) corners; interactive chips, rank badges, and orbital entity rings use `full` (`9999px`) pills and circles.

```yaml
rounded:
  sm: 6px
  DEFAULT: 10px
  md: 12px
  lg: 16px
  xl: 20px
  full: 9999px
```

## Motion & Micro-interaction

Transitions are crisp, mechanical, and purposeful—evoking precision telemetry. Interactive presses respond in `100ms`; spatial/temporal level transitions decelerate smoothly over `240ms`. Only `transform`, `opacity`, and `color` animate.

```yaml
motion:
  state-change:
    duration: 100ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 160ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone:** Authoritative, historic, concise, and globally inclusive. Every rank and achievement reads like an official ledger entry.
- **Terminology:** Use "الكيان" / "Entity", "التصنيف" / "Ranking", "النطاق المكاني" / "Spatial Scope", "الإطار الزماني" / "Temporal Frame", and "إثبات التوثيق" / "Verification Proof".
- **Numbers:** Always use `tabular-nums` with `mono-md` / `mono-sm` for ranks (`#01`, `#02`), years (`2026`), and scores (`98.4`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Searchbar** → `@components/searchbar.html` — `searchbar-standard`, `searchbar-with-suggestions`

## Do's and Don'ts

- **Do** make Crimson Red (`primary` / `red-line`) a structural thread across borders, active timelines, orbital rings, and rank indicators.
- **Do** reserve Imperial Gold (`tertiary`) strictly for Rank #1 crowns and top historical pinnacles.
- **Do** support `dir="rtl"` for Arabic-first screens while keeping numbers and brand mark `AL RED LINE` crisp.
- **Don't** use pure `#000000` as a text-bearing surface background; use `bg-surface` or `bg-surface-container-lowest`.
- **Don't** use `backdrop-blur` glassmorphism or purple/indigo gradients.
