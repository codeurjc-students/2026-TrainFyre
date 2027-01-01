---
paths:
  - "frontend/**"
  - "DESIGN.md"
  - ".impeccable/**"
---

# Frontend

Layers in `frontend/src`: `pages` → `components` / `hooks` → `api` → `model`. `fetch` through `api/http.ts`, with no HTTP or UI library. Rules and calculations are pure functions in `model`, with their unit tests.

- Styles are CSS Modules over the tokens of `src/styles/tokens.css`. Look for an existing piece in `components/ui`, `components` and `styles/shared.module.css` before creating one.
- Map, line and stop data goes through one cache in memory (`api/mapCache.ts`), read with the hooks of `hooks/useMapCatalog.ts`, so that the same map is never asked for twice. Do not download the whole catalogue: `resolveLines` asks the API which maps have some lines (`GET /maps?lineId=`) and downloads only those.
- Prefer calculating in the browser with endpoints that exist over adding one to the server.
- Lists of incidences ask the server for one map or only the current ones (`provider`, `mapExternalId`, `current`), and filter the rest in the browser.
- `Require` only hides UI; the backend enforces authorization. Sessions live in `sessionStorage`.
- A new route is also added to the `SpaController` of the backend.
- Every change has tests (Vitest; Playwright if a flow changes) and passes lint and typecheck.
- SonarQube rejects nested template literals and duplicate CSS selectors.

## Design

Visual work goes through the `impeccable` skill. It reads `PRODUCT.md` (confirmed facts only), `DESIGN.md` with `.impeccable/design.json` (the visual system, whose rules win over any other text) and the briefs in `.impeccable/surfaces/`, which are never copied into the source or the browser.

- A new screen: `/impeccable shape <surface>`, build in code (an app screen is Operate mode), then `critique`, `audit` and `polish`.
- After a visual change, run the detector on the running dev server (`.claude/skills/impeccable/scripts/impeccable.cmd detect <dir or url>`) and bring `DESIGN.md` up to date with `/impeccable document`, asking before overwriting it.
- Do not read the definition files of the agents that the skill ships before spawning them.
- Real screenshots come from Playwright with `ignoreHTTPSErrors`, against the dev server or https://localhost.

These hold unless the author changes them:

- Orange is the flame of the brand and never marks severity. Severity is always color, fixed shape and a word. A line is identified by its code, never by color alone.
- WCAG 2.2 AA, targets of 44 px, mobile first, no horizontal scroll at 320 px, no shadows, `prefers-reduced-motion` respected, no eyebrows above headings.
- UI copy in Spanish and free of developer jargon.
- No invented data, and no several pages that repeat the same information: new data goes into the screens that exist.
