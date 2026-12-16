import {
    compareMetrics,
    describeChange,
    formatSeconds,
    incidencesText,
    periodPhrase,
    periodReference,
    shiftPeriod,
} from '../../model'
import styles from './StatisticVerdict.module.css'

import type { Statistic } from '../../model'

interface StatisticVerdictProps {
    /** De quién habla la frase: el nombre del mapa o «la línea C4». */
    readonly subject: string
    readonly statistic: Statistic
    /** El periodo anterior: `undefined` mientras carga, `null` si no tiene estadística. */
    readonly previous: Statistic | null | undefined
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

/** «Frente a la semana…», «Frente a marzo de 2026» y «Frente al 14 de diciembre…»: la preposición se junta con «el». */
function against(reference: string): string {
    return reference.startsWith('el ') ? `al ${reference.slice(3)}` : `a ${reference}`
}

function comparison(statistic: Statistic, previous: Statistic): string {
    const { granularity, periodStart } = statistic
    const reference = periodReference(granularity, shiftPeriod(granularity, periodStart, -1))
    const change = compareMetrics(statistic.metrics, previous.metrics)

    if (change.incidences === 0 && change.affectedSeconds === 0) return `Igual que ${reference}.`

    const incidences = change.incidences === 0 ? 'las mismas incidencias' : describeChange(change.incidences, incidencesText)
    const time = change.affectedSeconds === 0 ? 'el mismo tiempo' : describeChange(change.affectedSeconds, formatSeconds)

    return `Frente ${against(reference)}: ${incidences} y ${time} de servicio afectado.`
}

/** La frase que dice cómo fue el periodo, con las cifras dentro, y lo que cambió respecto al anterior. */
export function StatisticVerdict({ subject, statistic, previous }: StatisticVerdictProps) {
    const { granularity, periodStart } = statistic

    return (
        <div className={styles.verdict}>
            <p className={styles.sentence}>
                <Sentence subject={subject} statistic={statistic} />
            </p>

            {previous === null && (
                <p className={styles.comparison}>
                    Sin estadísticas de {periodReference(granularity, shiftPeriod(granularity, periodStart, -1))} para comparar.
                </p>
            )}
            {previous && <p className={styles.comparison}>{comparison(statistic, previous)}</p>}

            {granularity !== 'DAY' && (
                <p className={styles.note}>Una incidencia que dura varios días se cuenta en cada uno de ellos.</p>
            )}
        </div>
    )
}
