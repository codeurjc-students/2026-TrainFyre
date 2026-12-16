import {
    comparisonHeadline,
    formatSeconds,
    incidencesText,
    periodLabel,
    periodPhrase,
    periodReference,
    shiftPeriod,
} from '../../model'
import { KeyFigures } from './KeyFigures'
import styles from './StatisticVerdict.module.css'

import type { Statistic } from '../../model'

interface StatisticVerdictProps {
    /** De quién habla la frase: el nombre del mapa o «la línea C4». */
    readonly subject: string
    readonly statistic: Statistic
    /** El periodo anterior: `undefined` mientras carga, `null` si no tiene estadística. */
    readonly previous: Statistic | null | undefined
    /** En el móvil: dos cifras a la vista y el resto tras «Más datos»; la frase solo la leen los lectores de pantalla. */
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

/** El titular: cómo fue frente al periodo anterior, o el periodo mismo si no hay con qué comparar. */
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
                    Sin estadísticas de {periodReference(granularity, shiftPeriod(granularity, periodStart, -1))} para comparar.
                </p>
            )}
            {granularity !== 'DAY' && (
                <p className={styles.note}>Una incidencia que dura varios días se cuenta en cada uno de ellos.</p>
            )}
        </>
    )
}

/** Cómo fue el periodo: el titular, las cifras clave con su cambio y, más abajo, la frase que lo cuenta entero. */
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
