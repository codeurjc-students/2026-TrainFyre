---
version: 1
slug: "frontend-src-pages-statistics-tsx"
primary_target: "frontend/src/pages/Statistics.tsx"
related_targets: []
---

---
version: 1
slug: "frontend-src-pages-statistics-tsx"
primary_target: "frontend/src/pages/Statistics.tsx"
related_targets: []
---

# Surface brief: statistics page

Scope: new route `/estadisticas` inside the established Signal Board world. Visitor mode: Operate. Public, no sign-in; linked from the header after "Incidencias".

Audience and job: a rider (usually without an account, often on a phone) who wants to know how a map or one line has behaved over a period and when and why it fails; an operator who wants to see which lines concentrate the trouble. Real data: `GET /api/v2/statistics` (one map or line, one period) and `GET /api/v2/statistics/lines` (every line of a map, one period). Nothing invented: no score, no cross-map comparison, no export; periods are only available once closed.

Task and states: pick a map, optionally one line, a granularity (day, week, month, year) and a period; read the verdict; step back and forward; compare with the previous period; see the evolution of recent periods; see which lines have most trouble. States: loading skeleton after 200 ms, no statistics for the period, error with retry, gaps in the series.

## Direction contract

THESIS: One plain sentence says how the period went, and a few drawn marks prove it; the page refuses a dashboard of tile cards, lone hero numbers and sparklines; key figures are allowed only as a labelled row with their change in words.

OWN-WORLD: The existing Signal Board: flat bordered surfaces, Overpass for figures, headings and codes, Atkinson for text, `--signal` blue for data marks, severity always as panel colour plus fixed mark plus Spanish word, lines always as code plates, orange never. Bars are solid flat strips on a hairline baseline with their value written at the end, never decoration; every chart has a table equivalent for screen readers.

STORY: The visitor chooses what to look at, reads "N incidencias, X h afectadas, la más larga Y" in the first screen, learns whether it had more or less affected time (or more or fewer incidences) than the period before, sees when (hour and weekday) and why (severity, cause) it happens, steps through time, and opens the worst lines.

FIRST VIEWPORT: Heading "Estadísticas"; a control strip (map combobox, line select, a four-way granularity switch, previous / period / next, and a date jump, folded into a disclosure on narrow screens); below it a headline (less or more affected time, or fewer or more incidences, than the previous period, or the same), a bordered row of four key figures with their change in words, the verdict sentence with its figures in bold Overpass, and a muted note about multi-day incidences. Under that, the views sit in tabs (when and why, evolution, lines). On wide screens the hour chart sits beside the severity and cause rows below the verdict; on a phone everything stacks. Primary action: change the period.

FORM: Extension of the established Signal Board world; the composition was derived from the confirmed brief and no concept roll was run. The author accepted it in his own words: "Me parecen bien tus propuestas. También acepto el brief." The first thing to understand, as confirmed: "Cómo ha ido esta línea o mapa". seed: none (pinned) — the author asked for "una página nueva para poder ver las estadísticas" in the existing app, so the established Signal Board world stands, and accepted the composition with "Me parecen bien tus propuestas. También acepto el brief."

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
