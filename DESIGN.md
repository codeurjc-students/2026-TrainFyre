---
name: TrainFyre
description: Live status of metro, bus and rail networks, read at a glance on a platform and trusted as an information board.
colors:
  signal-navy: "#0d1728"
  alert-orange: "#dc4a27"
  alert-orange-deep: "#b53719"
  link-ember: "#a93519"
  ember-glow: "#ff9c77"
  ink: "#17243b"
  slate-muted: "#5f6d82"
  slate-label: "#526176"
  paper: "#f4f6fa"
  surface: "#ffffff"
  surface-quiet: "#f7f9fc"
  hairline: "#dde3ec"
  hairline-input: "#bdc9d9"
  focus-blue: "#3185d5"
  severity-critical-bg: "#ffe0e8"
  severity-critical-fg: "#991c37"
  severity-high-bg: "#ffeadf"
  severity-high-fg: "#9a3418"
  severity-moderate-bg: "#fff1c4"
  severity-moderate-fg: "#715000"
  severity-low-bg: "#ddf4e8"
  severity-low-fg: "#27604c"
  severity-info-bg: "#e3efff"
  severity-info-fg: "#255e98"
typography:
  display:
    fontFamily: "Inter Variable, system-ui, sans-serif"
    fontSize: "clamp(2.3rem, 4.7vw, 4.4rem)"
    fontWeight: 800
    lineHeight: 1.1
    letterSpacing: "-0.055em"
  headline:
    fontFamily: "Inter Variable, system-ui, sans-serif"
    fontSize: "clamp(2rem, 4vw, 3rem)"
    fontWeight: 700
    lineHeight: 1.1
    letterSpacing: "-0.055em"
  title:
    fontFamily: "Inter Variable, system-ui, sans-serif"
    fontSize: "1.3rem"
    fontWeight: 700
    lineHeight: 1.3
    letterSpacing: "-0.025em"
  body:
    fontFamily: "Inter Variable, system-ui, sans-serif"
    fontSize: "1rem"
    fontWeight: 400
    lineHeight: 1.7
  label:
    fontFamily: "Inter Variable, system-ui, sans-serif"
    fontSize: "0.86rem"
    fontWeight: 650
    lineHeight: 1.25
rounded:
  input: "9px"
  button: "10px"
  card: "18px"
  hero: "26px"
  pill: "20px"
spacing:
  sm: "10px"
  md: "20px"
  lg: "26px"
  container: "1240px"
components:
  button-primary:
    backgroundColor: "{colors.alert-orange}"
    textColor: "{colors.surface}"
    typography: "{typography.label}"
    rounded: "{rounded.button}"
    padding: "12px 18px"
    height: "44px"
  button-primary-hover:
    backgroundColor: "{colors.alert-orange-deep}"
  button-secondary:
    backgroundColor: "{colors.surface}"
    textColor: "#24364d"
    rounded: "{rounded.button}"
    padding: "12px 18px"
    height: "44px"
  card:
    backgroundColor: "{colors.surface}"
    rounded: "{rounded.card}"
    padding: "26px"
  input:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.input}"
    padding: "11px 12px"
    height: "45px"
  badge-severity:
    rounded: "{rounded.pill}"
    padding: "6px 10px"
---

# Design System: TrainFyre

## Overview

**Creative North Star: "The Platform Board"**

TrainFyre reads like the information board on a station platform: one dark signal-navy, one orange that means "attention", and large, plain type that is understood in a glance by someone standing up with a phone in one hand. The clarity of a departures board comes first; the approachability of a pocket map (soft corners, white cards, generous touch targets) comes second and never reduces legibility.

The system is flat and quiet. Surfaces are near-white, separated by hairlines rather than shadows, and the page is content-first. Color is spent where it carries meaning: the orange for the primary action and the brand, and a five-step severity scale for how bad a disruption is. The interface should feel dependable for critical information and must never read as childish or as a generic operator portal.

This file records the **current** implementation. It is the starting point of the redesign, not its goal: the brand owner has asked for a distinct, instantly recognizable identity ("it must not look generic under any circumstances"), so the shipped look is expected to be replaced or deepened in later steps. What is recorded here is what exists today, and the constraints that are confirmed to survive: clarity first, glanceable on a platform, no operator-portal look, nothing toy-like.

**Key Characteristics:**
- Flat, hairline-separated surfaces on a cool off-white page (#f4f6fa).
- One brand accent (alert orange) plus a navy anchor; everything else is neutral or semantic.
- Rounded but not bubbly: 9-10px controls, 18px cards, 26px hero.
- Inter Variable for everything, with tight negative tracking on large headings.
- Touch-friendly controls (44px minimum height) and a reduced-motion override.

## Colors

A cool, desaturated neutral field with a dark navy anchor and a single hot orange accent; semantic severity colors are pale tinted pairs.

### Primary
- **Alert Orange** (#dc4a27): the brand and the main call to action (primary button, checkbox accent, the "Fyre" half of the wordmark). White text on it is large/bold only; confirm contrast before using it for small text.
- **Alert Orange Deep** (#b53719): hover state of the primary button.
- **Link Ember** (#a93519): inline links, a darker orange chosen so link text passes contrast on white.
- **Ember Glow** (#ff9c77): decorative orange on navy (hero emphasis, schematic line art), never for text on light backgrounds.

### Neutral
- **Signal Navy** (#0d1728): the hero panel, brand wordmark and avatar fallback; the anchor of the identity.
- **Ink** (#17243b): body text and input text.
- **Slate Muted** (#5f6d82): secondary text, captions, eyebrows, table labels.
- **Slate Label** (#526176): table header text.
- **Paper** (#f4f6fa): the page background.
- **Surface** (#ffffff): header, footer, cards, inputs.
- **Surface Quiet** (#f7f9fc): table header background.
- **Hairline** (#dde3ec): the default border and divider.
- **Hairline Input** (#bdc9d9): the stronger border of form controls.
- **Focus Blue** (#3185d5): the keyboard focus ring (3px outline, 4px offset), deliberately outside the orange brand so focus is always visible.

### Semantic: severity
Each severity is a pale tint with a dark text of the same hue family:
- **Critical** (#ffe0e8 / #991c37), **High** (#ffeadf / #9a3418), **Moderate** (#fff1c4 / #715000), **Low** (#ddf4e8 / #27604c), **Informational** (#e3efff / #255e98).

### Named Rules
**The One Orange Rule.** Orange means "brand or act here". It never doubles as a severity color: the severity scale has its own tinted pairs, so a traveler never confuses a button with a warning.

**The Never Color Alone Rule.** Severity and line identity are always paired with text (the label, the line number), never carried by color alone. This is a product commitment (see PRODUCT.md).

## Typography

**Display, Headline, Body, Label:** Inter Variable (fallback system-ui, sans-serif), a single family at several weights.

**Character:** neutral, highly legible and widely available; the identity comes from scale, weight and tight tracking rather than from a distinctive typeface. This is the part of the system most likely to change when a distinctive brand voice is introduced.

### Hierarchy
- **Display** (800, clamp(2.3rem, 4.7vw, 4.4rem), 1.1, -0.055em): the hero headline only.
- **Headline** (700, clamp(2rem, 4vw, 3rem), 1.1, -0.055em): page titles.
- **Title** (700, 1.3rem, -0.025em): section headings inside cards.
- **Body** (400, 1rem, 1.7): paragraphs; table cells and form text run at 0.86-0.88rem.
- **Label** (650, 0.86rem, 1.25): buttons and field labels; eyebrows are 0.67rem, 750, tracking 0.15em.

### Named Rules
**The Tight Heading Rule.** Large headings use strongly negative letter-spacing (-0.055em); small text never does.

## Layout

A single centered column, max 1240px wide with 24px side margins (15px on phones), flowing vertically: header, content, footer. Content uses CSS grid with `minmax(0, 1fr)` columns: a 3-up feature grid, a 1.5fr/1fr detail grid, a two-column form grid and a two-column auth layout, each collapsing to one column at 700px. Responsive breakpoints are 1000px (tablet), 700px (phone) and 420px (small phone).

Spacing is a loose scale around 10, 16-20, 24-26 and 40-64px rather than a strict token set. Incidence lists are tables with a horizontal scroll container (minimum width 800px), which is a known weak point on phones. Page headings pair a title with an action area and stack on small screens.

## Elevation & Depth

Flat by default. Cards carry a nearly invisible shadow (`0 4px 18px` at 1% opacity) and rely on a 1px hairline border for separation; depth is otherwise conveyed by tone: white surfaces on the off-white page, a dark navy hero block as the one strong contrast area. There are no hover lifts; hover is a background change.

### Named Rules
**The Flat-By-Default Rule.** Surfaces are flat at rest. Separation comes from hairlines and tone, not shadow. Shadow, if ever used, is a response to state.

## Shapes

Softly rounded rectangles: inputs 9px, buttons 10px, subscription tiles 13px, cards 18px, hero 26px, and fully rounded pills (20px) for badges and the hero tag. Avatars are circles. Corners grow with the size of the surface, which keeps the system consistent. The hero's schematic line (a thick orange line with ringed stops, tilted -5°) is the only decorative geometry and the seed of a possible brand motif.

## Components

### Buttons
- **Shape:** 10px radius, minimum 44px height (40px compact), 650 weight, 0.86rem label.
- **Primary:** alert orange fill, white text, 12px 18px padding; hover darkens to #b53719.
- **Secondary:** white fill, 1px #cbd5e2 border, #24364d text; hover tints to #edf2f7.
- **Danger:** pale red fill (#fff1f3), red text, red-tinted border. **Light:** dark slate fill for use on navy.
- **Focus:** the global 3px focus-blue ring. Transition is background and transform at 150ms.

### Cards / Containers
- **Corner Style:** 18px. **Background:** white. **Border:** 1px hairline. **Padding:** 26px (21px on phones). **Shadow:** residual only (see Elevation).
- Table cards remove padding and let the table touch the edges; subscription tiles are inner cards at 13px on #fbfcff.

### Inputs / Fields
- **Style:** white, 1px #bdc9d9 border, 9px radius, 45px minimum height, 11px 12px padding. Labels sit above in 650 weight with a small muted help line below.
- **Focus:** the global focus-blue ring. **Disabled:** #eef1f6 background. Checkboxes are 18px with the orange accent.

### Severity badges
- **Style:** pill (20px), 0.7rem bold, 6px 10px; tinted background with a dark foreground from the severity scale. A neutral variant (#edf1f7) is used for non-severity labels.

### Navigation
- **Style:** a white header (90px tall) with a hairline bottom border: logo mark plus a two-tone wordmark ("Train" navy, "Fyre" orange), a text nav, and the account area (avatar, name, exit button, or an orange "Acceder" button).
- **States:** the current page is a #f0f3f8 pill with navy 650 text; other links are muted slate. On narrow screens the nav wraps to its own row.

### Hero (signature)
A rounded navy panel with a two-column layout: tag pill, large two-tone headline, short lead and actions on the left; a tilted "rail art" of an orange line with ringed stops on the right (hidden below 1000px).

## Do's and Don'ts

### Do:
- **Do** keep the page flat and hairline-separated; use tone, not shadow, for hierarchy.
- **Do** keep controls at least 44px tall and keep the 3px focus-blue ring on every interactive element.
- **Do** pair every severity and every line with text, never color alone.
- **Do** keep orange for brand and primary action only.
- **Do** honor `prefers-reduced-motion` (already global).

### Don't:
- **Don't** let the product look like a generic operator portal or corporate transport-company site (confirmed by the product owner).
- **Don't** make it childish or toy-like; the tone must stay dependable for critical information (confirmed).
- **Don't** settle for a generic look: the product must be recognizable on its own through a distinctive identity (confirmed).
- **Don't** introduce nested cards, gradient text or decorative effects that slow reading on a platform.
- **Don't** rely on color alone to separate lines or severities.
