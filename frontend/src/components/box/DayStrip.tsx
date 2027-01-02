import { shortPeriodLabel, weekdayShortLabel } from '../../model'
import { classNames } from '../../styles/classNames'
import styles from './DayStrip.module.css'

import type { DayMark, PeriodDays } from '../../model'

const DAYS_OF_A_WEEK = 7
const LEGEND = { incidences: 'Con incidencias', quiet: 'Sin incidencias', unknown: 'Sin datos' } as const

/** The days that had incidences, by their number, for whoever does not see the strip. */
function inWords(marks: readonly DayMark[]): string {
    const days = marks.filter(({ state }) => state === 'incidences').map(({ date }) => String(Number(date.slice(-2))))

    return days.length > 0 ? `Días con incidencias: ${new Intl.ListFormat('es').format(days)}` : 'Ningún día con incidencias'
}

/** One bar for each day of a period. What tells them apart is the height and the outline, and not only the color. */
export function DayStrip({ days: { marks } }: { readonly days: PeriodDays }) {
    const week = marks.length === DAYS_OF_A_WEEK
    const states = (Object.keys(LEGEND) as DayMark['state'][]).filter(state => state !== 'unknown' || marks.some(mark => mark.state === state))
    const last = marks.at(-1)

    return (
        <div>
            <div className={styles.strip} role="img" aria-label={inWords(marks)}>
                {marks.map(({ date, state }) => (
                    <span key={date} className={styles.day}>
                        <span className={classNames(styles.bar, styles[state])} />
                        {week && <span className={styles.name}>{weekdayShortLabel(date)}</span>}
                    </span>
                ))}
            </div>
            {!week && last && (
                <p className={styles.ends} aria-hidden="true">
                    <span>{shortPeriodLabel('DAY', marks[0].date)}</span>
                    <span>{shortPeriodLabel('DAY', last.date)}</span>
                </p>
            )}
            <ul className={styles.legend} aria-hidden="true">
                {states.map(state => <li key={state}><span className={classNames(styles.key, styles[state])} />{LEGEND[state]}</li>)}
            </ul>
        </div>
    )
}
