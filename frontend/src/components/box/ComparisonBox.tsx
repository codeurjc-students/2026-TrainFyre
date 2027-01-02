import { useLinePunctuality, useLineStatistics } from '../../hooks/useStatistics'
import { rankByReliability, rankLines, routeName, statisticsAddress, WHOLE_PERCENT } from '../../model'
import { LinePlate } from '../LineChoice'
import { Meter, PeriodLine } from './BoxData'
import { BoxFrame, BoxLoading } from './BoxFrame'
import { Failed } from './BoxPeriod'
import styles from './BoxData.module.css'

import type { NetworkLine, Punctuality, Statistic } from '../../model'
import type { PeriodSubject } from './BoxPeriod'

/** The most lines that fit in the box. */
const SHOWN_LINES = 5

interface Ranking {
    readonly title: string
    /** Who the figures come from. */
    readonly note: string
    readonly rows: readonly { readonly lineId: number | null, readonly value: number, readonly percent: number }[]
    /** The lines that are left out because they do not have a score. */
    readonly unknown: number
}

/** The lines from the worst: by their score or, if none has one, by their incidences. */
function rankingOf(punctuality: readonly Punctuality[], statistics: readonly Statistic[]): Ranking {
    const scored = rankByReliability(punctuality)

    if (scored.length > 0) {
        return {
            title: 'Las líneas menos fiables',
            note: 'Medido por TrainFyre',
            rows: scored.map(({ lineId, figures: { reliability } }) => ({ lineId, value: reliability, percent: reliability })),
            unknown: punctuality.length - scored.length,
        }
    }

    const ranked = rankLines(statistics, 'incidences').filter(({ metrics }) => metrics.incidenceCount > 0)
    const most = ranked[0]?.metrics.incidenceCount ?? 1

    return {
        title: 'Las líneas con más incidencias',
        note: 'Datos de TrainFyre',
        rows: ranked.map(({ lineId, metrics: { incidenceCount } }) => ({ lineId, value: incidenceCount, percent: (incidenceCount / most) * WHOLE_PERCENT })),
        unknown: 0,
    }
}

function RankedLine({ line, value, percent }: { readonly line: NetworkLine, readonly value: number, readonly percent: number }) {
    return (
        <li className={styles.line}>
            <LinePlate line={line} />
            <span className={styles.route}>{routeName(line.longName)}</span>
            <strong>{value}</strong>
            <Meter percent={percent} />
        </li>
    )
}

/** The lines of a map that did worst in a period. */
export function ComparisonBox({ map, query: { mapId, granularity, date } }: PeriodSubject) {
    const query = { mapId, granularity, date }
    const punctuality = useLinePunctuality(query)
    const statistics = useLineStatistics(query)
    const failed = [punctuality, statistics].find(({ error }) => error)

    if (failed) return <Failed map={map} error={failed.error} retry={failed.reload} />
    if (!punctuality.data || !statistics.data) return <BoxLoading map={map} />

    const { title, note, rows, unknown } = rankingOf(punctuality.data, statistics.data)
    const byId = new Map(map.lines.map(line => [line.id, line]))
    const known = rows.flatMap(({ lineId, ...row }) => {
        const line = byId.get(lineId ?? -1)

        return line ? [{ line, ...row }] : []
    })

    return (
        <BoxFrame map={map} note={note} to={statisticsAddress(query, 'lineas')} link={`Ver las ${map.lines.length} líneas`}>
            <PeriodLine query={query} />
            {known.length === 0 ? <p>Ninguna línea tuvo incidencias en este periodo.</p> : (
                <>
                    <h2 className={styles.verdict}>{title}</h2>
                    <ol className={styles.ranking} aria-label={title}>
                        {known.slice(0, SHOWN_LINES).map(row => <RankedLine key={row.line.id} {...row} />)}
                    </ol>
                </>
            )}
            {unknown > 0 && <p className={styles.note}>{unknown === 1 ? 'De otra línea no se sabe bastante para darle nota.' : `De otras ${unknown} líneas no se sabe bastante para darles nota.`}</p>}
        </BoxFrame>
    )
}
