import { useState } from 'react'
import { useSearchParams } from 'react-router'

import { Heading } from '../components/Heading'
import { Retry } from '../components/Retry'
import { SeverityBadge } from '../components/ui/Badge'
import { Button } from '../components/ui/Button'
import { Card } from '../components/ui/Card'
import { Bar, Loading } from '../components/ui/Skeleton'
import { Breakdown } from '../components/statistics/Breakdown'
import { ColumnChart } from '../components/statistics/ColumnChart'
import { DaypartBands } from '../components/statistics/DaypartBands'
import { Evolution } from '../components/statistics/Evolution'
import { LineRanking } from '../components/statistics/LineRanking'
import { StatisticVerdict } from '../components/statistics/StatisticVerdict'
import { MIN_DATE, StatisticsControls } from '../components/statistics/StatisticsControls'
import { TabPanel, Tabs } from '../components/statistics/Tabs'
import { useMap, useMapSummaries } from '../hooks/useMapCatalog'
import { useMediaQuery } from '../hooks/useMediaQuery'
import { useLineStatistics, useStatistic, useStatisticSeries } from '../hooks/useStatistics'
import {
    causeLabels,
    dayLabels,
    formatSeconds,
    granularities,
    hourLabel,
    isClosed,
    isUuid,
    lastClosedPeriod,
    peakDaypart,
    periodLabel,
    periodStartOf,
    severityOrder,
    shiftPeriod,
} from '../model'
import shared from '../styles/shared.module.css'
import styles from './Statistics.module.css'

import type { TabItem } from '../components/statistics/Tabs'
import type { Granularity, NetworkLine, Statistic, StatisticQuery } from '../model'

/** Cómo se nombra cada tamaño de periodo en la dirección de la página. */
const PERIOD_PARAMS: Readonly<Record<Granularity, string>> = { DAY: 'dia', WEEK: 'semana', MONTH: 'mes', YEAR: 'anio' }
const DEFAULT_GRANULARITY: Granularity = 'MONTH'
const SERIES_WIDE = 12
const SERIES_NARROW = 6
/** A 320 px seis columnas quedarían por debajo de los 44 px de lado. */
const SERIES_TINY = 5
const NARROW = '(max-width: 40rem)'
const TINY = '(max-width: 22rem)'
const HOUR_AXIS_EVERY = 3
const WEEKDAY_AXIS = ['lun', 'mar', 'mié', 'jue', 'vie', 'sáb', 'dom'] as const
const ISO_DATE = /^\d{4}-\d{2}-\d{2}$/

/** Las vistas de la página: qué se muestra bajo el resumen. */
const VIEWS = { detalle: 'Cuándo y por qué', evolucion: 'Evolución', lineas: 'Líneas' } as const
type View = keyof typeof VIEWS
const DEFAULT_VIEW: View = 'detalle'

function isoToday(): string {
    const now = new Date()

    return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
}

/** Al cambiar el tamaño se queda en la misma fecha; solo si ese periodo aún no ha terminado salta al último que sí. */
function sameDateIn(granularity: Granularity, date: string, today: string): string {
    const start = periodStartOf(granularity, date)

    return isClosed(granularity, start, today) ? start : lastClosedPeriod(granularity, today)
}

function granularityOf(value: string | null): Granularity {
    return granularities.find(granularity => PERIOD_PARAMS[granularity] === value) ?? DEFAULT_GRANULARITY
}

function validDate(value: string | null): string | undefined {
    return value && ISO_DATE.test(value) && value >= MIN_DATE && !Number.isNaN(Date.parse(value)) ? value : undefined
}

function Summary({ statistic, subject, previous }: { readonly statistic: Statistic, readonly subject: string, readonly previous: Statistic | null | undefined }) {
    return (
        <section aria-labelledby="statistics-summary" className={styles.summary}>
            <h2 id="statistics-summary" className="sr-only">Resumen de {periodLabel(statistic.granularity, statistic.periodStart)}</h2>
            <StatisticVerdict subject={subject} statistic={statistic} previous={previous} />
        </section>
    )
}

function DaypartNote({ counts }: { readonly counts: readonly number[] }) {
    const peak = peakDaypart(counts)

    if (!peak) return null

    return (
        <p className={styles.daypart}>
            Empiezan sobre todo por <strong>{peak.name}</strong> ({peak.hours}): {peak.count} de {counts.reduce((sum, count) => sum + count, 0)}.
        </p>
    )
}

function Detail({ statistic, hasLine }: { readonly statistic: Statistic, readonly hasLine: boolean }) {
    const { metrics } = statistic

    return (
        <>
            <div className={styles.pair}>
                <Card as="section">
                    <h2>Cuándo empiezan</h2>
                    <h3 className={styles.chartTitle}>Por hora del día</h3>
                    <ColumnChart
                        label="Incidencias por hora de inicio"
                        columns={metrics.countByStartHour.map((value, hour) => ({
                            key: String(hour),
                            label: hourLabel(hour),
                            short: hour % HOUR_AXIS_EVERY === 0 ? String(hour) : '',
                            value,
                        }))}
                        format={String}
                    />
                    <DaypartBands counts={metrics.countByStartHour} />
                    <h3 className={styles.chartTitle}>Por día de la semana</h3>
                    <ColumnChart
                        label="Incidencias por día de la semana de inicio"
                        columns={metrics.countByWeekday.map((value, day) => ({
                            key: String(day),
                            label: Object.values(dayLabels)[day],
                            short: WEEKDAY_AXIS[day],
                            value,
                        }))}
                        format={String}
                        showValues
                    />
                    <DaypartNote counts={metrics.countByStartHour} />
                    <p className={styles.note}>Solo cuentan las incidencias con duración, en el día en que empiezan.</p>
                </Card>

                <Card as="section">
                    <h2>Gravedad y causa</h2>
                    <h3 className={styles.chartTitle}>Por gravedad</h3>
                    <Breakdown
                        label="Incidencias por gravedad"
                        empty="No hubo incidencias."
                        rows={severityOrder.map(severity => ({
                            key: severity,
                            label: <SeverityBadge severity={severity} />,
                            value: metrics.countBySeverity[severity],
                        }))}
                    />
                    <h3 className={styles.chartTitle}>Por causa</h3>
                    <Breakdown
                        label="Incidencias por causa"
                        empty="No hubo incidencias."
                        rows={Object.entries(causeLabels).map(([cause, label]) => ({
                            key: cause,
                            label,
                            value: metrics.countByCause[cause as keyof typeof causeLabels],
                        }))}
                    />
                    <p className={styles.note}>
                        {hasLine ? '' : 'En un mapa, una incidencia que afecta a varias líneas cuenta una sola vez. '}
                        La más larga: {formatSeconds(metrics.longestSeconds)}. Tiempo sumado de todas: {formatSeconds(metrics.totalSeconds)}.
                    </p>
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
}

/** Cuántos periodos caben en la evolución según el ancho de la pantalla. */
function useSeriesLength(): number {
    const narrow = useMediaQuery(NARROW)
    const tiny = useMediaQuery(TINY)

    if (tiny) return SERIES_TINY

    return narrow ? SERIES_NARROW : SERIES_WIDE
}

/** La evolución: pide sus periodos solo cuando se abre su pestaña. */
function Trend({ query, onSelect }: TrendProps) {
    const periods = useSeriesLength()
    const series = useStatisticSeries(query, periods)

    if (series.error) return <Retry error={series.error} retry={series.reload} />
    if (series.loading || !series.data) return <Skeleton />

    return <Evolution series={series.data} granularity={query.granularity} selected={query.date} onSelect={onSelect} />
}

interface RankingProps {
    readonly query: StatisticQuery
    readonly lines: readonly NetworkLine[]
    readonly onOpen: (line: NetworkLine) => void
}

/** El ranking de líneas: pide las estadísticas de todas solo cuando se abre su pestaña. */
function Ranking({ query, lines, onOpen }: RankingProps) {
    const ranking = useLineStatistics({ mapId: query.mapId, granularity: query.granularity, date: query.date })

    if (ranking.error) return <Retry error={ranking.error} retry={ranking.reload} />
    if (ranking.loading || !ranking.data) return <Skeleton />

    return <LineRanking statistics={ranking.data} lines={lines} onOpen={onOpen} />
}

type Change = (updates: Record<string, string | undefined>, replace?: boolean) => void

/** Lo que dice la dirección de la página: tamaño y día del periodo, mapa y línea, con valores por defecto sensatos. */
function useView() {
    const [params, setParams] = useSearchParams()
    const [today] = useState(isoToday)
    const viewParam = params.get('vista')
    const granularity = granularityOf(params.get('periodo'))
    const start = periodStartOf(granularity, validDate(params.get('fecha')) ?? lastClosedPeriod(granularity, today))
    const mapParam = params.get('mapa')

    const change: Change = (updates, replace = false) => {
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
    }
}

interface ContentProps {
    readonly query: StatisticQuery | undefined
    readonly subject: string
    readonly line: NetworkLine | undefined
    readonly lines: readonly NetworkLine[] | undefined
    readonly today: string
    readonly view: View
    readonly change: Change
    /** El listado de mapas: mientras carga no se sabe si hay alguno, y si falla ya lo dicen los controles. */
    readonly catalog: { readonly loading: boolean, readonly error: string }
}

/** Lo que se ve bajo los controles: la estadística del periodo y, si la hay, su evolución y el ranking de líneas. */
function Content({ query, subject, line, lines, today, view, change, catalog }: ContentProps) {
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
            change={change}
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
    readonly change: Change
}

/** La estadística del periodo con su resumen y, bajo él, la vista elegida: el detalle, la evolución o el ranking de líneas. */
function Loaded({ query, statistic, previous, subject, line, lines, view, change }: LoadedProps) {
    const showRanking = !line && Boolean(lines)
    const tabs: TabItem[] = (Object.keys(VIEWS) as View[])
        .filter(id => id !== 'lineas' || showRanking)
        .map(id => ({ id, label: VIEWS[id] }))
    const selected = tabs.some(tab => tab.id === view) ? view : DEFAULT_VIEW

    return (
        <>
            <Summary statistic={statistic} subject={subject} previous={previous} />

            <div>
                <Tabs label="Qué quieres ver" tabs={tabs} selected={selected} onSelect={id => change({ vista: id === DEFAULT_VIEW ? undefined : id }, true)} />
                <TabPanel tab={selected} className={shared.stack}>
                    {selected === 'detalle' && <Detail statistic={statistic} hasLine={Boolean(line)} />}
                    {selected === 'evolucion' && <Trend query={query} onSelect={date => change({ fecha: date })} />}
                    {selected === 'lineas' && lines && <Ranking query={query} lines={lines} onOpen={opened => change({ linea: String(opened.id) })} />}
                </TabPanel>
            </div>
        </>
    )
}

export function Statistics() {
    const { today, granularity, start, view, mapId: chosenMap, lineParam, change } = useView()
    const catalog = useMapSummaries()
    const mapId = chosenMap ?? catalog.data?.[0]?.id
    const detail = useMap(mapId)
    const lines: readonly NetworkLine[] | undefined = detail.data?.lines
    const line = lines?.find(candidate => candidate.id === lineParam)
    const query: StatisticQuery | undefined = mapId ? { mapId, lineId: line?.id, granularity, date: start } : undefined
    const subject = line ? `la línea ${line.shortName}` : (detail.data?.name ?? 'el mapa')

    return (
        <>
            <Heading title="Estadísticas">Cómo se han portado las líneas: cuántas incidencias hubo, cuándo empiezan y por qué.</Heading>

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
                period={periodLabel(granularity, start)}
                canNext={isClosed(granularity, shiftPeriod(granularity, start, 1), today)}
                onStep={steps => change({ fecha: shiftPeriod(granularity, start, steps) })}
                date={start}
                maxDate={today}
                onDate={date => change({ fecha: periodStartOf(granularity, date) }, true)}
            />

            <div className={shared.stack}>
                <Content query={query} subject={subject} line={line} lines={lines} today={today} view={view} change={change} catalog={catalog} />
            </div>
        </>
    )
}
