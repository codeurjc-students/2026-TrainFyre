import {
    affectedLines,
    compareResults,
    comparisonHeadline,
    formatSeconds,
    incidencesText,
    ofPeriod,
    periodLabel,
    periodPhrase,
    periodReference,
    shiftPeriod,
} from '../../model'
import { KeyFigures } from './KeyFigures'
import styles from './StatisticVerdict.module.css'

import type { PeriodResult, Statistic } from '../../model'
import type { Arrived } from './KeyFigures'

interface StatisticVerdictProps {
    /** Who the sentence is about: the name of the map or «la línea C4». */
    readonly subject: string
    readonly result: PeriodResult
    /** How the ones of the period arrived, if it could be loaded. */
    readonly arrived?: Arrived
    /** The previous period: `undefined` while it loads, `null` if it has no statistic. */
    readonly previous: PeriodResult | null | undefined
    /** On phones: two figures in view and the rest behind «Más datos»; only screen readers read the sentence. */
    readonly compact?: boolean
}

function Sentence({ subject, result }: Pick<StatisticVerdictProps, 'subject' | 'result'>) {
    const { statistic, lines } = result
    const { granularity, periodStart, metrics } = statistic
    const phrase = periodPhrase(granularity, periodStart)

    if (metrics.incidenceCount === 0 && metrics.affectedSeconds === 0) {
        return <>{phrase}, {subject} no tuvo incidencias.</>
    }

    return (
        <>
            {phrase}, {subject} sumó <strong>{incidencesText(metrics.incidenceCount)}</strong>
            {lines ? <LinesClause lines={lines} /> : <TimeClause statistic={statistic} />}.
        </>
    )
}

function LinesClause({ lines }: { readonly lines: readonly Statistic[] }) {
    const { affected, total } = affectedLines(lines)

    return affected > 0 && <>, que afectaron a <strong>{affected}</strong> de sus {total} líneas</>
}

function TimeClause({ statistic }: { readonly statistic: Statistic }) {
    const { granularity, metrics } = statistic
    const longest = granularity === 'DAY'
        ? <>; la más larga duró <strong>{formatSeconds(metrics.longestSeconds)}</strong></>
        : <>; ninguna pasó de <strong>{formatSeconds(metrics.longestSeconds)}</strong> en un día</>

    return (
        <>
            {metrics.affectedSeconds > 0 && <>, con <strong>{formatSeconds(metrics.affectedSeconds)}</strong> de servicio afectado</>}
            {metrics.longestSeconds > 0 && longest}
        </>
    )
}

function capitalized(text: string): string {
    return text.charAt(0).toUpperCase() + text.slice(1)
}

/** The headline: how it went against the previous period, or the period itself if there is nothing to compare with. */
function headline(result: PeriodResult, previous: PeriodResult | null | undefined): string {
    const { granularity, periodStart, metrics } = result.statistic

    if (metrics.incidenceCount === 0 && metrics.affectedSeconds === 0) return 'Sin incidencias'
    if (!previous) return capitalized(periodLabel(granularity, periodStart))

    const reference = periodReference(granularity, shiftPeriod(granularity, periodStart, -1))

    return `${comparisonHeadline(compareResults(result, previous), result.lines ? 'líneas afectadas' : 'tiempo afectado')} ${reference}`
}

function Notes({ result, previous }: Pick<StatisticVerdictProps, 'result' | 'previous'>) {
    const { granularity, periodStart } = result.statistic

    return (
        <>
            {previous === null && (
                <p className={styles.note}>
                    Sin estadísticas {ofPeriod(granularity, shiftPeriod(granularity, periodStart, -1))} para comparar.
                </p>
            )}
            {granularity !== 'DAY' && (
                <p className={styles.note}>Una incidencia que dura varios días se cuenta en cada uno de ellos.</p>
            )}
        </>
    )
}

/** How the period went: the headline, the key figures with their change and, further down, the sentence that tells it all. */
export function StatisticVerdict({ subject, result, arrived, previous, compact = false }: StatisticVerdictProps) {
    return (
        <div className={styles.verdict}>
            <p className={styles.headline}>{headline(result, previous)}</p>

            <KeyFigures result={result} arrived={arrived} previous={previous} compact={compact}>
                {compact && <Notes result={result} previous={previous} />}
            </KeyFigures>

            <p className={compact ? 'sr-only' : styles.sentence}>
                <Sentence subject={subject} result={result} />
            </p>

            {!compact && <Notes result={result} previous={previous} />}
        </div>
    )
}
