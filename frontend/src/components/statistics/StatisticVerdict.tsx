import {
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

import type { Statistic } from '../../model'

interface StatisticVerdictProps {
    /** Who the sentence is about: the name of the map or «la línea C4». */
    readonly subject: string
    readonly statistic: Statistic
    /** The previous period: `undefined` while it loads, `null` if it has no statistic. */
    readonly previous: Statistic | null | undefined
    /** On phones: two figures in view and the rest behind «Más datos»; only screen readers read the sentence. */
    readonly compact?: boolean
}

function Sentence({ subject, statistic }: Pick<StatisticVerdictProps, 'subject' | 'statistic'>) {
    const { granularity, periodStart, metrics } = statistic
    const phrase = periodPhrase(granularity, periodStart)

    if (metrics.incidenceCount === 0 && metrics.affectedSeconds === 0) {
        return <>{phrase}, {subject} no tuvo incidencias.</>
    }

    const longest = granularity === 'DAY'
        ? <>; la más larga duró <strong>{formatSeconds(metrics.longestSeconds)}</strong></>
        : <>; ninguna pasó de <strong>{formatSeconds(metrics.longestSeconds)}</strong> en un día</>

    return (
        <>
            {phrase}, {subject} sumó <strong>{incidencesText(metrics.incidenceCount)}</strong>
            {metrics.affectedSeconds > 0 && <>, con <strong>{formatSeconds(metrics.affectedSeconds)}</strong> de servicio afectado</>}
            {metrics.longestSeconds > 0 && longest}.
        </>
    )
}

function capitalized(text: string): string {
    return text.charAt(0).toUpperCase() + text.slice(1)
}

/** The headline: how it went against the previous period, or the period itself if there is nothing to compare with. */
function headline(statistic: Statistic, previous: Statistic | null | undefined): string {
    const { granularity, periodStart, metrics } = statistic

    if (metrics.incidenceCount === 0 && metrics.affectedSeconds === 0) return 'Sin incidencias'
    if (!previous) return capitalized(periodLabel(granularity, periodStart))

    const reference = periodReference(granularity, shiftPeriod(granularity, periodStart, -1))

    return `${comparisonHeadline(metrics, previous.metrics)} ${reference}`
}

function Notes({ statistic, previous }: Pick<StatisticVerdictProps, 'statistic' | 'previous'>) {
    const { granularity, periodStart } = statistic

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
export function StatisticVerdict({ subject, statistic, previous, compact = false }: StatisticVerdictProps) {
    return (
        <div className={styles.verdict}>
            <p className={styles.headline}>{headline(statistic, previous)}</p>

            <KeyFigures statistic={statistic} previous={previous} compact={compact}>
                {compact && <Notes statistic={statistic} previous={previous} />}
            </KeyFigures>

            <p className={compact ? 'sr-only' : styles.sentence}>
                <Sentence subject={subject} statistic={statistic} />
            </p>

            {!compact && <Notes statistic={statistic} previous={previous} />}
        </div>
    )
}
