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
    periodLabel,
    periodStartOf,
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
/** Cuántas filas de gravedad y causa se ven de entrada en una pantalla estrecha. */
const NARROW_ROWS = 4
const TINY = '(max-width: 22rem)'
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

/** Lo que dice la barra fija del móvil: el mapa y, si hay, la línea. */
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
    /** Si se mira una línea, cómo volver a todo el mapa. */
    readonly onAll?: () => void
    /** La referencia que lleva la vista hasta el resumen cuando un toque lo cambia desde abajo. */
    readonly attach: (element: HTMLElement | null) => void
}

function Summary({ statistic, subject, previous, compact, onAll, attach }: SummaryProps) {
    return (
        <section ref={attach} aria-labelledby="statistics-summary" className={`${styles.summary} arrive`}>
            <h2 id="statistics-summary" className="sr-only">Resumen de {periodLabel(statistic.granularity, statistic.periodStart)}</h2>
            {onAll && <Button compact onClick={onAll}>Ver todo el mapa</Button>}
            <StatisticVerdict subject={subject} statistic={statistic} previous={previous} compact={compact} />
        </section>
    )
}

/** En pantallas anchas: dos tarjetas, cuándo empiezan y gravedad y causa, una junto a otra. */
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

/** Cuántos periodos caben en la evolución según el ancho de la pantalla. */
function useSeriesLength(): number {
    const narrow = useMediaQuery(NARROW)
    const tiny = useMediaQuery(TINY)

    if (tiny) return SERIES_TINY

    return narrow ? SERIES_NARROW : SERIES_WIDE
}

/** La evolución: pide sus periodos solo cuando se abre su pestaña. */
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

/** El ranking de líneas: pide las estadísticas de todas solo cuando se abre su pestaña. */
function Ranking({ query, lines, onOpen, bare }: RankingProps) {
    const ranking = useLineStatistics({ mapId: query.mapId, granularity: query.granularity, date: query.date })

    if (ranking.error) return <Retry error={ranking.error} retry={ranking.reload} />
    if (ranking.loading || !ranking.data) return <Skeleton />

    return <LineRanking statistics={ranking.data} lines={lines} onOpen={onOpen} bare={bare} />
}

interface ChangeOptions {
    /** Sustituye la entrada del historial en lugar de añadir otra. */
    readonly replace?: boolean
    /** Lleva la vista al resumen cuando llegue lo nuevo, si ha quedado por encima. */
    readonly reveal?: boolean
}

type Change = (updates: Record<string, string | undefined>, options?: ChangeOptions) => void

/** Lo que dice la dirección de la página: tamaño y día del periodo, mapa y línea, con valores por defecto sensatos. */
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
    /** Una pantalla estrecha: resumen corto y secciones plegables en lugar de pestañas. */
    readonly narrow: boolean
    readonly change: Change
    readonly attach: (element: HTMLElement | null) => void
    /** El listado de mapas: mientras carga no se sabe si hay alguno, y si falla ya lo dicen los controles. */
    readonly catalog: { readonly loading: boolean, readonly error: string }
}

/** Lo que se ve bajo los controles: la estadística del periodo y, si la hay, su evolución y el ranking de líneas. */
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

/** En una pantalla estrecha: la respuesta y, debajo, secciones con forma de pregunta que se despliegan. */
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
                {/* La clave hace que, al saberse si es un mapa o una línea, la sección vuelva a su estado por defecto en lugar de heredar el de antes. */}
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

/** La estadística del periodo con su resumen y, bajo él, la vista elegida: el detalle, la evolución o el ranking de líneas. */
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
