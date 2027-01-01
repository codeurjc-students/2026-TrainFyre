import { useMemo, useState } from 'react'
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
import { Arrivals, ArrivalTimes, PunctualitySection } from '../components/statistics/PunctualityDetail'
import { LineRanking } from '../components/statistics/LineRanking'
import { Reliability } from '../components/statistics/Reliability'
import { StatisticVerdict } from '../components/statistics/StatisticVerdict'
import { StatisticsControls } from '../components/statistics/StatisticsControls'
import { TabPanel, Tabs } from '../components/statistics/Tabs'
import { useLast } from '../hooks/useLast'
import { useMap, useMapSummaries } from '../hooks/useMapCatalog'
import { useMediaQuery } from '../hooks/useMediaQuery'
import { useReveal } from '../hooks/useReveal'
import { usePeriodResult, usePunctuality, usePunctualitySeries, useStatisticRange, useStatisticSeries } from '../hooks/useStatistics'
import {
    commonType,
    granularities,
    granularityLabels,
    isClosed,
    isScored,
    isUuid,
    latenessOf,
    latestPeriod,
    whenSummary,
    whySummary,
    ofPeriod,
    periodEndOf,
    periodLabel,
    periodStartOf,
    shiftPeriod,
} from '../model'
import { classNames } from '../styles/classNames'
import shared from '../styles/shared.module.css'
import styles from './Statistics.module.css'

import type { ReactNode } from 'react'

import type { EvolutionMetric, EvolutionPoint } from '../components/statistics/Evolution'
import type { PunctualitySectionProps } from '../components/statistics/PunctualityDetail'
import type { TabItem } from '../components/statistics/Tabs'
import type { SeriesPoint } from '../hooks/useStatistics'
import type { Granularity, LineType, NetworkLine, PeriodResult, Punctuality, StatisticQuery, StatisticRange } from '../model'

/** How each period size is named in the address of the page. */
const PERIOD_PARAMS: Readonly<Record<Granularity, string>> = { DAY: 'dia', WEEK: 'semana', MONTH: 'mes', YEAR: 'anio' }
const DEFAULT_GRANULARITY: Granularity = 'DAY'
const SERIES_WIDE = 12
const SERIES_NARROW = 6
/** At 320 px six columns would be under 44 px wide. */
const SERIES_TINY = 5
const NARROW = '(max-width: 40rem)'
/** How many rows of severity and cause are seen at first on a narrow screen. */
const NARROW_ROWS = 4
const TINY = '(max-width: 22rem)'
const ISO_DATE = /^\d{4}-\d{2}-\d{2}$/
/** An address with an earlier date is not taken into account. */
const MIN_DATE = '2000-01-01'

/** The views of the page: what is shown under the summary. */
const VIEWS = { detalle: 'Cuándo y por qué', fiabilidad: 'Fiabilidad', evolucion: 'Evolución', lineas: 'Líneas' } as const
type View = keyof typeof VIEWS
const DEFAULT_VIEW: View = 'detalle'

function isoToday(): string {
    const now = new Date()

    return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
}

/** The period on screen, among the days that the map has statistics of. */
interface Period {
    readonly range: StatisticRange
    readonly start: string
    /** The one that is shown when the address has no date. */
    readonly latest: string
}

function periodOf(granularity: Granularity, date: string | undefined, range: StatisticRange, today: string): Period {
    const latest = latestPeriod(granularity, range, today)

    return { range, latest, start: date ? periodStartOf(granularity, date) : latest }
}

/** What is asked to the server, once the map, the period and, if the address has one, the line are known. */
function queryOf(mapId: string | undefined, line: NetworkLine | undefined, granularity: Granularity, period: Period | undefined): StatisticQuery | undefined {
    return mapId && period ? { mapId, lineId: line?.id, granularity, date: period.start } : undefined
}

/** How the map, or its line, is called in the sentences and in the sticky bar of phones. */
function namesOf(mapName: string | undefined, line: NetworkLine | undefined) {
    if (!mapName) return { subject: 'el mapa', context: 'Cargando…' }

    return line
        ? { subject: `la línea ${line.shortName}`, context: `${mapName} · ${line.shortName}` }
        : { subject: mapName, context: mapName }
}

function granularityOf(value: string | null): Granularity {
    return granularities.find(granularity => PERIOD_PARAMS[granularity] === value) ?? DEFAULT_GRANULARITY
}

function validDate(value: string | null): string | undefined {
    return value && ISO_DATE.test(value) && value >= MIN_DATE && !Number.isNaN(Date.parse(value)) ? value : undefined
}

interface SummaryProps {
    readonly result: PeriodResult
    readonly punctuality: Punctuality | undefined
    readonly type: LineType
    readonly subject: string
    readonly previous: PeriodResult | null | undefined
    readonly compact: boolean
    /** If a line is being looked at, how to go back to the whole map. */
    readonly onAll?: () => void
    /** The reference that brings the view to the summary when a tap changes it from below. */
    readonly attach: (element: HTMLElement | null) => void
}

function Summary({ result, punctuality, type, subject, previous, compact, onAll, attach }: SummaryProps) {
    const { granularity, periodStart } = result.statistic

    return (
        // With each period it is a new one, which arrives and comes into view if it has to.
        <section key={periodStart} ref={attach} aria-labelledby="statistics-summary" className={`${styles.summary} arrive`}>
            <h2 id="statistics-summary" className="sr-only">Resumen {ofPeriod(granularity, periodStart)}</h2>
            {onAll && <Button compact onClick={onAll}>Ver todo el mapa</Button>}
            <StatisticVerdict subject={subject} result={result} arrived={punctuality && { figures: punctuality.whole, type }} previous={previous} compact={compact} />
        </section>
    )
}

/** On wide screens: two cards, when they start and severity and cause, side by side. */
function Detail({ result: { statistic, lines } }: { readonly result: PeriodResult }) {
    return (
        <div className={styles.pair}>
            <Card as="section">
                <h2>Cuándo empiezan</h2>
                <When statistic={statistic} />
            </Card>

            <Card as="section">
                <h2>Gravedad y causa</h2>
                <Why metrics={statistic.metrics} hasLine={!lines} />
            </Card>
        </div>
    )
}

/** On wide screens: where the score comes from and, below, how they arrive and at what times, side by side. */
function ReliabilityDetail({ punctuality, type, name }: PunctualitySectionProps) {
    const { whole } = punctuality

    return (
        <>
            {isScored(whole) && (
                <Card as="section">
                    <h2>Por qué tiene un {whole.reliability}</h2>
                    <Reliability figures={whole} period={punctuality} type={type} name={name} />
                </Card>
            )}
            <div className={styles.pair}>
                <Card as="section">
                    <h2>Cómo llegan</h2>
                    <Arrivals figures={whole} type={type} />
                </Card>

                <Card as="section">
                    <h2>A qué horas</h2>
                    <ArrivalTimes punctuality={punctuality} type={type} />
                </Card>
            </div>
        </>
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
    readonly period: Period
    /** Goes to the last day with statistics; nothing if it is the one on screen. */
    readonly onLastDay?: () => void
}

/** Why the period has no statistics and, if it is in progress, when they will be there. */
function emptyReason(granularity: Granularity, { start, range }: Period): string {
    if (isClosed(granularity, start, range.lastDay)) {
        return 'Este periodo no tiene estadísticas. Puede que el sistema aún no estuviera recogiendo datos.'
    }

    const ready = `el ${periodLabel('DAY', shiftPeriod(granularity, start, 1))}`

    return start === periodStartOf(granularity, range.firstDay)
        ? `Las primeras estadísticas por ${granularityLabels[granularity].toLowerCase()} estarán ${ready}.`
        : `Este periodo aún no ha terminado: sus estadísticas estarán ${ready}.`
}

function Empty({ granularity, period, onLastDay }: EmptyProps) {
    return (
        <Card as="section">
            <h2>Sin estadísticas</h2>
            <p>{emptyReason(granularity, period)}</p>
            {onLastDay && <Button onClick={onLastDay}>Ver el último día</Button>}
        </Card>
    )
}

function NoStatistics() {
    return (
        <Card as="section">
            <h2>Sin estadísticas</h2>
            <p>Este mapa aún no tiene estadísticas: las primeras se calculan cuando termina su primer día.</p>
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
    /** Whether its score and its punctuality can also be seen: only if it is known how some arrived. */
    readonly measured: boolean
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

/** What does not change when going from one period to another: meanwhile, what is on screen stays. */
function scopeOf({ mapId, lineId, granularity }: StatisticQuery): string {
    return [mapId, lineId, granularity].join('/')
}

/** What is measured by how they arrive. */
const ARRIVAL_METRICS = ['reliability', 'punctuality', 'lateness'] as const
type ArrivalMetric = typeof ARRIVAL_METRICS[number]

/** What can be seen in the evolution: the affected time only of a line, because a whole map is almost always affected. */
function metricsOf(query: StatisticQuery, measured: boolean): EvolutionMetric[] {
    return [
        'incidences',
        ...(query.lineId === undefined ? [] : ['affected'] as const),
        ...(measured ? ARRIVAL_METRICS : []),
    ]
}

function incidencePoint({ start, statistic }: SeriesPoint, metric: EvolutionMetric): EvolutionPoint {
    if (!statistic) return { start, value: null }

    return { start, value: metric === 'affected' ? statistic.metrics.affectedSeconds : statistic.metrics.incidenceCount }
}

function arrivalPoint({ periodStart, whole }: Punctuality, metric: ArrivalMetric): EvolutionPoint {
    const values: Record<ArrivalMetric, number | null> = {
        reliability: whole.reliability,
        punctuality: whole.onTimePercentage,
        lateness: latenessOf(whole),
    }

    return { start: periodStart, value: values[metric] }
}

/** The evolution: it requests its periods only when its tab is opened, and the punctuality only when it is chosen. */
function Trend({ query, measured, onSelect, bare }: TrendProps) {
    const [chosen, setChosen] = useState<EvolutionMetric>('incidences')
    const metrics = metricsOf(query, measured)
    const metric = metrics.find(candidate => candidate === chosen) ?? 'incidences'
    const byArrival = ARRIVAL_METRICS.find(candidate => candidate === metric)
    const periods = useSeriesLength()
    const key = `${scopeOf(query)}/${periods}`
    const incidences = useStatisticSeries(byArrival ? undefined : query, periods)
    const arrivals = usePunctualitySeries(byArrival ? query : undefined, periods)
    const statistics = useLast(key, byArrival ? undefined : incidences.data)
    const punctuality = useLast(key, byArrival ? arrivals.data : undefined)
    const { error, reload } = byArrival ? arrivals : incidences
    const points = byArrival
        ? punctuality?.map(period => arrivalPoint(period, byArrival))
        : statistics?.map(point => incidencePoint(point, metric))

    return (
        <Evolution
            points={error ? undefined : points}
            instead={error ? <Retry error={error} retry={reload} bare /> : <Skeleton />}
            granularity={query.granularity}
            metrics={metrics}
            metric={metric}
            onMetric={setChosen}
            selected={query.date}
            onSelect={onSelect}
            bare={bare}
        />
    )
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
        date: validDate(params.get('fecha')),
        view: (Object.keys(VIEWS) as View[]).find(candidate => candidate === viewParam) ?? DEFAULT_VIEW,
        mapId: mapParam && isUuid(mapParam) ? mapParam : undefined,
        lineParam: Number(params.get('linea')),
        change,
        attach: reveal.attach,
    }
}

interface ContentProps extends Omit<AnswerProps, 'query' | 'period'> {
    readonly query: StatisticQuery | undefined
    readonly period: Period | undefined
    /** The list of maps: while it loads it is not known whether there is any, and if it fails the controls already say it. */
    readonly catalog: { readonly data?: readonly unknown[], readonly loading: boolean, readonly error: string }
    /** The days with statistics of the map: without them there is no period to show. */
    readonly days: { readonly missing: boolean, readonly error: string, readonly reload: () => void }
}

/** What is seen under the controls: the answer or why there is none. */
function Content({ query, period, catalog, days, ...answer }: ContentProps) {
    if (catalog.error) return null
    if (!catalog.loading && !catalog.data?.length) return <NoMaps />
    if (days.missing) return <NoStatistics />
    if (days.error) return <Retry error={days.error} retry={days.reload} />
    if (!query || !period) return <Skeleton />

    return <Answer query={query} period={period} {...answer} />
}

interface AnswerProps {
    readonly query: StatisticQuery
    readonly period: Period
    readonly subject: string
    readonly line: NetworkLine | undefined
    readonly lines: readonly NetworkLine[] | undefined
    readonly view: View
    /** A narrow screen: short summary and folding sections instead of tabs. */
    readonly narrow: boolean
    readonly change: Change
    readonly attach: (element: HTMLElement | null) => void
}

/** The statistic of the period and, if there is one, its evolution and the line ranking. */
function Answer({ query, period, subject, line, lines, view, narrow, change, attach }: AnswerProps) {
    const current = usePeriodResult(query)
    const { data: before, loading: comparing } = usePeriodResult({ ...query, date: shiftPeriod(query.granularity, query.date, -1) })
    const { data: punctuality, loading: measuring, error: unmeasured, reload: measure } = usePunctuality(query)
    const previous = comparing ? undefined : before
    // Together, so that a period is never compared with the previous one of another.
    const answer = useMemo(
        () => (measuring ? undefined : current.data && { result: current.data, previous, punctuality }),
        [current.data, previous, punctuality, measuring],
    )
    const shown = useLast(scopeOf(query), answer)

    if (current.error) return <Retry error={current.error} retry={current.reload} />
    if (!shown && (current.loading || measuring)) return <Skeleton />

    if (!shown) {
        const onTheLastDay = query.granularity === 'DAY' && period.start === period.latest

        return (
            <Empty
                granularity={query.granularity}
                period={period}
                onLastDay={onTheLastDay ? undefined : () => change({ periodo: undefined, fecha: undefined })}
            />
        )
    }

    return (
        <div className={classNames(shared.stack, styles.answer)} aria-busy={current.loading || measuring}>
            <Loaded
                query={{ ...query, date: shown.result.statistic.periodStart }}
                result={shown.result}
                previous={shown.previous}
                punctuality={shown.punctuality}
                instead={unmeasured && <Retry error={unmeasured} retry={measure} bare={narrow} />}
                type={commonType(line ? [line] : lines ?? [])}
                subject={subject}
                line={line}
                lines={lines}
                view={view}
                narrow={narrow}
                change={change}
                attach={attach}
            />
        </div>
    )
}

interface LoadedProps {
    readonly query: StatisticQuery
    readonly result: PeriodResult
    readonly previous: PeriodResult | null | undefined
    /** How the ones of the period arrived; nothing if it could not be loaded, and then `instead` says it. */
    readonly punctuality: Punctuality | undefined
    readonly instead: ReactNode
    /** What runs on the map or the line. */
    readonly type: LineType
    readonly subject: string
    readonly line: NetworkLine | undefined
    readonly lines: readonly NetworkLine[] | undefined
    readonly view: View
    readonly narrow: boolean
    readonly change: Change
    readonly attach: (element: HTMLElement | null) => void
}

/** Whether it is known how any arrived: there are networks whose vehicles nobody publishes, and of them nothing is said. */
function isMeasured(punctuality: Punctuality | undefined): punctuality is Punctuality {
    return punctuality !== undefined && punctuality.whole.known > 0
}

/** What the stamp of the score has around: the line or, if none is chosen, the map. */
function stampName(subject: string, line: NetworkLine | undefined): string {
    return line ? `Línea ${line.shortName}` : subject
}

/** On a narrow screen: the answer and, below, sections shaped as questions that unfold. */
function Sections({ query, result, previous, punctuality, instead, type, subject, line, lines, change, attach }: Omit<LoadedProps, 'view' | 'narrow'>) {
    const { statistic } = result
    const { metrics } = statistic
    const ranked = line ? undefined : result.lines
    const measured = isMeasured(punctuality)
    const isMap = Boolean(ranked && lines)

    return (
        <>
            <Summary result={result} punctuality={punctuality} type={type} subject={subject} previous={previous} compact onAll={line ? () => change({ linea: undefined }) : undefined} attach={attach} />

            <div>
                {ranked && lines && (
                    <Fold title="¿Qué líneas fallan más?" hint="Ordenadas por tiempo afectado" defaultOpen>
                        <LineRanking statistics={ranked} lines={lines} punctuality={measured ? query : undefined} onOpen={opened => change({ linea: String(opened.id) }, { reveal: true })} bare />
                    </Fold>
                )}
                {/* The keys make each section go back to its default state, instead of inheriting the previous one, once it is known whether it is a map or a line. */}
                {(measured || instead) && (
                    <Fold key={isMap ? 'map-arrivals' : 'line-arrivals'} title="¿Es fiable?" hint="De dónde sale su nota y a qué horas falla" defaultOpen={!isMap}>
                        {measured ? <PunctualitySection punctuality={punctuality} type={type} name={stampName(subject, line)} /> : instead}
                    </Fold>
                )}
                <Fold key={isMap ? 'map' : `line-${measured}`} title="¿Cuándo empiezan?" hint={whenSummary(metrics)} defaultOpen={!isMap && !measured}>
                    <When statistic={statistic} />
                </Fold>
                <Fold title="¿Por qué ocurren?" hint={whySummary(metrics)}>
                    <Why metrics={metrics} hasLine={Boolean(line)} limit={NARROW_ROWS} />
                </Fold>
                <Fold title="¿Cómo ha ido hasta ahora?" hint="Los últimos periodos">
                    <Trend query={query} measured={measured} onSelect={date => change({ fecha: date }, { reveal: true })} bare />
                </Fold>
            </div>
        </>
    )
}

/** The statistic of the period with its summary and, under it, the chosen view: the detail, the evolution or the line ranking. */
function Loaded({ view, narrow, ...content }: LoadedProps) {
    const { query, result, previous, punctuality, instead, type, subject, line, lines, change, attach } = content
    const measured = isMeasured(punctuality)
    const tabs: TabItem[] = (Object.keys(VIEWS) as View[])
        .filter(id => id !== 'lineas' || (result.lines && lines))
        .filter(id => id !== 'fiabilidad' || measured || instead)
        .map(id => ({ id, label: VIEWS[id] }))
    const selected = tabs.some(tab => tab.id === view) ? view : DEFAULT_VIEW

    if (narrow) return <Sections {...content} />

    return (
        <>
            <Summary result={result} punctuality={punctuality} type={type} subject={subject} previous={previous} compact={false} onAll={line ? () => change({ linea: undefined }) : undefined} attach={attach} />

            <div>
                <Tabs label="Qué quieres ver" tabs={tabs} selected={selected} onSelect={id => change({ vista: id === DEFAULT_VIEW ? undefined : id }, { replace: true })} />
                <TabPanel tab={selected} className={shared.stack}>
                    {selected === 'detalle' && <Detail result={result} />}
                    {selected === 'fiabilidad' && (measured ? <ReliabilityDetail punctuality={punctuality} type={type} name={stampName(subject, line)} /> : instead)}
                    {selected === 'evolucion' && <Trend query={query} measured={measured} onSelect={date => change({ fecha: date }, { reveal: true })} />}
                    {selected === 'lineas' && result.lines && lines && <LineRanking statistics={result.lines} lines={lines} punctuality={measured ? query : undefined} onOpen={opened => change({ linea: String(opened.id) }, { reveal: true })} />}
                </TabPanel>
            </div>
        </>
    )
}

/** What the controls of the time say and do; while the days with statistics are not known only the size can be chosen. */
function timingOf(granularity: Granularity, period: Period | undefined, today: string, loading: boolean, change: Change) {
    if (!period) {
        return { period: loading ? 'Cargando…' : 'Sin estadísticas', onGranularity: (size: Granularity) => change({ periodo: PERIOD_PARAMS[size] }) }
    }

    const { range, start, latest } = period
    const before = shiftPeriod(granularity, start, -1)
    const after = shiftPeriod(granularity, start, 1)
    /** Without a date in the address, the page always opens on the most recent period. */
    const goTo = (size: Granularity, to: string, options?: ChangeOptions) => {
        change({ periodo: PERIOD_PARAMS[size], fecha: to === latestPeriod(size, range, today) ? undefined : to }, options)
    }

    return {
        period: periodLabel(granularity, start),
        date: start,
        minDate: range.firstDay,
        maxDate: range.lastDay,
        onPrevious: periodEndOf(granularity, before) >= range.firstDay ? () => goTo(granularity, before) : undefined,
        onNext: isClosed(granularity, after, range.lastDay) ? () => goTo(granularity, after) : undefined,
        onDate: (day: string) => goTo(granularity, periodStartOf(granularity, day), { replace: true }),
        /** From the most recent period one goes to the most recent of the new size; from an older one, to its end. */
        onGranularity: (size: Granularity) => {
            goTo(size, latestPeriod(size, range, start === latest ? today : periodEndOf(granularity, start)))
        },
    }
}

export function Statistics() {
    const { today, granularity, date, view, mapId: chosenMap, lineParam, change, attach } = useView()
    const catalog = useMapSummaries()
    const mapId = chosenMap ?? catalog.data?.[0]?.id
    const detail = useMap(mapId)
    const lines: readonly NetworkLine[] | undefined = detail.data?.lines
    const line = lines?.find(candidate => candidate.id === lineParam)
    const days = useStatisticRange(mapId)
    const period = days.data && periodOf(granularity, date, days.data, today)
    // Until it is known which line the address asks for, the figures of the whole map would be the wrong ones.
    const waiting = Boolean(lineParam) && detail.loading
    const query = waiting ? undefined : queryOf(mapId, line, granularity, period)
    const { subject, context } = namesOf(detail.data?.name, line)
    const narrow = useMediaQuery(NARROW)
    const timing = timingOf(granularity, period, today, days.loading, change)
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
            stepper={!narrow}
            {...timing}
        />
    )

    return (
        <>
            <Heading title="Estadísticas">{narrow ? undefined : 'Cómo se han portado las líneas: cuántas incidencias hubo, cuándo empiezan y por qué.'}</Heading>

            {narrow ? (
                <ContextBar subject={context} period={timing.period} onPrevious={timing.onPrevious} onNext={timing.onNext}>
                    {controls}
                </ContextBar>
            ) : controls}

            <div className={shared.stack}>
                <Content query={query} subject={subject} line={line} lines={lines} period={period} view={view} narrow={narrow} change={change} attach={attach} catalog={catalog} days={days} />
            </div>
        </>
    )
}
