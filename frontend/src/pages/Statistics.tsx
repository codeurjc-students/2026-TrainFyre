import { useState } from 'react'
import { useSearchParams } from 'react-router'

import { Heading } from '../components/Heading'
import { Retry } from '../components/Retry'
import { Button } from '../components/ui/Button'
import { Card } from '../components/ui/Card'
import { Bar, Loading } from '../components/ui/Skeleton'
import { ContextBar } from '../components/statistics/ContextBar'
import { When, Why } from '../components/statistics/DetailSections'
import { Evolution } from '../components/statistics/Evolution'
import { Fold } from '../components/statistics/Fold'
import { LineRanking } from '../components/statistics/LineRanking'
import { StatisticVerdict } from '../components/statistics/StatisticVerdict'
import { MIN_DATE, StatisticsControls } from '../components/statistics/StatisticsControls'
import { TabPanel, Tabs } from '../components/statistics/Tabs'
import { useMap, useMapSummaries } from '../hooks/useMapCatalog'
import { useMediaQuery } from '../hooks/useMediaQuery'
import { useReveal } from '../hooks/useReveal'
import { useLineStatistics, useStatistic, useStatisticSeries } from '../hooks/useStatistics'
import {
    granularities,
    isClosed,
    isUuid,
    lastClosedPeriod,
    whenSummary,
    whySummary,
    ofPeriod,
    periodLabel,
    periodStartOf,
    shiftPeriod,
} from '../model'
import shared from '../styles/shared.module.css'
import styles from './Statistics.module.css'

import type { TabItem } from '../components/statistics/Tabs'
import type { Granularity, NetworkLine, Statistic, StatisticQuery } from '../model'

/** How each period size is named in the address of the page. */
const PERIOD_PARAMS: Readonly<Record<Granularity, string>> = { DAY: 'dia', WEEK: 'semana', MONTH: 'mes', YEAR: 'anio' }
const DEFAULT_GRANULARITY: Granularity = 'MONTH'
const SERIES_WIDE = 12
const SERIES_NARROW = 6
/** At 320 px six columns would be under 44 px wide. */
const SERIES_TINY = 5
const NARROW = '(max-width: 40rem)'
/** How many rows of severity and cause are seen at first on a narrow screen. */
const NARROW_ROWS = 4
const TINY = '(max-width: 22rem)'
const ISO_DATE = /^\d{4}-\d{2}-\d{2}$/

/** The views of the page: what is shown under the summary. */
const VIEWS = { detalle: 'Cuándo y por qué', evolucion: 'Evolución', lineas: 'Líneas' } as const
type View = keyof typeof VIEWS
const DEFAULT_VIEW: View = 'detalle'

function isoToday(): string {
    const now = new Date()

    return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
}

/** When the size changes it stays on the same date; only if that period is not over yet does it jump to the last one that is. */
function sameDateIn(granularity: Granularity, date: string, today: string): string {
    const start = periodStartOf(granularity, date)

    return isClosed(granularity, start, today) ? start : lastClosedPeriod(granularity, today)
}

/** What the sticky bar of phones says: the map and, if any, the line. */
function contextSubject(mapName: string | undefined, line: NetworkLine | undefined): string {
    if (!mapName) return 'Cargando…'

    return line ? `${mapName} · ${line.shortName}` : mapName
}

function granularityOf(value: string | null): Granularity {
    return granularities.find(granularity => PERIOD_PARAMS[granularity] === value) ?? DEFAULT_GRANULARITY
}

function validDate(value: string | null): string | undefined {
    return value && ISO_DATE.test(value) && value >= MIN_DATE && !Number.isNaN(Date.parse(value)) ? value : undefined
}

interface SummaryProps {
    readonly statistic: Statistic
    readonly subject: string
    readonly previous: Statistic | null | undefined
    readonly compact: boolean
    /** If a line is being looked at, how to go back to the whole map. */
    readonly onAll?: () => void
    /** The reference that brings the view to the summary when a tap changes it from below. */
    readonly attach: (element: HTMLElement | null) => void
}

function Summary({ statistic, subject, previous, compact, onAll, attach }: SummaryProps) {
    return (
        <section ref={attach} aria-labelledby="statistics-summary" className={`${styles.summary} arrive`}>
            <h2 id="statistics-summary" className="sr-only">Resumen {ofPeriod(statistic.granularity, statistic.periodStart)}</h2>
            {onAll && <Button compact onClick={onAll}>Ver todo el mapa</Button>}
            <StatisticVerdict subject={subject} statistic={statistic} previous={previous} compact={compact} />
        </section>
    )
}

/** On wide screens: two cards, when they start and severity and cause, side by side. */
function Detail({ statistic, hasLine }: { readonly statistic: Statistic, readonly hasLine: boolean }) {
    const { metrics } = statistic

    return (
        <div className={styles.pair}>
            <Card as="section">
                <h2>Cuándo empiezan</h2>
                <When metrics={metrics} />
            </Card>

            <Card as="section">
                <h2>Gravedad y causa</h2>
                <Why metrics={metrics} hasLine={hasLine} />
            </Card>
        </div>
    )
}

function Skeleton() {
    return (
        <Loading label="Cargando las estadísticas…">
            <Bar height="2.5rem" width="min(100%, 40rem)" />
            <Bar height="14rem" />
        </Loading>
    )
}

interface EmptyProps {
    readonly granularity: Granularity
    readonly start: string
    readonly today: string
    readonly onLast: () => void
}

function Empty({ granularity, start, today, onLast }: EmptyProps) {
    const open = !isClosed(granularity, start, today)

    return (
        <Card as="section">
            <h2>Sin estadísticas</h2>
            <p>
                {open
                    ? 'Este periodo aún no ha terminado: sus estadísticas se calculan cuando acaba.'
                    : 'Este periodo no tiene estadísticas. Puede que el sistema aún no estuviera recogiendo datos.'}
            </p>
            {open && <Button onClick={onLast}>Ver el último periodo terminado</Button>}
        </Card>
    )
}

function NoMaps() {
    return (
        <Card as="section">
            <h2>Todavía no hay mapas</h2>
            <p>Cuando se publique un mapa, aquí verás sus estadísticas.</p>
        </Card>
    )
}

interface TrendProps {
    readonly query: StatisticQuery
    readonly onSelect: (date: string) => void
    readonly bare?: boolean
}

/** How many periods fit in the evolution depending on the width of the screen. */
function useSeriesLength(): number {
    const narrow = useMediaQuery(NARROW)
    const tiny = useMediaQuery(TINY)

    if (tiny) return SERIES_TINY

    return narrow ? SERIES_NARROW : SERIES_WIDE
}

/** The evolution: it requests its periods only when its tab is opened. */
function Trend({ query, onSelect, bare }: TrendProps) {
    const periods = useSeriesLength()
    const series = useStatisticSeries(query, periods)

    if (series.error) return <Retry error={series.error} retry={series.reload} />
    if (series.loading || !series.data) return <Skeleton />

    return <Evolution series={series.data} granularity={query.granularity} selected={query.date} onSelect={onSelect} bare={bare} />
}

interface RankingProps {
    readonly query: StatisticQuery
    readonly lines: readonly NetworkLine[]
    readonly onOpen: (line: NetworkLine) => void
    readonly bare?: boolean
}

/** The line ranking: it requests the statistics of all of them only when its tab is opened. */
function Ranking({ query, lines, onOpen, bare }: RankingProps) {
    const ranking = useLineStatistics({ mapId: query.mapId, granularity: query.granularity, date: query.date })

    if (ranking.error) return <Retry error={ranking.error} retry={ranking.reload} />
    if (ranking.loading || !ranking.data) return <Skeleton />

    return <LineRanking statistics={ranking.data} lines={lines} onOpen={onOpen} bare={bare} />
}

interface ChangeOptions {
    /** Replaces the history entry instead of adding another one. */
    readonly replace?: boolean
    /** Brings the view to the summary when the new data arrives, if it is above. */
    readonly reveal?: boolean
}

type Change = (updates: Record<string, string | undefined>, options?: ChangeOptions) => void

/** What the address of the page says: size and day of the period, map and line, with sensible default values. */
function useView() {
    const [params, setParams] = useSearchParams()
    const [today] = useState(isoToday)
    const viewParam = params.get('vista')
    const granularity = granularityOf(params.get('periodo'))
    const start = periodStartOf(granularity, validDate(params.get('fecha')) ?? lastClosedPeriod(granularity, today))
    const mapParam = params.get('mapa')

    const reveal = useReveal()

    const change: Change = (updates, { replace = false, reveal: wantsReveal = false } = {}) => {
        if (wantsReveal) reveal.request()

        const next = new URLSearchParams(params)

        for (const [key, value] of Object.entries(updates)) {
            if (value === undefined) next.delete(key)
            else next.set(key, value)
        }

        setParams(next, { replace })
    }

    return {
        today,
        granularity,
        start,
        view: (Object.keys(VIEWS) as View[]).find(candidate => candidate === viewParam) ?? DEFAULT_VIEW,
        mapId: mapParam && isUuid(mapParam) ? mapParam : undefined,
        lineParam: Number(params.get('linea')),
        change,
        attach: reveal.attach,
    }
}

interface ContentProps {
    readonly query: StatisticQuery | undefined
    readonly subject: string
    readonly line: NetworkLine | undefined
    readonly lines: readonly NetworkLine[] | undefined
    readonly today: string
    readonly view: View
    /** A narrow screen: short summary and folding sections instead of tabs. */
    readonly narrow: boolean
    readonly change: Change
    readonly attach: (element: HTMLElement | null) => void
    /** The list of maps: while it loads it is not known whether there is any, and if it fails the controls already say it. */
    readonly catalog: { readonly loading: boolean, readonly error: string }
}

/** What is seen under the controls: the statistic of the period and, if there is one, its evolution and the line ranking. */
function Content({ query, subject, line, lines, today, view, narrow, change, attach, catalog }: ContentProps) {
    const current = useStatistic(query)
    const previous = useStatistic(query && { ...query, date: shiftPeriod(query.granularity, query.date, -1) })

    if (!query && !catalog.loading) return catalog.error ? null : <NoMaps />
    if (current.error) return <Retry error={current.error} retry={current.reload} />
    if (!query || current.loading) return <Skeleton />

    if (!current.data) {
        return (
            <Empty
                granularity={query.granularity}
                start={query.date}
                today={today}
                onLast={() => change({ fecha: lastClosedPeriod(query.granularity, today) })}
            />
        )
    }

    return (
        <Loaded
            query={query}
            statistic={current.data}
            previous={previous.loading ? undefined : previous.data}
            subject={subject}
            line={line}
            lines={lines}
            view={view}
            narrow={narrow}
            change={change}
            attach={attach}
        />
    )
}

interface LoadedProps {
    readonly query: StatisticQuery
    readonly statistic: Statistic
    readonly previous: Statistic | null | undefined
    readonly subject: string
    readonly line: NetworkLine | undefined
    readonly lines: readonly NetworkLine[] | undefined
    readonly view: View
    readonly narrow: boolean
    readonly change: Change
    readonly attach: (element: HTMLElement | null) => void
}

/** On a narrow screen: the answer and, below, sections shaped as questions that unfold. */
function Sections({ query, statistic, previous, subject, line, lines, change, attach }: Omit<LoadedProps, 'view' | 'narrow'>) {
    const { metrics } = statistic
    const showRanking = !line && Boolean(lines)

    return (
        <>
            <Summary statistic={statistic} subject={subject} previous={previous} compact onAll={line ? () => change({ linea: undefined }) : undefined} attach={attach} />

            <div>
                {showRanking && lines && (
                    <Fold title="¿Qué líneas fallan más?" hint="Ordenadas por tiempo afectado" defaultOpen>
                        <Ranking query={query} lines={lines} onOpen={opened => change({ linea: String(opened.id) }, { reveal: true })} bare />
                    </Fold>
                )}
                {/* The key makes the section go back to its default state, instead of inheriting the previous one, once it is known whether it is a map or a line. */}
                <Fold key={showRanking ? 'map' : 'line'} title="¿Cuándo empiezan?" hint={whenSummary(metrics)} defaultOpen={!showRanking}>
                    <When metrics={metrics} />
                </Fold>
                <Fold title="¿Por qué ocurren?" hint={whySummary(metrics)}>
                    <Why metrics={metrics} hasLine={Boolean(line)} limit={NARROW_ROWS} />
                </Fold>
                <Fold title="¿Cómo ha ido hasta ahora?" hint="Los últimos periodos">
                    <Trend query={query} onSelect={date => change({ fecha: date }, { reveal: true })} bare />
                </Fold>
            </div>
        </>
    )
}

/** The statistic of the period with its summary and, under it, the chosen view: the detail, the evolution or the line ranking. */
function Loaded({ query, statistic, previous, subject, line, lines, view, narrow, change, attach }: LoadedProps) {
    const showRanking = !line && Boolean(lines)
    const tabs: TabItem[] = (Object.keys(VIEWS) as View[])
        .filter(id => id !== 'lineas' || showRanking)
        .map(id => ({ id, label: VIEWS[id] }))
    const selected = tabs.some(tab => tab.id === view) ? view : DEFAULT_VIEW

    if (narrow) return <Sections query={query} statistic={statistic} previous={previous} subject={subject} line={line} lines={lines} change={change} attach={attach} />

    return (
        <>
            <Summary statistic={statistic} subject={subject} previous={previous} compact={false} onAll={line ? () => change({ linea: undefined }) : undefined} attach={attach} />

            <div>
                <Tabs label="Qué quieres ver" tabs={tabs} selected={selected} onSelect={id => change({ vista: id === DEFAULT_VIEW ? undefined : id }, { replace: true })} />
                <TabPanel tab={selected} className={shared.stack}>
                    {selected === 'detalle' && <Detail statistic={statistic} hasLine={Boolean(line)} />}
                    {selected === 'evolucion' && <Trend query={query} onSelect={date => change({ fecha: date }, { reveal: true })} />}
                    {selected === 'lineas' && lines && <Ranking query={query} lines={lines} onOpen={opened => change({ linea: String(opened.id) }, { reveal: true })} />}
                </TabPanel>
            </div>
        </>
    )
}

export function Statistics() {
    const { today, granularity, start, view, mapId: chosenMap, lineParam, change, attach } = useView()
    const catalog = useMapSummaries()
    const mapId = chosenMap ?? catalog.data?.[0]?.id
    const detail = useMap(mapId)
    const lines: readonly NetworkLine[] | undefined = detail.data?.lines
    const line = lines?.find(candidate => candidate.id === lineParam)
    const query: StatisticQuery | undefined = mapId ? { mapId, lineId: line?.id, granularity, date: start } : undefined
    const subject = line ? `la línea ${line.shortName}` : (detail.data?.name ?? 'el mapa')
    const narrow = useMediaQuery(NARROW)
    const period = periodLabel(granularity, start)
    const canNext = isClosed(granularity, shiftPeriod(granularity, start, 1), today)
    const onStep = (steps: -1 | 1) => change({ fecha: shiftPeriod(granularity, start, steps) })
    const controls = (
        <StatisticsControls
            catalog={catalog}
            mapId={mapId}
            onMap={id => change({ mapa: id, linea: undefined })}
            lines={lines}
            linesResource={detail}
            lineId={line?.id}
            onLine={id => change({ linea: id === undefined ? undefined : String(id) })}
            granularity={granularity}
            onGranularity={value => change({ periodo: PERIOD_PARAMS[value], fecha: sameDateIn(value, start, today) })}
            period={period}
            canNext={canNext}
            onStep={onStep}
            stepper={!narrow}
            date={start}
            maxDate={today}
            onDate={date => change({ fecha: periodStartOf(granularity, date) }, { replace: true })}
        />
    )

    return (
        <>
            <Heading title="Estadísticas">{narrow ? undefined : 'Cómo se han portado las líneas: cuántas incidencias hubo, cuándo empiezan y por qué.'}</Heading>

            {narrow ? (
                <ContextBar subject={contextSubject(detail.data?.name, line)} period={period} canNext={canNext} onStep={onStep}>
                    {controls}
                </ContextBar>
            ) : controls}

            <div className={shared.stack}>
                <Content query={query} subject={subject} line={line} lines={lines} today={today} view={view} narrow={narrow} change={change} attach={attach} catalog={catalog} />
            </div>
        </>
    )
}
