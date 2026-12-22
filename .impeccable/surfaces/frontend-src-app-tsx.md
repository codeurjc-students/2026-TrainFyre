---
version: 1
slug: "frontend-src-app-tsx"
primary_target: "frontend/src/App.tsx"
related_targets: []
---

# Surface brief: TrainFyre app (full redesign)

Scope: whole SPA (shell, home "Mi red", incidences, account, subscriptions, admin). Visitor mode: Operate.

Audience and job: ordinary riders (mostly subscribed, on a phone, standing, in a hurry) who must know in five seconds whether their lines are fine; admins who publish incidences. Real data: /api/v2 and the dev seed (3 maps, 26 lines). Nothing invented: no per-stretch incidences exist yet (alerts are emailed and statistics exist since this brief was written). Constraints: WCAG 2.2 AA, mobile first, Spanish copy kept apart for future translation, React Router, CSS Modules with CSS-variable tokens, hand-built SVG, no map or UI library.

Chosen direction: "Diagrama con carril de paneles" (Beck/Vignelli schematic diagram + Kinneir/Calvert sign panels), user-picked, round-2 sketch `.impeccable/mocks/decision/combo-rail.html`. Memorable moment: the network drawn as a diagram where your lines are thick and the rest recedes, next to a rail of sign panels that state each line's verdict. Open decisions: exact palette and type tokens (proposed Overpass + Atkinson Hyperlegible Next), the diagram layout algorithm, per-stretch highlighting (needs backend data).

## Direction contract

THESIS: The product is the network diagram plus one sign panel per line; it refuses the category default of a list of cards with coloured pills and a stock map.

OWN-WORLD: Signal-blue sign panels with white borders and a bold code plate, on white paper. Diagram strokes are thick, at 45 and 90 degrees, with circle stops. Severity is a panel colour AND a fixed mark (circle "i", triangle, double-border triangle, octagon with cross), always with text; line identity is its code. Overpass for codes and headings, Atkinson Hyperlegible Next for text. Flat, hairline-free of shadows, 44px targets.

STORY: A rider understands at a glance whether their lines are fine, sees which line is affected and until when, and acts: open the incidence or edit their alerts. Admins see the same truth and publish from it.

FIRST VIEWPORT: Desktop: top bar, then the network diagram on the left (about two thirds), a right rail of sign panels, one per subscribed line, the affected one in warning colour with its mark, hour of end and a link to the incidence. Mobile: panels first, diagram below with touch zoom and pan. Primary action: open the affected incidence.

FORM: Combination of grounded candidates 1 (Beck/Vignelli diagram) and 5 (road-sign panels), chosen by the user in re-roll round 1, safer register; seed:d4b4f35012751ed8.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
