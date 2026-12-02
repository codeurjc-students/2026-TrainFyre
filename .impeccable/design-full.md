---
name: TrainFyre
description: Live status of metro, bus and rail networks as signal-blue sign panels beside a schematic line diagram, readable in five seconds on a phone.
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

## Overview

**Creative North Star: "The Signal Board"**

TrainFyre reads like transport signage, not like software. Two borrowed languages meet. Kinneir/Calvert road and rail signs supply the verdict: a bold coded plate on a coloured panel with a white border, one panel per line, stating in words how that line is doing. Beck/Vignelli schematic diagrams supply the map: thick strokes at 45 and 90 degrees, the rider's own lines drawn heavy and the rest receding. The network diagram beside a rail of sign panels is the product; everything else is quiet furniture around it.

The page is a cool grey field with white cards, white panel borders and a white diagram frame. Orange (the flame) is the brand and nothing else; it never signals severity. Severity speaks in blue, yellow and red, in a fixed mark and always with a word, so no state depends on colour alone. The voice is plain and civic: confident, dense enough to scan, never decorative.

The system rejects, and the user confirmed, three things: a generic operator portal (list of cards with coloured pills over a stock map), anything childish or toy-like, and anything that could belong to any other transit brand. It carries no eyebrows or kickers above headings.

**Key Characteristics:**
- Sign panels and a schematic diagram are the two signature objects.
- Flat: hairlines and borders instead of shadows.
- Orange is brand only; severity is blue, yellow, red plus a fixed mark plus a word.
- 44px minimum targets, 3:1 control borders, visible 3px focus ring.
- One authored brand-motion moment, plus the functional loading pulse of skeletons; both off under reduced motion.
- Mobile first: panels first, diagram below, bottom navigation.

## Colors

A cool, ink-blue palette with one hot brand accent and a strict severity scale.

### Primary
- **Signal Blue** (#004b8d): the sign colour. Primary buttons, links, informational severity, the OK panel's border, the notice border, checkbox accent, the "Fyre" half of the wordmark.
- **Signal Deep** (#003a70): primary button hover.
- **Ink** (#12263a): all text, the header's 3px rule, the secondary button border, selected states, the focus ring, the active nav tab block, the active combobox row.

### Secondary
- **Flame Orange** (#f26b21): the brand flame in the logo. Never used for severity, status, links or buttons.
- **Warning Yellow** (#ffd400): moderate severity, the skip link, text selection (inside the map search it is ink on white).

### Neutral
- **Cool Paper** (#f4f6f8): the page field. A deliberate choice recorded here: the direction contract said white paper, but the shipped ground is this cool grey so that white cards, white sign-panel borders and the white diagram frame read as objects set on it.
- **Surface White** (#ffffff): cards, inputs, diagram frame, header, panel borders.
- **Quiet Surface** (#eef1f4): disabled fields, badge default, checked line option, chosen map-search row, nav tab hover.
- **Hairline** (#d5dce4): card borders. **Strong Hairline** (#98a6b5): hover underline, scrollbar.
- **Control Border** (#66788a): form-control and picker-option borders, at least 3:1 on white.
- **Muted Slate** (#46586a): secondary text, hints, inactive nav.

### Severity (background / text)
- **Informational** (#004b8d / white), **Low** (#fff4b8 / ink, ink outline), **Moderate** (#ffd400 / ink), **High** (#c8102e / white), **Critical** (#7a0a1e / white). OK is a white panel with a blue border.

### Named Rules
**The Flame Is Brand Rule.** Orange appears only as the logo flame. Warning is yellow, danger is red, information is blue.
**The Mark And Word Rule.** Severity is panel colour, plus its fixed mark, plus its Spanish word, always all three.
**The Plate Is Never Trusted Rule.** Line colours come from the API and are never used blindly: if the pair does not reach 4.5:1, the plate is ink text on white with a 3px border in the line colour.

## Typography

**Display Font:** Overpass Variable (with Arial Narrow, system-ui)
**Body Font:** Atkinson Hyperlegible Next Variable (with system-ui)

**Character:** Overpass is the highway-sign voice, used for headings, line codes and the wordmark. Atkinson Hyperlegible Next is built for low-vision legibility and carries all running text and controls; its slashed zero is the font's deliberate glyph, kept so 0 and O never confuse in codes and times.

### Hierarchy
- **Display** (800, clamp(2rem, 4vw, 2.75rem), 1.08, -0.02em): page h1.
- **Headline** (700, 1.5625rem, 1.15): h2, panel verdicts (800 weight there).
- **Title** (700, 1.25rem): h3, disclosure summaries, line plates in panels.
- **Body** (400, 1.0625rem, 1.5): paragraphs capped at 70ch, line-height 1.6.
- **Label** (700, 0.9375rem): buttons, field labels, hints at 400. Badges use 0.8125rem 700.

### Named Rules
**The Code Is Overpass Rule.** Line codes, plates and the wordmark are always Overpass 800, never the text face.

## Layout

Single column on phones; at 1000px and up the home page is a two-column grid, diagram on the left (fluid) and a 26rem rail of sign panels on the right, the diagram sticky and capped to the viewport height. On phones panels come first and the diagram below. The header container is 1240px max with 24px gutters (16px on phones). The incidence filters put map and lines in a full-width block above the results. The map search list sits in the flow under the field on phones and drops over the content at 720px and up. Spacing is a 4px-based scale (4, 8, 12, 16, 24, 32, 48, 64). Minimum target 44px (2.75rem). At 720px and below the main navigation becomes a fixed bottom bar with 56px tabs, a 3px ink top rule and the same solid ink block on the current tab; under 420px the header sheds its avatar and shrinks the logo.

## Elevation & Depth

Flat. No box-shadow exists in the stylesheets. Depth is made with borders and layering: 2px hairline on cards, a 3px ink rule under the header and around the diagram frame, and a 4px white border plus a 2px coloured outer outline on sign panels (the critical panel uses a 4px double outline). Form controls use a stronger 2px 3:1 border.

### Named Rules
**The Flat Rule.** Never add a shadow. Separate with a border, a rule or a surface change.

## Shapes

Rounded-rectangle geometry from a road sign: 14px on panels, cards and the diagram frame; 10px on controls, buttons, notices and plates in panels; 8px on small line plates; full pill only on badges. Severity marks are the fixed vocabulary of shape: circle with i (informational), empty triangle (low), filled triangle (moderate), triangle within a triangle (high, a double border), octagon with cross (critical), circle with check for OK. Diagram strokes are 14px for the rider's lines and 6px for the rest, on a 34px casing, with square butt caps.

## Components

### Sign panel (LinePanel)
The signature component. A grid of line plate, verdict (severity word, route, end time) and severity mark, with a full-width action link beneath that stretches to cover the whole panel. Tones: OK (white, blue border), informational (blue), low (pale yellow, ink outline), moderate (yellow), high (red), critical (dark red, double outline). A compact variant drops the link row and tightens padding for lists.

### Line plate
A bold Overpass 800 code in a 3px white-bordered block (8px radius in pickers, 10px in panels, 24px minimum height), coloured by the line's status. In pickers and chosen-line tags the plate takes the line's API colours only if they reach 4.5:1; otherwise it is ink on white with a 3px border in the line colour.

### Severity badge
Pill with a 2px border, 13px bold text, filled in the severity colours; low keeps an ink border for contrast.

### Buttons
44px high, 10px radius, 2px border, 700 weight. Primary is signal blue with white text, darker on hover (120ms). Secondary is white with an ink border. Danger is white with a red border and text, pale red on hover. A compact variant is 40px.

### Card
White, 2px hairline border, 14px radius, 24px padding; flush, narrow (38rem) and danger (red border and heading) variants.

### Notice
Pale blue (#e9f1fa) with a 2px signal border; the error variant is pale red with a red border. Used outside cards only. Inside a card a message is a note: muted slate, small text, no box (for example the account alert form's "Horas de tu zona horaria (zone). La franja no puede cruzar la medianoche." under the time fields).
**The Note Is Not A Box Rule.** A notice inside a card is a note, not a box.

### Field and line picker
Label above (15px, 700), hint in muted slate, control 44px with a 2px 3:1 border and 10px radius. The line picker groups lines by map; each option is a bordered 44px chip with its line plate, and the checked option gets an ink border, quiet fill and bold text.

### Map search (combobox)
A text field with a results list under it. A chevron (3px ink stroke) sits at the right of the field and rotates when the list is open. The list opens on click, on typing or on ArrowDown, never on focus; focusing selects the text, and selected text is ink on white, not yellow. The list is a 2px ink-bordered box with 44px rows separated by hairlines: the active row is solid ink with white text, the chosen row is quiet surface with a check and a screen-reader "(elegido)". At most 8 results show, with "Sigue escribiendo para acotar (n más)" beneath; empty and "Cargando más mapas…" states are muted lines. Escape cancels; leaving the field confirms an exact or unique match. On phones the list is in the flow; from 720px it drops over the content.
**The Combobox Rule.** A search field is a combobox with a visible chevron, never a bare text box.

### Line choice
Lines of a map as bordered checkbox chips (2px 3:1 border, 10px radius, 44px high) holding the line plate and the route name; a checked chip gets an ink border and quiet fill. A "Marcar todas las líneas / Quitar todas las líneas" button sits above when there is more than one line. Chosen lines show as tags: quiet fill, 2px ink outline, plate and route, and a 44px-wide × button separated by a 2px ink rule. In the incidence filters no marked line means all lines, several can be marked, and the results card states which network is filtering.

### Disclosure
A details summary in Overpass 18px 700 with a 44px target and a chevron that rotates 180 degrees when open.

### Administration (maps and lines)
Operate screens under Administración, with a two-tab submenu (Usuarios, Mapas) in the same solid ink block as the main tabs. The map list is a combobox plus a paged table; the map page is a facts card (definition list, Editar datos, Borrar mapa), a lines table (plate, name with its external id, type, an empty Logo column hidden at 720px and below) with a text filter, and a reserved "Imagen y logos" block that is only a rule and a muted line saying images are coming. Forms are guided: country and time zone are native autocomplete fields (the browser's zone is suggested and the chosen country's zones come first), the origin (provider and identifier) is read-only on edit behind "Cambiar origen (avanzado)" with a muted warning, and line colours are a hex field plus a 44px native picker plus eight preset swatches (44px, Overpass "Aa" on the colour pair, the chosen one with a 3px ink outline); the plate preview and the contrast note update live, and the note informs, never blocks.

The line editor is a panel beside the table at 1000px and up (sticky, scrolling inside itself, the title, the plate preview and the save row pinned, the open line's row marked with a 4px ink bar) and a full-screen modal dialog below it (role dialog, focus trapped, Escape closes). Closing a panel with typed changes asks "¿Descartar los cambios?".

Deletion uses a confirmation dialog: alertdialog, white panel with a 3px ink border and a flat tinted backdrop, focus on Cancelar (or on the typed field when a name is required), Tab trapped, Escape cancels, the danger button is disabled until the name matches. **The Typed Name Rule.** Deleting something that takes other data with it asks for its name; a single line only asks to confirm.

### Network diagram
Hand-built SVG in a white frame with a 3px ink border. Lines are lanes at 45 and 90 degrees that never cross, with a plate at each end and an incident mark on affected lanes; the rider's lines are heavy and lead, the rest are thin. It has no stops: the API provides none. Affected lines lead the order.

### Header and navigation
White header with a 3px ink bottom rule, the wordmark in Overpass 800 (blue "Fyre" half beside the flame logo), text tabs and the account at the right. The current tab is a solid ink block with white text that merges with the 3px ink rule; hover is a quiet-surface block. The focus ring is drawn inside the tab (offset -6px, white on the current tab). At 720px and below the tabs move to a fixed bottom bar using the same solid block.

## Do's and Don'ts

### Do:
- **Do** pair every severity with its mark and its word; blue, yellow, red are the only severity hues.
- **Do** keep orange to the brand flame.
- **Do** keep controls at 44px with a 2px #66788a border and a 3px ink focus ring (the panel link uses its panel colour).
- **Do** separate surfaces with borders and rules; the page field is cool grey (#f4f6f8) and surfaces are white.
- **Do** put line codes in Overpass 800 on a bordered plate, and run API line colours through the 4.5:1 guarantee.
- **Do** mark the current tab as a solid ink block that merges with the header rule.
- **Do** write messages inside cards as muted small notes; keep the bordered notice for outside cards.
- **Do** run the diagram draw-in (650ms, staggered 45ms per lane) and the mark pop (320ms after 900ms) once as the only brand motion; the one other motion is the soft loading pulse of skeletons (opacity 1.0 to 0.6 over 1.2s, ease-in-out), shown only after 200ms; honour prefers-reduced-motion for both.
- **Do** load each part of a screen on its own and give it a skeleton with the shape of its final content (flat tinted grey, final radii, no shadow); never claim a state that is not known yet: the diagram draws in neutral grey until the incidences arrive.
- **Do** say in rider terms what a deletion costs, and never state a consequence the system does not guarantee.
- **Do** keep the line editor's plate preview at the top and its save buttons at the bottom of the panel, always in view; offer "Crear y añadir otra" that keeps type and colours, and ask before discarding typed changes.

### Don't:
- **Don't** put a bordered box or a card inside a card, not even for a placeholder: use a rule.
- **Don't** use shadows.
- **Don't** use orange, or colour alone, for status.
- **Don't** put an eyebrow, kicker or small label above a heading.
- **Don't** make a generic operator portal: no list of cards with coloured pills over a stock map.
- **Don't** make anything childish or toy-like: no mascots, bubbly radii beyond 14px, or playful motion.
- **Don't** draw crossing lanes or invent stops in the diagram.
- **Don't** use the text face for line codes or headings.
- **Don't** use a bare text box for choosing from a list; use the combobox with its chevron.
- **Don't** underline the current tab.
