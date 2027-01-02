---
name: TrainFyre
description: Live status of metro, bus and rail networks as signal-blue sign panels over the real map of the lines (or a schematic diagram where there is no geometry), readable in five seconds on a phone.
colors:
  ink: "#12263a"
  signal: "#004b8d"
  signal-deep: "#003a70"
  flame: "#f26b21"
  warning: "#ffd400"
  paper: "#f4f6f8"
  surface: "#ffffff"
  surface-quiet: "#eef1f4"
  surface-raised: "#ffffff"
  line: "#d5dce4"
  line-strong: "#98a6b5"
  control-border: "#66788a"
  muted: "#46586a"
  sev-informational: "#004b8d"
  sev-low: "#fff4b8"
  sev-moderate: "#ffd400"
  sev-high: "#c8102e"
  sev-critical: "#7a0a1e"
  line-muted: "#6f869d"
  on-signal: "#ffffff"
  on-warning: "#12263a"
  notice-bg: "#e9f1fa"
  error-bg: "#fdecef"
  error-text: "#b00d29"
  danger: "#c8102e"
typography:
  display:
    fontFamily: "Overpass Variable, Arial Narrow, system-ui, sans-serif"
    fontSize: "clamp(2rem, 4vw, 2.75rem)"
    fontWeight: 800
    lineHeight: 1.1
    letterSpacing: "-0.02em"
  headline:
    fontFamily: "Overpass Variable, Arial Narrow, system-ui, sans-serif"
    fontSize: "1.5625rem"
    fontWeight: 700
    lineHeight: 1.1
    letterSpacing: "-0.01em"
  title:
    fontFamily: "Overpass Variable, Arial Narrow, system-ui, sans-serif"
    fontSize: "1.25rem"
    fontWeight: 700
    lineHeight: 1.3
  body:
    fontFamily: "Atkinson Hyperlegible Next Variable, system-ui, sans-serif"
    fontSize: "1.0625rem"
    fontWeight: 400
    lineHeight: 1.45
  label:
    fontFamily: "Atkinson Hyperlegible Next Variable, system-ui, sans-serif"
    fontSize: "0.9375rem"
    fontWeight: 700
    lineHeight: 1.45
rounded:
  control: "10px"
  panel: "14px"
  plate: "8px"
  nested: "5px"
  pill: "999px"
spacing:
  "1": "4px"
  "2": "8px"
  "3": "12px"
  "4": "16px"
  "5": "24px"
  "6": "32px"
  "7": "48px"
  "8": "64px"
  target: "44px"
components:
  button-primary:
    backgroundColor: "{colors.signal}"
    textColor: "{colors.surface}"
    rounded: "{rounded.control}"
    padding: "8px 16px"
    height: "44px"
  button-primary-hover:
    backgroundColor: "{colors.signal-deep}"
  button-secondary:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.control}"
    padding: "8px 16px"
    height: "44px"
  button-danger:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.danger}"
    rounded: "{rounded.control}"
    padding: "8px 16px"
    height: "44px"
  card:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.panel}"
    padding: "24px"
  sign-panel-ok:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.panel}"
    padding: "16px"
  sign-panel-high:
    backgroundColor: "{colors.sev-high}"
    textColor: "{colors.surface}"
    rounded: "{rounded.panel}"
    padding: "16px"
  sign-panel-moderate:
    backgroundColor: "{colors.sev-moderate}"
    textColor: "{colors.ink}"
    rounded: "{rounded.panel}"
    padding: "16px"
  line-plate:
    rounded: "{rounded.plate}"
    padding: "4px 8px"
  map-plate:
    rounded: "{rounded.control}"
    padding: "0 8px"
    height: "44px"
  incidence-panel-high:
    backgroundColor: "{colors.sev-high}"
    textColor: "{colors.surface}"
    rounded: "{rounded.panel}"
    padding: "16px"
  badge:
    backgroundColor: "{colors.surface-quiet}"
    textColor: "{colors.ink}"
    rounded: "{rounded.pill}"
    padding: "4px 12px"
  notice:
    backgroundColor: "{colors.notice-bg}"
    textColor: "{colors.ink}"
    rounded: "{rounded.control}"
    padding: "12px 16px"
  nav-tab-active:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.surface}"
    padding: "0 16px"
  nav-bottom:
    backgroundColor: "{colors.surface-raised}"
    textColor: "{colors.muted}"
    height: "56px"
  nav-bottom-active:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.surface}"
    height: "56px"
  combobox-option-active:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.surface}"
    height: "44px"
    padding: "8px 12px"
  field-input:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.control}"
    height: "44px"
    padding: "8px 12px"
  chart-column:
    backgroundColor: "{colors.signal}"
    height: "200px"
  chart-column-hover:
    backgroundColor: "{colors.signal-deep}"
  chart-column-selected:
    backgroundColor: "{colors.ink}"
  breakdown-bar:
    backgroundColor: "{colors.signal}"
    height: "16px"
  segmented-option:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.control}"
    height: "44px"
    padding: "0 16px"
  segmented-option-checked:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.surface}"
  key-figure:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    padding: "16px 24px"
  stats-tab:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.control}"
    height: "44px"
    padding: "0 24px"
  stats-tab-selected:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.surface}"
  context-bar:
    backgroundColor: "{colors.surface-raised}"
    textColor: "{colors.ink}"
    rounded: "{rounded.control}"
    padding: "4px"
  context-bar-step:
    textColor: "{colors.ink}"
    rounded: "{rounded.nested}"
    height: "44px"
    width: "44px"
  fold-header:
    textColor: "{colors.ink}"
    typography: "{typography.title}"
    height: "56px"
    padding: "12px 4px"
  choice-chip-checked:
    backgroundColor: "{colors.surface-quiet}"
    textColor: "{colors.ink}"
    rounded: "{rounded.control}"
    height: "44px"
    padding: "0 16px"
  progress-bar:
    backgroundColor: "{colors.surface-quiet}"
    rounded: "{rounded.pill}"
    height: "0.75rem"
  progress-bar-done:
    backgroundColor: "{colors.signal}"
    rounded: "{rounded.pill}"
    height: "0.75rem"
  hold-button-fill:
    backgroundColor: "{colors.sev-high}"
    textColor: "{colors.surface}"
    rounded: "{rounded.control}"
    height: "44px"
  hold-button-armed:
    backgroundColor: "{colors.error-bg}"
    textColor: "{colors.sev-high}"
    rounded: "{rounded.control}"
    height: "44px"
  hold-button-runout:
    backgroundColor: "{colors.danger}"
    height: "4px"
  button-busy-sweep:
    height: "3px"
    width: "40%"
  notice-success-check:
    textColor: "{colors.signal}"
    height: "1.25em"
    width: "1.25em"
  invite:
    backgroundColor: "{colors.notice-bg}"
    textColor: "{colors.ink}"
    rounded: "{rounded.control}"
    padding: "16px"
  footer-link:
    textColor: "{colors.ink}"
    height: "44px"
  file-picker:
    backgroundColor: "{colors.surface}"
    rounded: "{rounded.control}"
    height: "44px"
    padding: "4px"
  file-picker-button:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.nested}"
    height: "32px"
    padding: "0 12px"
  stop-row:
    textColor: "{colors.ink}"
    rounded: "{rounded.control}"
    height: "44px"
    padding: "8px 8px 8px 44px"
  stop-row-chosen:
    backgroundColor: "{colors.surface-quiet}"
    textColor: "{colors.ink}"
  stop-name:
    backgroundColor: "{colors.surface-raised}"
    textColor: "{colors.ink}"
    rounded: "{rounded.control}"
    padding: "4px 8px"
  vehicle-sign:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.surface-raised}"
    rounded: "8px"
    size: "28px"
  departure-row:
    backgroundColor: "{colors.surface-quiet}"
    textColor: "{colors.ink}"
    padding: "0 8px 12px 44px"
---

# Design System: TrainFyre

<!-- impeccable:design-map -->
Name: TrainFyre
Colors: primary: signal #004b8d; secondary: flame #f26b21; tertiary: sev-high #c8102e; neutral: ink #12263a; primary: signal-deep #003a70; secondary: warning #ffd400; tertiary: sev-critical #7a0a1e (+1 more in the sidecar)
Fonts: Overpass Variable (display, headline, title); Atkinson Hyperlegible Next Variable (body, label)
Spacing: 1 4px, 2 8px, 3 12px, 4 16px, 5 24px, 6 32px, 7 48px, 8 64px, target 44px
Radius: control 10px, panel 14px, plate 8px, nested 5px, pill 999px
North Star: "The Signal Board"
Rules:
- The Flame Is Brand Rule. Orange appears only as the logo flame.
- The Mark And Word Rule. Severity is panel colour, plus its fixed mark, plus its Spanish word, always all three.
- The Code Is Overpass Rule. Line codes, plates and the wordmark are always Overpass 800, never the text face. A line plate never shrinks or wraps (flex: none, white-space: nowrap), so a code such as SE766 is never cut beside a long route name; the route name wraps instead.
- **The Line Height Scale Rule.** Every line-height is one of five tokens in tokens.css, tighter as text grows: --leading-none 1 (one-line figures, codes and plates), --leading-tight 1.1 (h1, h2, the statistics and incidence headlines, panel verdicts), --leading-snug 1.3 (h3, Fold questions and hints, badges, compact labels), --leading-ui 1.45 (the body default: controls, labels, field hints and errors) and --leading-body 1.6 (paragraphs, notices and the verdict sentence). A component never writes a bare line-height number; the one length left, the 1.4rem row of a chart's written values, sizes a box, not a text measure.
- The Flat Rule. Never add a shadow.
- **The Raised Surface Rule.** What sits in front of the page (the confirm dialog, the map search dropdown, the floating head card and line rail over the map, the phone bottom navigation and the statistics Context Bar) is on --surface-raised: the surface itself in light, a lighter #1c3346 in dark, so what is nearer reads lighter and depth never needs a shadow (see The Flat Rule). A selected or hovered tint on a raised surface is color-mix(in srgb, var(--ink) 10%, var(--surface-raised)), never --surface-quiet, so it still stands out in dark. The dark surfaces keep the same blue hue (OKLCH ~247°) and differ only in lightness.
- The Functional Motion Rule. Besides the one authored brand moment (diagram draw-in and mark pop) and the loading pulse of skeletons, motion is allowed only when it answers a touch or a state change, and it stays sober: press feedback (translateY(1px) scale(.985) on buttons, scale(.97) on chips, scale(.96) on map plates and colour presets, scale(.94) on the context bar steps), chevrons that turn half a turn (180deg), a reveal (opacity 0 to 1 with translateY(-4px) and scale(.98) to none, transform-origin top center, never from scale 0) of what an open section, the context-bar panel, "Más datos" or the map and line search dropdown mounts, an arrive (opacity only, same duration and easing) of content that replaces a skeleton (the statistics summary, the incidences table), the bottom navigation hiding on scroll down (translateY(100%)) and returning on scroll up, its single ink indicator sliding between sections (see The Bottom Navigation Rule), bars that ease their height when data changes, the busy sweep of a button waiting for its request (see The Busy Sweep Rule), the fill and run-out thread of the Hold Button (see The Hold To Confirm Rule), the check drawn once beside a notice that confirms a completed action (see The Success Mark Rule), background or border transitions on controls, the --pressed veil and the scale(.96) sink of map plates and colour presets (see The Pressed Veil Rule), and disclosures that grow to their height and shrink back (details::details-content animates block-size with interpolate-size: allow-keywords over --duration-base with --ease-out, content-visibility allow-discrete, clipped with a 4px clip margin so focus rings still show; declared only under prefers-reduced-motion: no-preference, and where the browser cannot interpolate it the disclosure opens at once, as before). Durations are --duration-fast (120ms) and --duration-base (180ms), easing is --ease-out (cubic-bezier(0.22, 1, 0.36, 1)), except the hold fill (1.2s linear, so the time left reads honestly), the armed run-out (4s linear) and the busy sweep (1100ms --ease-out, repeating), whose timing is their meaning, and the success check (420ms --ease-out after an 80ms delay, once); only transform, opacity, colour, the stroke of the success check and the block-size of an opening disclosure move; the disclosure is the one layout motion, approved by the author as functional because it shows where the content comes from, and no other layout animates; a single global rule in base.css switches all of it off under prefers-reduced-motion.
- **The Pressed Veil Rule.** Every pressable answers the press. Buttons sink (translateY(1px) scale(.985)); a pressable without its own button style (a disclosure summary, the close cross of the app notice and of a chosen-line tag, "Ver la línea" and "Ver en el mapa" on a panel, a stop, a transfer, the way back to the network, a colour preset) takes --pressed on :active, a 14% veil of its own text colour (color-mix(in srgb, currentColor 14%, transparent)), so it reads the same on a card and on a severity panel and needs no dark value; the browser's tap highlight is off everywhere. Map plates and colour presets also sink to scale(.96) with --duration-fast and --ease-out, only under prefers-reduced-motion: no-preference.
- The Dark Theme Rule. The theme follows the device (there is no manual switch) and is made only in tokens.css, where each colour token has its two values together, light-dark(light, dark), never with per-component dark rules: the browser takes one or the other from color-scheme, which is "light dark". Only a box inside another web can fix it, with data-theme="light" or "dark" on the root, which changes color-scheme and nothing else. In dark, ink becomes #e8eef4, signal #6db0ee, signal-deep #9ccaf6, paper #0c1620, surface #122230, surface-quiet #1c2f40, surface-raised #1c3346, line #2a4256, line-strong #56728a, control-border #7f98ae, muted #a8b9c9, notice-bg #15304a, error-bg #3a1822, error-text #ff9aab, danger #ff9aab (it follows --error-text, see The Danger Rule), on-signal #0c1620 (on-warning stays #12263a). Rules written in light-theme words ("ink block with white text", "white surface") mean the tokens: selected states fill with ink and carry surface text, so they invert by themselves. Severity does not change in dark: its colours, fixed marks and words are the same and they carry their own text; flame and warning do not change. The base map takes a dark palette when it is created (land #0f1c27, water #0a2a40, green #122820, building #16293a, road #21394e, road casing #0a141d, boundary #3b566e) and the line outline switches from ink #12263a to #e8eef4; the map controls' icons are inverted. The map reads the theme when it loads, so a change of theme with the page open shows on reload. Every pair keeps the contrast it had in light (4.5:1 text, 3:1 control borders).
- **The One Blue Family Rule.** Every interface colour token with a hue the eye can see (OKLCH chroma 0.012 and up: ink, signal, signal-deep, the surfaces, hairlines, control border, muted, the notice wash, line-muted), in light and in dark, belongs to one OKLCH hue family between 240° and 256°; severity, flame, warning and error keep their own hues on purpose. tests/unit/palette.test.ts reads tokens.css and fails when a blue drifts out of the family, so a new token is checked by the build, not by eye.
- The Plate Is Never Trusted Rule. API line colours must reach 4.5:1 or the plate turns ink on white with a 3px line-colour border.
- The Note Is Not A Box Rule. A notice inside a card is a muted small note; the bordered notice is for outside cards.
- The Combobox Rule. A search field is a combobox with a visible chevron; the list opens on click, typing or ArrowDown, not on focus.
- The Map Is The Ground Rule. On wide screens with real geometry the map is the whole page and the panels float over it as flat bordered surfaces; it is never a framed box among cards. On a phone it folds under the headline, before the panels, and is not downloaded until opened.
- The Muted Context Rule. Where a map's line colours do not tell lines apart (fewer than four distinct colours that several lines share, as in EMT; a small network whose lines have a colour each keeps them), lines that carry no news are one muted tone (#6f869d), thin and without casing; colour, casing, halo and plate go only to the rider's lines, the affected ones and the chosen one. When nothing stands out, nothing recedes.
- The Crowd Rule. With more than twelve affected lines and none of the rider's, affected lines keep their halo but draw thinner, so a big incident does not turn the map into a lattice.
- The Code On The Map Rule. A line on the map is named by its code plate, never by colour alone; plates that would overlap or fall under a floating panel are dropped by priority (chosen, the rider's, most severe) and a hint says that zooming shows more.
- The One Incident One Panel Rule. An incident that touches many lines is one sign panel with the plates of its lines, not one panel per line; the rider's own lines keep a panel each. Notices that share title (without the provider's own "Afectadas N líneas" tail, which the plates replace), severity and end are the same incident even when the provider sends one per line; inside a severity block the incidents touching more lines come first.
- The Quiet Rows Rule. Lines with no incident are thin-bordered one-row entries, never sign panels; the whole row opens its line (see The Open Line Rule). Past thirty they fold behind "Ver las N líneas" and a search by code.
- The Plate Is Not An Alert Rule. A line colour that is a vivid red or yellow would read as severity, so its plate is ink on white with an ink border, and so is a lime near yellow or a flat grey that would look switched off; the line itself keeps its colour on the map.
- The Map Hint Leaves Rule. The zoom hint goes away once the rider zooms the map by hand; automatic framing does not count.
- The Marks Are Named Rule. The head card carries a one-row legend naming only the severity marks present now.
- The Skips Come First Rule. The keyboard skip links (to the map, to the quiet lines) are the first things in the page, before the refresh button and the map chooser.
- The Own Ground Rule. The base map is served by the product itself (PMTiles under /basemap), has no text labels and no fonts, and nothing in the page asks a third party for anything. Its attribution to OpenStreetMap and Protomaps is always visible.
- The Severity Blocks Rule. Incident panels are listed in blocks by severity, each titled with its word and count ("Moderada (17)"); the most severe block is open and the others fold.
- The Compact Single Line Rule. An incident that touches one line (the usual case of real alerts) is a compact sign panel: the line plate on the left, the title in at most three lines, and one row with "Ver incidencia" and "Ver la línea"; it takes about half the height of the long panel.
- The Phone Opens The Map Rule. Below 1000px the folded map is the first block after the headline, its summary reads as a control and carries the count of affected lines, and "Ver en el mapa" on an incident of several lines unfolds it and scrolls to it.
- The Typed Name Rule. Deleting something that takes other data with it (a map with its lines) asks for its name to be typed; a single line only asks to confirm.
- The Verdict Headline Rule. The statistics page opens with a headline in Overpass 800 at the display size, balanced: "Menos tiempo afectado que / Más tiempo afectado que / Menos incidencias que / Más incidencias que / Igual que" the previous period written out (affected time decides, incidences break ties; no colour, arrow or score), the period's own name when there is nothing to compare, or "Sin incidencias"; the key figures follow, then the verdict sentence, then muted notes.
- The Verdict Sentence Rule. Under the key figures one sentence at body size (max 46rem) carries the figures inline in Overpass 800 ("sumó 12 incidencias, con 4 h de servicio afectado"); the change against the previous period is written in words in the key figures, never as a delta badge or arrow. On a phone the sentence is read by screen readers only (see The Short Answer Rule).
- The Key Figures Rule. The period's key figures are one short row: a 2px ink bordered grid (14px corners, 2px hairline dividers, cells of at least 9.5rem) that wraps without empty cells: Incidencias; Fiabilidad ("88", "de 100"), Llegan a tiempo ("77 %", with "480 de 620 trenes" under it) and Los que llegan tarde ("10 min", "de media") when the punctuality is known; Líneas afectadas on a map, or Tiempo afectado and Máximo en un día (La más larga on a day) on a line; and Afectaron al servicio ("1 de 3"). Each has a bold muted label, a value in Overpass 800 at 1.953rem and, where there is a previous period, its change in words ("... que el 14 de diciembre"). On a phone only the first two show (see The Short Answer Rule).
- The No Hero Number Rule. Key figures are allowed only as that labelled row with a written change; a figure is never a lone decorative hero number, and a change is never carried by colour, sign or arrow alone.
- The Tabs Rule. Views under the summary are a flat tablist: 44px tabs with a 2px hairline border and 10px top corners over a 2px ink rule; the selected tab is filled ink with white text and merges with the rule (focus ring turns yellow on it). Arrow keys, Home and End move and activate, only the selected tab is in the tab order, and the panel is labelled by its tab. The views are "Cuándo y por qué", "Fiabilidad" (only if it is known how some trains arrived), "Evolución" and "Líneas" (only on a whole map); the view lives in the address as `vista`, default "detalle" (left out), and below 30rem the tabs share the row. Tabs are for wide screens only; at 40rem and below the views are Fold sections (see The Fold Section Rule).
- The Flat Columns Rule. A chart is flat columns on a 2px ink baseline: signal blue (#004b8d) bars with a 2px top radius, no gridlines, no frame, 12.5rem tall, a column with a value keeps at least 3% height and a zero column draws no bar. Hover devices darken a selectable column to signal-deep, and a hovered or focused column shows its full value in a flat ink bubble over a quiet guide band.
- The Written Value Rule. Height is never the only carrier of a number: the value is written in Overpass 800 above the column (every column on the few-column charts such as weekdays and the incidences evolution, otherwise only the peak and the selected one) and the same list repeats for screen readers.
- The Selected Column Rule. The chosen period is a darker bar (ink), a 6px baseline and a bold underlined axis label, so it is found without colour.
- The Dashed Gap Rule. A period with no statistics, or whose punctuality is not known, is a short dashed column (2px dashed #46586a, the muted tone, 0.75rem), never a zero bar: absence of data is not zero incidents. The chart's hint says so in words.
- The Chart Is A List Rule. Every chart is an ordered list with an aria-label; each column carries a screen-reader line "label: value" or "label: sin datos", and the drawn column is aria-hidden, and a "Ver los valores" disclosure under the chart opens the same values as a real table (row headers with scope) for touch, keyboard and screen readers. Breakdowns are lists of rows with the name and number visible.
- The Average Guide Rule. A reference such as the average is one dashed 2px ink line across the columns at its height, never a bar and never coloured; the note under the chart names it with its value ("La línea discontinua es la media de estos periodos: 3"), and it is drawn only when two or more periods have data.
- The Day Part Bands Rule. Under the by-hour chart four bands (Madrugada 0-6 h, Mañana 6-12, Tarde 12-18, Noche 18-24) each carry the count of their six hours in Overpass 800 under a 4px line-strong top rule; the largest band's rule is ink, and a sentence names the busiest part of the day ("Empiezan sobre todo por la mañana (de 6 a 12 h): 9 de 20") so the peak is never carried by the rule alone. Below 22rem the hour ranges are dropped.
- The Short Axis Rule. Axis labels and values on charts are short: every third hour (0, 3, 6, ...), three-letter weekdays, short period labels, and durations in their short form; at 26rem or less the time chart writes only the peak and the selected value.
- The Breakdown Row Rule. A breakdown row is the name (the severity badge for severity, so mark and word stay), a flat signal-blue bar (1rem, 2px ink baseline) proportional to the largest row, and the count in Overpass 800 at 1.25rem; rows at zero are left out, and below 30rem the bar drops under the name; on a phone only the 4 largest rows show, with "Ver las N" and "Ver menos". The bar measures count, not severity: blue here is never a severity signal.
- The Each Day Rule. An incidence that lasts several days is counted on each day it occupies in week, month and year periods, and says so in a note; the by-hour and by-weekday charts count only incidences with a duration, on the day and hour they start.
- The Segmented Switch Rule. A choice among few sizes of the same thing (Día, Semana, Mes, Año) is one 2px ink bordered switch with 10px outer corners, 44px cells divided by 2px ink rules; the checked cell is solid ink with white text (the focus ring turns yellow on it), and on a phone it fills the row.
- The Period Stepper Rule. Moving through time is "Anterior" and "Siguiente" buttons around the period written in Overpass 800 at 1.25rem; "Siguiente" is disabled past the last closed period, and below 22rem the written period goes above the buttons. At 40rem and below the stepper is the pair of 44px arrow buttons of the Context Bar (see The Context Bar Rule).
- The Date Jump Rule. A native date input labelled "Ir a una fecha" (minimum 2000-01-01, maximum today) always shows as a labelled field, beside the stepper on wide screens and inside the Context Bar panel on a phone (the panel itself is the fold, so the field has no disclosure of its own); it jumps to the period that holds that day, waits 500ms after typing and ignores out-of-range dates. Changing the period size keeps the date. Tab and date changes replace the history entry, and the evolution and lines views request their data only when they open.
- The Choice Chip Rule. A choice between metrics or orders is a row of 44px radio chips with a 2px control-border (#66788a light, #7f98ae dark); the checked one has an ink border, a quiet fill and bold text. It is a different thing from the segmented switch: chips pick what is measured, the switch picks the period.
- The Ranking Row Rule. Lines with most trouble are an ordered list of rows, never a table: the line plate and route name on the left, two figures right-aligned with tabular numerals (incidences, time affected) and a compact "Ver" button; a 2px ink rule opens the list and 1px rules separate rows, ten rows show at first and the rest unfold, and lines with no incidences are only counted in one muted sentence. On a phone (40rem and below) a row is the plate and name with the "Ver" button on the first line, the two figures on one line and then the proportional bar, about 104px per row; sorted by "Menos fiables" a row has three figures (the score, on time, mean delay, the third under the other two), its bar is the score over 100, and the lines without a score are named in the muted sentence; inside a Fold section the list is bare.
- The Context Bar Rule. At 40rem and below the controls collapse into one sticky bar at the top of the page (flat, on --surface-raised, 2px ink border, 10px corners, 8px from the top, below the fixed bottom navigation in z-order): a 44px previous button, a central button that shows the map (and the line) in small bold muted text over the period in Overpass 800 with a drawn chevron, and a 44px next button, disabled when the next period is not closed. The central button opens a panel under the bar with the map, the line, the Día/Semana/Mes/Año switch and the date jump, closed by a "Ver las estadísticas" button; the panel scrolls inside itself. Choosing a chart column or "Ver" on a line is reflected in the bar, which stays in view while the page scrolls, so the rider always knows what is being read and can step without going back up.
- The Known Or Not Said Rule. Punctuality is only said when it is known. The view has two parts: "Cómo llegan", rows from "A tiempo" (5 min o menos) to "Cancelados" with a signal bar and the number, and "A qué horas", the four parts of the day with the percentage, "11 de 21" and a bar over 100 %. With less than half of the trains known there is no percentage but a sentence ("Solo se sabe cómo llegaron 42 de 106 trenes: hace falta al menos la mitad para dar una nota"), a part of the day says "No se sabe", and a network of which nothing is known has no figure, tab, order nor metric about it. A muted note counts the unknown trains and says that TrainFyre measures it and that it is not an official figure. There is one hue: a delay is never coloured as a severity. The word for the trains comes from the type of the lines (trenes, autobuses, tranvías).
- The Your Week Rule. "Tu semana" opens "Mi cuenta" when the account has alerts, before any form, and never appears in the account of someone else. It is a list of the followed lines in the last whole week, from the least to the most reliable and the ones without a score last: the plate, the route in bold, its map muted, one line that says why ("54 % a tiempo · 10 min de retraso medio · 2 cancelados · 3 incidencias"), the score in Overpass 800 over "de 100" and a compact "Ver" that leads to the reliability of that line that week, with the same signal bar over 100 as the line ranking. Without a score there is neither a number nor a bar but the reason ("Sin nota: no se sabe cómo llegan sus autobuses"). The stamp is not used here. On a phone the plate, the score and the button share the first line. Ten lines show at first.
- **The Box Is A Page Rule.** A box for another web is a page of its own that fills the frame it is given: --surface under a 2px --line-strong border with 14px corners, 16px of padding and 12px between its parts, with no header, menu or footer of TrainFyre. It always has the same three parts: at the top what it is about (the plate of the line and its route in bold, or the name of the map at --text-lg), in the middle one answer, and at the bottom, under a 1px --line rule, who the data is from ("Medido por TrainFyre", "Datos de TrainFyre" or when it was updated) and a link that is at least 44px high ("Ver en TrainFyre", "Ver las 9 líneas"). The bottom stays at the end of the frame, whatever the content takes. Every link opens the site that serves the box in another tab. A box shows what there is, and only says that something is not known when it has nothing else to show.
- **The Box Answers One Question Rule.** There are five boxes. "Estado": how it runs now, with up to two incidences of a map and three plates in each. "Resumen": the score over "de 100 en fiabilidad" with its bar, the ones on time, the cancelled ones and the incidences; without a score, the number of incidences and the days that had them. "Incidencias": "6 de 31 días con incidencias", the strip of days, the most repeated cause and the time affected, or the lines affected in a map. "Puntualidad": the percentage on time, how late the others were and one row for each delay. "Comparativa": the five lines of a map that did worst, by score or, if none has one, by incidences. The main figure is Overpass 800 at --text-2xl with its words beside it, and the others are rows with the name muted on the left and the figure in bold on the right, parted by 1px --line rules. The bars of a box are 8px pills of signal blue over --line, always with their number written. The ones of a period say its dates ("Del 1 al 31 de diciembre de 2026") and, if some days are missing, say so in a notice wash ("Solo hay datos hasta el 25 de diciembre.").
- **The Day Strip Rule.** The days of a period are one bar each, 2px apart: a tall ink bar if the day had incidences, a low --line-strong one if it had none, and a low dashed outline if there is no data of it, so height and outline tell them apart and not only colour. A week writes the name of each day under it and a month only its first and last day. A legend names the marks that are seen, and the whole strip is one image for screen readers that says which days had incidences.
- **The Fixed Height Rule.** A web cannot know how tall the page of another one is, so each box has a fixed height, measured with every map at 328 and 440px, its greatest width. In a box the name of a route in the comparison is cut with an ellipsis instead of wrapping, so that five lines always fit; the plate is never cut.
- **The Box Guide Rule.** "Pon TrainFyre en tu web" (/insertar) is a guide of three steps, "Elige qué enseñar", "Copia el código" and "Pégalo en tu web", with the real box beside them, sticky under "Así se verá"; at 60rem and below it goes between the choice and its code. The box, its period and its colours are choice chips with one muted line that explains them, and only what has something to show is offered: the punctuality if it is known, the comparison if no line is chosen. It is reached from the footer, from each line and from the statistics, already filled in.
- The Impact Rule. The page of an incidence ends its facts with how much it takes, as two plain facts and never as one mixed figure nor a gauge: "Parte del mapa" ("92 %: 219 de sus 238 líneas") and "Parte del día" ("36 %: 8 h 45 min de hoy", over 24 hours and in the clocks of its place). The percentage goes first and is rounded down ("Menos del 1 %" instead of zero). What is not known is left out with its label: the part of the day without an announced end, both parts in a notice, because it does not affect the service.
- The Reliability Stamp Rule. The score of a map or a line, from 0 to 100, is never shown without where it comes from. "Por qué tiene un 88" has its two parts, Puntualidad and Servicio, each with the trains it is calculated with, its number and a signal bar over 100, and the sum in bold ("La nota es la media de las dos: (78 + 98) / 2 = 88."). Beside it, the score is drawn as the date stamp of an old station: two signal blue rings turned 7 degrees, the name of the map or "LÍNEA C7" around the top, "FIABILIDAD" around the bottom, the score and the period in the middle; 12rem, 10.5rem on a phone. It is blue and never red, because red means a severity, and it does not change with the score. It is only drawn (hidden from screen readers, the title says the same), appears once per page and never in a list, where the score is a plain number. Without a score there is no stamp and the view says why.
- The Fold Section Rule. On a phone the tabs give way to flat sections titled as questions ("¿Qué líneas fallan más?", "¿Es fiable?", "¿Cuándo empiezan?", "¿Por qué ocurren?", "¿Cómo ha ido hasta ahora?"): a 2px ink rule above, the question in Overpass 800 at the large size, a one-line muted hint with the essence of the answer that stays visible when the section is closed, and a drawn SVG chevron (2.5px stroke, round caps) at the right, in a header button at least 3.5rem high with a 3px focus ring drawn inside. A section mounts its content, and fetches its data, only when opened. The line ranking is open by default on a whole map and absent when a line is chosen; "¿Es fiable?" is open by default when a line is chosen, or "¿Cuándo empiezan?" if the punctuality is not known. Content inside a section is bare: no card, no frame, no title of its own, never a box in a box.
- The Short Answer Rule. On a phone the answer comes first and the rest on request: the headline and only two key figures (Incidencias and Fiabilidad, or the affected lines or time if the punctuality is not known) are shown; the other figures, the gloss "Las incidencias informativas no tienen duración, así que no suman tiempo afectado." and the notes sit behind a "Más datos" toggle (44px, bold, drawn chevron) that mounts them only when opened; the verdict sentence is kept for screen readers only. The page's lead sentence under "Estadísticas" is also left out on a phone. Breakdown lists show their 4 largest rows with "Ver las N" and "Ver menos".
- **The Field Error Rule.** A field that fails says why under itself, in Spanish, in bold --error-text (#b00d29 light, #ff9aab dark, 4.5:1 on the surface) with role="alert"; the control takes aria-invalid and aria-describedby pointing at the message and a 2px --error-text border, so the message and the border always go together and colour is never the only carrier. The message says what to do and gives the number needed ("Escribe al menos 12 caracteres (llevas 5)", "Rellena este campo.", "Elige una opción.", "Escribe un correo válido."). It appears when a submit is rejected, or on leaving a field the person already typed in (never on tabbing past an untouched one), and clears the moment the value is valid. The browser's own bubble is suppressed (it is missing on some phones and speaks the browser's language), and the form gives focus to the first invalid field only.
- **The Password Field Rule.** A password field is a label and an input as siblings (a button cannot sit inside a label) with a 44px secondary "Mostrar"/"Ocultar" button beside the input (aria-label "Mostrar contraseña"); the input has autocapitalize none, spellcheck off and enterKeyHint next or go.
- **The Plain Retry Rule.** A load error is one error notice with a "Volver a cargar" button; with no connection it says "Sin conexión a internet…", retries by itself when the connection returns and keeps the button. Error copy from the API layer is plain Spanish for riders and never names the backend, API, HTTPS or CORS ("No se pudo conectar. Comprueba tu conexión e inténtalo de nuevo.", "Algo ha fallado de nuestro lado. Inténtalo de nuevo en unos minutos."). Never offer a retry that cannot help: when the server answered 404 and nothing older is shown, useResource flags it as missing and Retry swaps "Volver a cargar" for a way back (a ButtonLink to a back {to, label}): a missing incidence offers "Volver a incidencias", another user's account opened by an admin "Volver a usuarios"; one's own account keeps the retry.
- **The Freshness Rule.** Live-data screens say how old what they show is, under the heading, as one muted small line (--muted, --text-sm 0.9375rem, tabular numerals): "Datos de las 17:59 (hace 3 min)". It ages by itself every minute (ahora mismo, hace N min, hace N h, hace N d) and adds " · Actualizando…" while a new version is requested. Pressing "Actualizar" never empties the list: the previous data stays visible until the first new page arrives. If the refresh fails the previous data stays and an error notice (text plus border, never colour alone) says "No se pudo actualizar. Lo que ves es de las 17:48 (hace 12 min)." with a compact "Reintentar" button, or "Sin conexión. Lo que ves es de las 17:48 (hace 12 min). Se actualizará solo al volver." when the device is offline; it retries by itself on the 'online' event.
- **The Bottom Navigation Rule.** At 720px and below, except on a phone on its side, the section links leave the header and become a fixed bottom bar (flat, on --surface-raised, 3px ink top rule, links at least 3.5rem high, z-index 10), each a drawn SVG icon above its Spanish label at --text-xs: network is two stops joined by a route, incidences a list (never the warning triangle, which is the severity mark), statistics three columns, admin sliders; 24px, 2.5px stroke, round caps, currentColor, aria-hidden, the label names the section. The place the rider is in is ONE solid ink block (nav::before, 1/N of the width, translateX(index * 100%), --count and --index set from the active route) that slides between sections with --duration-base and --ease-out and fades out when no section is active; the active link is transparent with surface text over it, so there is one indicator, never one per link. The bar hides (translateY(100%)) when the page scrolls down past 80px and returns on scrolling up (a gesture counts after 8px of accumulated movement; always visible at the top and at the bottom of the page), and it always stays visible while it contains focus (:focus-within). A phone on its side (560px to 720px wide and at most 480px high) keeps a single 3rem bar with the sections in it and without the name of the app or the picture, so the content has the height. On wide screens navigation stays the text-only top nav, the current tab a solid ink block merged with the 3px header rule.
- **The Fine Pointer Hover Rule.** Every :hover rule lives inside @media (hover: hover) and (pointer: fine), so a touch screen never keeps a stuck hover; :focus-visible and :active rules stay outside it. Hover only refines: nothing is reachable or readable only on hover.
- **The Share Preview Rule.** the server writes in index.html the title, the description, og:title, og:description, og:url, the canonical address and og:image of each page, all with the official address of the installation; index.html only carries what is the same everywhere (og:type website, og:site_name, og:locale es_ES, the size of the image and twitter:card summary_large_image). The text speaks of public transport and of the app, never of the operators, which change. The image, public/og-image.jpg, is flat, 1200x630: the map with its affected lines and its incidences, and the question "¿Hay incidencias en tu línea?". An incidence shares its lines and its title, with its severity and its first words.
- **The Balanced Label Rule.** Button labels use text-wrap: balance so a label never leaves one word alone on a line, and full-screen and scrollable-panel heights (the Context Bar panel, the admin side panel, the diagram) use svh, never vh or dvh, so a phone's browser bars do not cut the page and a panel does not jump when the bar folds.
- **The Progress Bar Rule.** A flat 0.75rem pill track (2px --control-border, --surface-quiet fill) holds a fill that grows by width over --duration-base with --ease-out and is --muted while below the goal; on reaching it the fill and the border turn --signal, the brand blue, never a severity colour (red, yellow or green would read as good or bad). It is role="progressbar" with an aria-label and aria-valuemin, aria-valuemax and aria-valuenow clamped to the range, and it is never the only carrier of progress: the words are always written beside it. The password field uses it for length (always on registration, only once typing on the account's new password so an empty optional field stays quiet): "6 de 12 caracteres como mínimo." while short, "Ya cumple el mínimo de 12 caracteres." when reached; the live feedback comes before and instead of scolding. The field's own hint then gives only the other limit ("Como máximo 128 caracteres."), because the bar already states the minimum: a limit is written once, never twice.
- **The Hold To Confirm Rule.** Every irreversible deletion of a single thing is confirmed on the Hold Button, and no native confirm remains in the app: the account ("Eliminar mi cuenta", under its cost in words: "Se eliminará la cuenta y sus suscripciones. Esta acción no se puede deshacer."), the profile photo ("Eliminar foto"), one alert ("Eliminar" on its card) and, for an admin, an incidence ("Eliminar" beside "Editar" in the verdict hero). On the photo the Hold Button is the Form\'s secondary action: "Subir foto" and "Eliminar foto" share the action row at opposite ends, on a phone too (grid auto | minmax(0, 1fr), 12px row and 24px column gaps), so the deletion stays away from the main action, and the hint aligns right under "Eliminar foto" and wraps into the space left instead of pushing the row down. It is the danger button (44px, 2px --danger border, --danger text on the surface) with the action as its label and a --text-sm hint under it, tied by aria-describedby: "Mantén pulsado, o pulsa dos veces seguidas, para confirmar." The hint is --muted through var(--hold-hint, var(--muted)); a host on a coloured panel sets --hold-hint to its own foreground (the incidence verdict hero sets it to --panel-fg on its actions) so the hint keeps AA on the severity panel. Two ways, either one enough. Holding: while the pointer is down a copy of the label in white on --sev-high is uncovered from left to right (clip-path, 1.2s linear, so the text reads on both sides of the edge), and when it is full the action runs; releasing early drains the fill over --duration-base with --ease-out and nothing happens, and a release after 250ms never counts as a press. Pressing twice: the first press (a short tap, Enter or Space) arms it, the label becomes "Pulsa otra vez para confirmar", the button takes --error-bg and a 4px --danger thread along its bottom edge shrinks over 4s; a second press within those 4s confirms, otherwise it disarms by itself. The armed state is announced through a polite role="status" ("Pulsa otra vez para confirmar."), the fill copy is aria-hidden, only the primary pointer button starts a hold, and once running it is disabled and aria-busy with "Procesando…" (see The Busy Sweep Rule); a failure is an error notice under it. Under prefers-reduced-motion there is no hold: the hint says "Pulsa dos veces seguidas para confirmar." and the run-out thread stands still while the 4s window still applies. It differs from the typed-name alertdialog (see The Typed Name Rule): holding guards the deletion of a single item or of one's own account; typing the name guards a deletion that takes other records with it.
- **The Busy Sweep Rule.** A button that has sent a request and waits for it (the submit of every Form, an Action, the Hold Button, the danger button of the typed-name ConfirmDialog) is disabled, carries aria-busy="true", says "Procesando…" instead of its label and shows a sweep: a 3px bar of the button's own text colour (currentColor, so white on signal, ink on secondary, red on danger; never orange, never a severity signal of its own), 40% of the width, crossing the bottom edge from left to right (translateX -100% to 260%) every 1100ms with --ease-out, clipped by the button. It appears only for the request's lifetime and only on the button that started it; the words carry the state and the sweep only shows that something is moving. It is not the Progress Bar, which measures a known amount toward a goal with a value and words, nor the skeleton pulse, which stands in for content not yet loaded; the sweep has no value and no goal. Under prefers-reduced-motion it stands still as a 3px bar at the left of the bottom edge, and "Procesando…" says the rest.
- **The Success Mark Rule.** A notice that confirms a completed action (a create, a save or a delete that succeeded: "Línea creada.", "Datos de la cuenta actualizados.", "Cuenta eliminada.") carries a check drawn beside its text: an inline SVG (16-unit viewBox, 1.25em square, a 2.25 --signal stroke with round caps and joins, no fill), aria-hidden and not focusable, traced once by stroke-dashoffset (pathLength 1) over 420ms with --ease-out after an 80ms delay. Pages raise it with notifySuccess(); notify() and the session notices ("Has cerrado la sesión.", "Tu sesión ha caducado. Vuelve a iniciar sesión.", "La alerta no tiene cambios.") stay plain, because nothing was completed. An error never carries it: when error and success meet, the error wins. The app notice is keyed by its text, so each new notice mounts and draws again. The words carry the message and role="status" announces them; the check only confirms. It is signal blue, never orange, green or a severity colour, and it is not a severity mark. Under prefers-reduced-motion it shows already drawn.
- **The Nested Radius Rule.** A control set inside another control takes --radius-nested: the outer radius minus the 2px border and the 4px padding, never below half the outer, max(10px − 2px − 4px, 10px / 2) = 5px, so the corners stay concentric. The Context Bar step buttons inside the bar, a line plate inside a line choice option and the "Elegir imagen" button inside the File Picker box (4px box padding, so the same 5px) use it; a nested control never copies its container's radius.
- **The No Dead Gap Rule.** Adjacent navigation links (the wide-screen header tabs, the admin subnav) sit with no gap between them: the 4px separation is a transparent left border of the link on the right with background-clip: padding-box, so the pointer never lands in a dead strip and the hover block does not blink off between links, while the separation still shows.
- **The Source State Rule.** The state of a data source ("Al día", "Revisar", "Falla") reuses the badge and the marks of the severities OK, Moderada and Alta with its own words, in Administración only. Each source is a row: what it is and what it brings, the badge, the age of its last reading and, in bold, why it is not up to date. The headline sums them up ("Falla 1 fuente y hay otras 2 por revisar") and the providers that need attention go first. It is evaluated at the time the data arrived, never with the clock, so a page left open does not say that everything has stopped.
- **The Whole Row Rule.** The admin line being edited is marked as a whole row: a paper fill, a 2px ink outline drawn inside the row (offset -2px) and an "En edición" badge under its name, with aria-current on the row; never a side stripe.
- **The Invite Rule.** The invite to follow lines on the network page is one flat section labelled by its h2, with the notice look (--notice-bg, 2px --signal border, --radius-control, 16px padding, 8px gap, 24px above it) and no card of its own: a --text-lg title that says what is gained, one sentence, and one primary action as a ButtonLink with at most one secondary beside it. A guest reads "Sigue tus líneas" and "Con una cuenta eliges tus líneas, días y horas, y las ves aquí primero." with "Crear cuenta" (primary) and "Ya tengo cuenta" (secondary); a signed-in rider who follows no line reads "Todavía no sigues ninguna línea" with "Crear una alerta" (primary), and the text says plainly that the e-mail alert is not active yet. It shows only to guests and to riders without lines, and it comes after the incidences, never before them: looking up the status of the network never requires an account.
- **The Honest Title Rule.** The network page headline says "Tus líneas hoy" only when the signed-in rider follows lines of the map shown, exactly when the summary speaks of "tus líneas"; otherwise, also for a signed-in rider with no lines on that map, it is "Estado de la red". The headline and the summary never disagree.
- **The Rider Words Rule.** Copy a rider reads never names the backend, the API, a UUID, a role code or a project stage such as MVP. The account type is written in Spanish through roleLabels as "Tipo de cuenta: Usuario" or "Administrador" ("Sin datos" when it is unknown); the account identifier ("Identificador") is shown only to someone viewing another account, never on one's own; a feature still being tried carries the badge "En pruebas"; and a limit is said as what the rider can or cannot do ("El tipo de cuenta no se puede cambiar desde aquí.", "Todavía no enviamos correos ni avisos al móvil"). Administration copy uses the same plain words ("Las cuentas nuevas se crean como usuario, sin permisos de administración."). The footer says "Versión <version> (de prueba)", never "Versión MVP". Operators never type a technical format either: the incidence editor asks for a duration in hours and minutes, never an ISO 8601 text. Copy never promises what the app does not do yet: sign-up reads "Crea una cuenta para elegir tus líneas y guardar tus alertas.", never that the rider will receive alerts.
- **The Hours And Minutes Rule.** The alert time fields ("Desde las", "Hasta las") are native time inputs that show hours and minutes, defaulting to 07:00 and 09:00; seconds appear (step 1) only when a saved alert already has them, so they are not lost when it is saved again. The incidence editor follows it too: its date and time show to the minute (seconds only when the saved value has them), and its duration is two number fields side by side in the "Duración o retraso" group, "Horas" (0 or more) and "Minutos" (0 to 59, hint "De 0 a 59."), never an ISO 8601 text (see The One Answer One Group Rule); the app builds the stored PT…H…M value (durationFromParts, durationParts) and keeps the saved value when the parts are unchanged.
- **The Day Beside The Time Rule.** A time never stands alone when its day is not today. A running incidence ends "Hasta las 12:30" only when the end is today, otherwise "Hasta mañana a las 08:45" or "Hasta el 27 dic a las 08:45" (endLabel over dayPhrase: "hoy", "mañana", "ayer", or "el" with the day and the short month without its full stop), on the line panel and the incidence panel alike. The incidence detail says when an incidence that has not started begins ("Empieza el 24 dic a las 20:30") and when a finished one ended ("Terminó ayer a las 08:00") through timingLabel, which reads as endLabel while it runs. An instant incidence shows no end. A full date is written one way across the app: displayDate gives the day, the short month and the year, then the time with two-digit hours as the panels write it (timeLabel), "19 dic 2026, 00:05", never "0:05"; in the incidences table that date cell never wraps (white-space: nowrap).
- **The Primary First Rule.** In a row of header actions the primary action comes first, in the source and on screen ("Nueva incidencia" before "Ver el historial" and "Actualizar" on the incidences list), so on a phone it is seen without searching for it.
- **The Danger Rule.** Destructive controls take their text and border from --danger: the text and border of the danger button (and so of the Hold Button), and the border and h2 of the danger card. In light it is var(--sev-high-bg), #c8102e, so the look does not change; in dark it is var(--error-text), #ff9aab, because #c8102e on the dark surface was 2.75:1 and failed AA. The severity panels keep --sev-high-bg as a panel colour with its own --sev-high-fg text in both themes; a severity panel colour is never text on the dark surface.
- **The Quiet Focus Rule.** On every navigation the app places the page (at the top, or where it was left on Back and Forward; see The Scroll Memory Rule), moves focus to <main> (tabIndex -1) with focus({ preventScroll: true }) and sets the document title to the page's name: screen readers land on the content, but the page does not scroll, so the header never jumps on load. The "Saltar al contenido" skip link focuses <main> without preventScroll, because there the jump is what was asked for.
- **The One Answer One Group Rule.** Fields that answer one question are one fieldset (shared .group): a legend that names the question, a muted --text-sm hint 4px under it tied to the group by aria-describedby, the fields 12px below, and 32px outside the group, so there is more air around the group than inside it. Two short values sit side by side in a .pair (two equal columns 16px apart, at most 30rem, also on a phone). The incidence editor asks "Duración o retraso" (hint "Para incidencias pasadas, indica cuánto duraron; para futuras, el retraso previsto.") with "Horas" | "Minutos" and the "Sin retraso / instantánea" check inside the group; the alert form asks "Franja horaria" with "Desde las" | "Hasta las" under its zone and midnight hint. The same proximity holds in lists: on a phone an incidence card sets 8px more under its title and cause than between its data, so the title reads as one group and the data as another.
- **The Hanging Mark Rule.** In the incidence verdict panel the severity mark hangs in the left column and everything else (the severity word and title, the plates of the lines, the actions) shares one left axis in the second column (grid areas "mark text" / ". lines" / ". actions"); the actions align to flex-start, so "Editar" keeps its own 44px height beside the Hold Button and its hint. The facts under the panel are a definition list with a max-content label column and the value in the rest, 24px apart, so a label reads beside its value, never across the page.
- **The Optical Centre Rule.** Small marks are centred by eye, not by box. A close control draws its cross (CloseIcon: a 20px SVG, two 9-unit strokes, 2.5 stroke, round caps, currentColor, aria-hidden) instead of the × glyph, which sits below the midline and changes with the font; the button carries the name ("Cerrar aviso"). The down chevron is drawn half a unit above the geometric centre (M4.5 7 10 12.5l5.5-5.5), like the up one, so both read centred, and the disclosure chevron is raised 2px (translate 0 -2px) to the centre of the Overpass caps beside it.
- **The Address Keeps The List Rule.** The incidences list keeps what the rider is looking at in the address (readIncidenceView, writeIncidenceView): texto, mapa, linea (repeated, only with a map), gravedad, causa, desde, hasta, vista=historial and pagina (from 1), with defaults left out so the plain list has a clean address; an unknown or malformed value is ignored, never turned into an empty list. A change replaces the history entry, so Back leads to the previous page and never undoes a filter, and any change returns to the first page. Arriving with filters set (Back, a reload, a shared link) opens the "Filtros" disclosure, and its summary counts them in muted --text-sm 600 text: "Filtros · 1 activo", "Filtros · 2 activos" (several lines count as one filter).
- **The Scroll Memory Rule.** A new page starts at the top; Back and Forward return to where that history entry was left, as on a classic website. The position is saved per history entry (history.scrollRestoration manual, kept for the life of the tab) and restored once the page is tall enough, watching the body grow with a ResizeObserver while the data arrives; it gives up after 3s or as soon as the rider takes over (wheel, touch, a key or a pointer press). Search parameters written to the address do not move the view.
- **The Footer Rule.** The footer says what the menu does not and never repeats the sections (they are already in the header, and in the bottom bar on a phone): who makes TrainFyre, where its code is and where its data comes from. It is a --surface band under a 1px --line top rule with --text-sm --muted text, in three sections named by their h2: "TrainFyre" (the name at --text-lg 800 in the display face, "Información para moverte mejor." and "Trabajo Fin de Grado de Pablo Sainz López en la ETSII, Universidad Rey Juan Carlos. Tutora: Natalia Madrueño Sierro.", his name linked to his GitHub), "Proyecto" ("Código en GitHub", "Licencia Apache 2.0", "Pon TrainFyre en tu web", "Privacidad", "Aviso legal", and "Versión <version> (de prueba)" as plain text, the version read from package.json) and "Datos" (Renfe Cercanías, EMT Madrid, Consorcio Regional de Transportes de Madrid, © OpenStreetMap and Protomaps, each linked to its source). Section titles are --text-sm 800 ink in the display face and paragraphs stop at 46ch. "© year Pablo Sainz López" closes it across every column, above a 1px --line rule. Links are ink text links at 600 with a 1px control-border underline that turns currentColor and 2px on fine-pointer hover, and each list link sits in a row at least 44px high. Three columns (2fr, 1fr, 1.5fr; 24px row and 48px column gaps) on wide screens; at 720px and below the first section takes the whole row and the two lists share the next one, in one column if the text is too large for two. "Administración" is not a page of its own: /admin leads to /admin/usuarios, replacing the entry.
- **The File Picker Rule.** A file is chosen with the File Picker, never the bare native input, whose "Choose File" and "No file chosen" follow the browser\'s language instead of the page\'s. It is a box like a text field (44px, 2px --control-border, --radius-control, 4px padding, --surface) holding a secondary-style button, "Elegir <noun>" (surface, 2px ink border, 700 --text-sm, 12px side padding, as tall as the target minus the box padding and border, --radius-nested), and beside it the chosen file name or "Ninguna <noun> elegida" in --muted --text-sm, cut with an ellipsis; the profile photo reads "Elegir imagen". The real input stays, invisible (opacity 0, never hidden) and stretched over the whole box, so the click, the keyboard, the focus and the accessible name are its own and the drawn button and name are aria-hidden. Its focus is drawn on the box through :has(:focus-visible) (3px --focus outline, 3px offset), aria-invalid turns the box border --error-text, a fine-pointer hover gives the button the quiet fill and a press gives it --pressed. Nothing styles ::file-selector-button.
- **The Open Line Rule.** A line opens inside the network page, never on a page of its own that repeats it: in the panel, the line takes the place of the list, which stays hidden and is as it was on coming back. The panel says, in this order, the way back ("Estado de la red", with a drawn chevron), the plate with the route name, how the line runs (its sign panel without plate, route or link, because the title already says them) and its stops. Its address is the home page with proveedor, mapa and linea, so it can be shared, and Back closes it. Opening it starts at the top, focuses the title and names the tab ("Línea C4: …"), and with a stop chosen it brings that stop into view; closing it returns the focus to what opened it. Every plate or link that names a line leads here.
- **The Line Is Drawn Rule.** The stops of a line are an ordered list drawn as the line itself: a vertical band of its colour (8px, with a 1px ink edge at each side so that a light colour shows on white and a dark one on dark), a 20px ring with a 4px ink border at the ends of the route and at the stops with transfers, and a short ink tick at the others. A stop is a full-width button of at least 44px; the ends are bold and the chosen one has a 3px ink ring, a quiet fill and bold text. A line of two routes shows the direction as a title ("Hacia Parla") with "Cambiar sentido"; with more than two, a "Recorrido" select names them. The band joins only stops that follow one another: the ones where only some services stop go apart, folded under "Algunos servicios paran en N paradas más", without band or ends.
- **The Transfers On Request Rule.** A stop names at most three transfer lines, with their small plates, and then "+N"; choosing it unfolds all of them as 44px links, each to its line, which opens at the same stop: in the direction that stops there and, if it is another platform of the station, at that one. The summary is part of the button of the stop, never a link inside a button.
- **The Open Line On The Map Rule.** With a line open, only that line keeps its colour and casing and the others recede; its code plate leaves, because the panel says which line it is and the names of the stops need the room. Its stops are dots with the outline of the line (larger for the chosen one, with a 32px invisible target), and only the two ends and the chosen stop carry a name: a flat ink-bordered label beside the dot, moved to another side or left out where it would cover a stop or fall under a panel. The names on the map are for the eye only: the list has all of them. Choosing a stop on the map or on the list marks it in both, and the map moves only if the stop is out of sight, without changing its scale.
- **The Vehicles On The Line Rule.** The vehicles of the open line are shown on what is already there, its stops and its map, never on a list or a page of their own. On the list each one is a 28px sign on the band (--ink, 2px --surface-raised border, 8px corners, the drawn front of its line type): over the stop where it is stopped, or on the band before the stop it goes to; several go side by side, 8px apart. Its words are a line of their own under the name of that stop, inside its button, at --text-sm: the delay in 800 first, then what it does with its platform ("Parado en la vía 2", "Llegando por la vía 8", "En camino"), its last stop only if it is not the one of the route, and how long ago it was seen only from two minutes on. The sign is not a control: the row is.
- **The Delay Is Not Severity Rule.** A delay is words in the ink of the text ("7 min de retraso", "En hora", "2 min de adelanto"), in whole minutes, and never takes a severity colour, a severity mark or the orange of the flame: those say what an operator announced, not what was measured. A delay that is not known is not written, never "En hora".
- **The Vehicle Near And Far Rule.** On the map a vehicle is the same sign as on the list below zoom 13. From there on it is a drawing from above of what runs on that type of line (rail, metro, tram, bus, ferry or other), with a white body, a 2.5px #12263a outline and the colour of the line in both themes, turned along the path towards where it goes, and larger as the map gets nearer. The change follows the zoom while it moves, never when it ends: one fades into the other in --duration-base (180ms, --ease-out), at once under reduced motion. If it is not known which way it looks, it stays a sign. The names of the stops go over the vehicles. Pressing a vehicle chooses its stop; like the names, vehicles on the map are for the eye only, because the list says all of them.
- **The Extra Leaves In Silence Rule.** What is an extra to the page, like the vehicles, never breaks it: if it is not known, nothing is shown and nothing is said, neither an error nor "no hay trenes", because there may be some. Above the stops, one line says how many run and how old that is ("7 trenes en marcha en este sentido. Actualizado hace menos de 1 min."); the age is always there, so nothing moves when it changes. They are renewed every 20 seconds while the page is in view: on the list without animation, and on the map each vehicle that has moved glides to its new place in 600ms (--ease-out), as long as the framing of the map takes, and at once under reduced motion; if that fails, the last ones stay for five minutes and then leave. The next departures follow the same rule, but leave after one minute, because some of them will have gone.
- **The Departures In Their Stop Rule.** What leaves a stop next is said inside the row of the chosen stop, under its name and above its transfers, only for the open line and the direction on screen: the next four, and the cancelled ones between them. Three columns shared by all the rows: the expected hour at --text-lg 800 with tabular figures, the minutes left in 700 ("en 7 min", so that they are not read as part of the delay, "Ahora" under one, nothing from an hour on), and what is known, with the last stop under it only if it is not the one of the route ("a Fuenlabrada"). The day goes before the hour only if it is not today and is more than an hour away ("Mañana 06:05"), and whose hour it is goes in the title only if the device has another one. A cancelled departure keeps its place with its hour struck through and the word "Cancelado", never the line alone.
- **The Sure And The Planned Rule.** A departure says how sure it is. What is known of the vehicle ("3 min de retraso", "En hora"), "Cancelado" and "Sin confirmar" are written in 700; "Según horario", which only the timetable says, in --muted. If all of them come from the timetable it is said once, in the title ("Próximas salidas, según el horario"), and not in each row. None of them takes a severity colour.
- **The Dimmed Answer Rule.** Changing the period, the map or the line of the statistics never empties the page: the answer on screen stays, dimmed to 0.6 opacity only after 200ms, with aria-busy, until the next one arrives, so the open sections and the chosen metric are kept. The skeleton is only for the first load.
- **The Focus Comes Back Rule.** When a request fails, or its button was disabled meanwhile, the focus returns to what started it. In a dialog or an editor panel, Tab stays inside and closing returns the focus to its opener. Holding Enter counts as one press, never as the two that confirm a deletion.
Don't:
- Don't use shadows.
- Don't put a literal colour in a component where a token exists, or change a severity colour, mark or word for the dark theme.
- Don't animate layout (height of a panel, width, position), except the approved grow and shrink of a disclosure, or add motion that is not an answer to a touch, an opening or a data change; no bounce, spring or looping decoration.
- Don't use orange, or colour alone, for status.
- Don't put an eyebrow, kicker or small label above a heading.
- Don't make a generic operator portal: no list of cards with coloured pills over a stock map.
- Don't make anything childish or toy-like: no mascots, bubbly radii beyond 14px, or playful motion.
- Don't draw crossing lanes or invent stops in the diagram.
- Don't ask a third party for map tiles, fonts or icons; the base map is served by the product.
- Don't dock a fixed column beside the map; panels float over it and size to their content.
- Don't repeat one incident as many identical panels, and don't list every incident open: fold the less severe blocks.
- Don't let a plate without an incident share the colours of severity: it has an ink border, the affected ones a white border and their mark.
- Don't use the text face for line codes or headings.
- Don't put a bordered box or a card inside a card, not even for a placeholder: use a rule.
- Don't show a bare chart: no column without its written value or screen-reader line, and no chart whose only reading is bar height or colour.
- Don't draw a missing period as a zero column, and don't use a table for the ranking of lines.
- Don't show a lone giant number or a change by colour, sign or arrow alone; key figures keep their label and their words.
- Don't nest a card, frame or second title inside a Fold section: its content is bare under the question.
- Don't mount a closed Fold section or fetch its data before it is opened.
- Don't dock the Context Bar above the fixed bottom navigation in stacking order, and don't make it a card: it is flat with a 2px ink border.
- Don't show all four key figures, the gloss and the notes on a phone before the rider asks for "Más datos".
- Don't headline a period as "Mejor" or "Peor", or with colour, an arrow or a score: the headline names what it compares.
- Don't rely on the browser's validation bubble, scold a field the person has not touched yet, or put a button inside a label.
- Don't replace data with a blank skeleton or a bare error when an update fails, and never present old data as current.
- Don't use the warning triangle as a navigation icon: it is the severity mark.
- Don't animate an entrance from scale 0.
- Don't leave :hover outside @media (hover: hover) and (pointer: fine).
- Don't draw a progress bar in severity colours, or show progress with no words beside it.
- Don't confirm a destructive action with the browser's native confirm, or make holding the only way to confirm: pressing twice always works, also by keyboard and with reduced motion.
- Don't give the busy sweep a value, a goal or a colour of its own, or leave a waiting button enabled or without "Procesando…".
- Don't put the success check on an error or an informational notice, colour it orange, green or a severity hue, or loop it.
- Don't mark a current, selected or edited item with a side stripe: outline it whole and say it in words.
- Don't copy the outer radius onto a nested control.
- Don't leave a dead gap between adjacent navigation links for the pointer to fall into.
- Don't show ids, role codes or technical terms (backend, API, UUID, MVP) to riders.
- Don't put an invite to create an account before the network status, or make an account a condition for reading it.
- Don't title a view "Tus líneas" when the rider follows none of the lines it shows.
- Don't use a severity panel colour as text on the dark surface; destructive text and borders take --danger.
- Don't write a bare line-height number in a component.
- Don't use the × glyph or any font character as a close icon.
- Don't push a history entry for every filter change, or let Back undo a filter.
- Don't give a line, a stop or a train a page that repeats what the network page already shows.
- Don't put a box for another web inside a page of TrainFyre other than its guide, give it a menu, a session or a date that does not move, or offer one that would be empty.
- Don't join with the band stops that do not follow one another, or name every stop on the map.
- Don't colour a delay as a severity, or say that there are no vehicles when they are only not known.
- Don't show a departure whose hour nobody knows, or a later day as if it were the next service.
Do:
- Do build any new colour as a token with both values, light-dark(light, dark), so the dark theme needs no component rules; text on signal blue uses --on-signal and text on warning yellow uses --on-warning.
- Do limit motion to The Functional Motion Rule, with the duration and easing tokens, and check it under prefers-reduced-motion.
- Do pair every severity with its mark and its word; blue, yellow, red are the only severity hues.
- Do keep orange to the brand flame.
- Do keep controls at 44px with a 2px #66788a border and a 3px ink focus ring (the panel link uses its panel colour).
- Do separate surfaces with borders and rules; in the light theme the page field is cool grey (#f4f6f8) and surfaces are white; in dark, paper #0c1620 and surface #122230.
- Do put line codes in Overpass 800 on a bordered plate, also on the map.
- Do let the floating line panel take the height of its content and grow with incidents or unfolded lines up to the screen edge, then scroll.
- Do highlight the whole line under the pointer (its colour with an ink casing) and keep the chosen line ringed in ink.
- Do say in rider terms what a deletion costs, and never state a consequence the system does not guarantee.
- Do keep the line editor's plate preview at the top and its save buttons at the bottom of the panel, always in view; offer "Crear y añadir otra" that keeps type and colours, and ask before discarding typed changes.
- Do mark the active tab as a solid ink block that merges with the header rule, not an underline.
- Do write a period's verdict as a headline, key figures with a label and a written change, and a sentence with its figures inside, and give every chart a list equivalent for screen readers.
- Do keep the statistics views in tabs on wide screens, kept in the address, with the keyboard of a tablist; on a phone give them as Fold sections titled as questions, each with a one-line hint visible when closed.
- Do keep the period and what is being read in the sticky Context Bar on a phone, with 44px previous and next buttons.
- Do answer first on a phone: the headline and two key figures, the rest behind "Más datos".
- Do draw chevrons as one SVG (2.5px stroke, round caps), decorative, in the same stroke across the page.
- Do give every column chart its values table and let the tooltip repeat a value, never be its only place.
- Do name in the headline what the period is compared on (affected time or incidences) and with which period.
- Do run the diagram draw-in (650ms, staggered 45ms per lane) and the mark pop (320ms after 900ms) once as the only authored brand motion; besides it, motion is only the soft loading pulse of skeletons (opacity 1.0 to 0.6, 1.2s, shown only after 200ms), the busy sweep of a waiting button, the success check of a completed action and the functional micro-interactions of The Functional Motion Rule; honour prefers-reduced-motion for all of it.
- Do say in the error what to fix and the number needed ("Escribe al menos 12 caracteres (llevas 5)"), pair the message with the 2px --error-text border and aria-invalid, and let the first invalid field take focus.
- Do say when live data is from, and keep the old data on screen with its age when a refresh fails.
- Do keep one sliding indicator in the bottom navigation, drawn as its own ink block, and keep the bar visible whenever it has focus.
- Do enter content from opacity 0 with a 4px drop and scale(.98) from the top centre, or with a plain fade where it replaces a skeleton.
- Do show progress toward a goal with the Progress Bar: the fill grows and changes to the brand blue on reaching it, while the words beside it say the same.
- Do put every irreversible deletion of a single item (the account, the photo, an alert, an incidence) on the Hold Button (hold 1.2s or press twice within 4s), with the hint under it and the cost written above it when the deletion takes more than the item; keep the typed-name dialog for deletions that take other data with it.
- Do mark a button waiting for its request with aria-busy, "Procesando…" and the 3px busy sweep in its own text colour, disabled until the request ends.
- Do confirm a completed create, save or delete with notifySuccess(), so its notice draws the signal-blue check once; keep notify() for notices where nothing was completed.
- Do put what sits in front of the page on --surface-raised, and tint a selected or hovered row on it with color-mix(in srgb, var(--ink) 10%, var(--surface-raised)).
- Do give a control nested inside another control --radius-nested (outer radius minus border and padding, never below half the outer).
- Do mark the row being edited whole, with an ink outline and the words "En edición".
- Do give an invite a title that says what is gained, one sentence and one primary action, and place it after the content it must never block.
- Do write the account type and every limit in the rider's words, and show seconds in a time field only when the saved value has them.
- Do name the day beside a time whenever it is not today, and put the primary action first in a row of header actions.
- Do keep --space-4 under a standalone checkbox in a form (form > fieldset > .check), as under a field, so it is never glued to the next label.
- Do take every line-height from the five --leading tokens, tighter as text grows.
- Do keep interface blues in one OKLCH hue family (240–256°), in light and in dark; palette.test.ts guards it.
- Do answer every press: buttons sink, other pressables take the --pressed veil of their own text colour.
- Do put the fields that answer one question in one fieldset with a legend and a hint, a short pair side by side, more space outside the group than inside.
- Do hang a mark in its own column and align everything beside it on one axis.
- Do draw close crosses and chevrons as SVG strokes centred by eye, never as font glyphs.
- Do keep list filters, view and page in the address with replace navigation, and return to the saved scroll position on Back and Forward.
- Do end every page with the footer: who makes TrainFyre, the code, the licence, the version and the data sources, never the sections again, with list links 44px high.
- Do open a line in the panel of the network, over the same map, and draw its stops as the line itself.
- Do say in words how late a vehicle is, and leave out what is not known.
- Do say what leaves a stop next inside its row, and how sure each departure is.
- Do keep the previous answer on screen, dimmed, while the next one arrives.
Full: .impeccable/design-full.md (read a section when you need its detail)
