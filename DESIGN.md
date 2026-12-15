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
typography:
  display:
    fontFamily: "Overpass Variable, Arial Narrow, system-ui, sans-serif"
    fontSize: "clamp(2rem, 4vw, 2.75rem)"
    fontWeight: 800
    lineHeight: 1.08
    letterSpacing: "-0.02em"
  headline:
    fontFamily: "Overpass Variable, Arial Narrow, system-ui, sans-serif"
    fontSize: "1.5625rem"
    fontWeight: 700
    lineHeight: 1.15
    letterSpacing: "-0.01em"
  title:
    fontFamily: "Overpass Variable, Arial Narrow, system-ui, sans-serif"
    fontSize: "1.25rem"
    fontWeight: 700
    lineHeight: 1.2
  body:
    fontFamily: "Atkinson Hyperlegible Next Variable, system-ui, sans-serif"
    fontSize: "1.0625rem"
    fontWeight: 400
    lineHeight: 1.5
  label:
    fontFamily: "Atkinson Hyperlegible Next Variable, system-ui, sans-serif"
    fontSize: "0.9375rem"
    fontWeight: 700
    lineHeight: 1.2
rounded:
  control: "10px"
  panel: "14px"
  plate: "8px"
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
    textColor: "{colors.sev-high}"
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
    backgroundColor: "#e9f1fa"
    textColor: "{colors.ink}"
    rounded: "{rounded.control}"
    padding: "12px 16px"
  nav-tab-active:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.surface}"
    padding: "0 16px"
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
---

# Design System: TrainFyre

<!-- impeccable:design-map -->
Name: TrainFyre
Colors: primary: signal #004b8d; secondary: flame #f26b21; tertiary: sev-high #c8102e; neutral: ink #12263a; primary: signal-deep #003a70; secondary: warning #ffd400; tertiary: sev-critical #7a0a1e (+1 more in the sidecar)
Fonts: Overpass Variable (display, headline, title); Atkinson Hyperlegible Next Variable (body, label)
Spacing: 1 4px, 2 8px, 3 12px, 4 16px, 5 24px, 6 32px, 7 48px, 8 64px, target 44px
Radius: control 10px, panel 14px, plate 8px, pill 999px
North Star: "The Signal Board"
Rules:
- The Flame Is Brand Rule. Orange appears only as the logo flame.
- The Mark And Word Rule. Severity is panel colour, plus its fixed mark, plus its Spanish word, always all three.
- The Code Is Overpass Rule. Line codes, plates and the wordmark are always Overpass 800, never the text face.
- The Flat Rule. Never add a shadow.
- The Plate Is Never Trusted Rule. API line colours must reach 4.5:1 or the plate turns ink on white with a 3px line-colour border.
- The Note Is Not A Box Rule. A notice inside a card is a muted small note; the bordered notice is for outside cards.
- The Combobox Rule. A search field is a combobox with a visible chevron; the list opens on click, typing or ArrowDown, not on focus.
- The Map Is The Ground Rule. On wide screens with real geometry the map is the whole page and the panels float over it as flat bordered surfaces; it is never a framed box among cards. On a phone it folds under the headline, before the panels, and is not downloaded until opened.
- The Muted Context Rule. Where a map's line colours do not tell lines apart (fewer than four distinct colours, as in EMT), lines that carry no news are one muted tone (#6f869d), thin and without casing; colour, casing, halo and plate go only to the rider's lines, the affected ones and the chosen one. When nothing stands out, nothing recedes.
- The Crowd Rule. With more than twelve affected lines and none of the rider's, affected lines keep their halo but draw thinner, so a big incident does not turn the map into a lattice.
- The Code On The Map Rule. A line on the map is named by its code plate, never by colour alone; plates that would overlap or fall under a floating panel are dropped by priority (chosen, the rider's, most severe) and a hint says that zooming shows more.
- The One Incident One Panel Rule. An incident that touches many lines is one sign panel with the plates of its lines, not one panel per line; the rider's own lines keep a panel each. Notices that share title (without the provider's own "Afectadas N líneas" tail, which the plates replace), severity and end are the same incident even when the provider sends one per line; inside a severity block the incidents touching more lines come first.
- The Quiet Rows Rule. Lines with no incident are thin-bordered one-row entries, never sign panels; the whole row leads to the map. Past thirty they fold behind "Ver las N líneas" and a search by code, and the chosen line is always shown.
- The Plate Is Not An Alert Rule. A line colour that is a vivid red or yellow would read as severity, so its plate is ink on white with an ink border, and so is a lime near yellow or a flat grey that would look switched off; the line itself keeps its colour on the map.
- The Map Hint Leaves Rule. The zoom hint goes away once the rider zooms the map by hand; automatic framing does not count.
- The Marks Are Named Rule. The head card carries a one-row legend naming only the severity marks present now.
- The Skips Come First Rule. The keyboard skip links (to the map, to the quiet lines) are the first things in the page, before the refresh button and the map chooser.
- The Own Ground Rule. The base map is served by the product itself (PMTiles under /basemap), has no text labels and no fonts, and nothing in the page asks a third party for anything. Its attribution to OpenStreetMap and Protomaps is always visible.
- The Severity Blocks Rule. Incident panels are listed in blocks by severity, each titled with its word and count ("Moderada (17)"); the most severe block is open and the others fold, and a block opens by itself when a line chosen on the map is inside it.
- The Compact Single Line Rule. An incident that touches one line (the usual case of real alerts) is a compact sign panel: the line plate on the left, the title in at most three lines, and one row with "Ver incidencia" and "Ver en el mapa"; it takes about half the height of the long panel.
- The Phone Opens The Map Rule. Below 1000px the folded map is the first block after the headline, its summary reads as a control and carries the count of affected lines, and "Ver en el mapa" on any panel unfolds it and scrolls to it.
- The Typed Name Rule. Deleting something that takes other data with it (a map with its lines) asks for its name to be typed; a single line only asks to confirm.
Don't:
- Don't use shadows.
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
Do:
- Do pair every severity with its mark and its word; blue, yellow, red are the only severity hues.
- Do keep orange to the brand flame.
- Do keep controls at 44px with a 2px #66788a border and a 3px ink focus ring (the panel link uses its panel colour).
- Do separate surfaces with borders and rules; the page field is cool grey (#f4f6f8) and surfaces are white.
- Do put line codes in Overpass 800 on a bordered plate, also on the map.
- Do let the floating line panel take the height of its content and grow with incidents or unfolded lines up to the screen edge, then scroll.
- Do highlight the whole line under the pointer (its colour with an ink casing) and keep the chosen line ringed in ink.
- Do say in rider terms what a deletion costs, and never state a consequence the system does not guarantee.
- Do keep the line editor's plate preview at the top and its save buttons at the bottom of the panel, always in view; offer "Crear y añadir otra" that keeps type and colours, and ask before discarding typed changes.
- Do mark the active tab as a solid ink block that merges with the header rule, not an underline.
- Do run the diagram draw-in (650ms, staggered 45ms per lane) and the mark pop (320ms after 900ms) once as the only brand motion; the one other motion is the soft loading pulse of skeletons (opacity 1.0 to 0.6, 1.2s), shown only after 200ms; honour prefers-reduced-motion for both.
Full: .impeccable/design-full.md (read a section when you need its detail)
