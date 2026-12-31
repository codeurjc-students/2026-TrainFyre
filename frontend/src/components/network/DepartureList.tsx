import { departureTexts, isKnownZone, zoneNote } from '../../model'
import { classNames } from '../../styles/classNames'
import styles from './DepartureList.module.css'

import type { LineDeparture } from '../../model'

interface DepartureListProps {
    readonly departures: readonly LineDeparture[]
    /** The time zone of the map. */
    readonly timezone: string
    readonly now: number
}

/** What leaves a stop next: when, how long is left and what is known of it. */
export function DepartureList({ departures, timezone, now }: DepartureListProps) {
    const zone = isKnownZone(timezone) ? timezone : undefined
    // Said once, it does not have to be said of each one.
    const planned = departures.every(({ status }) => status === 'SCHEDULED')
    const title = `Próximas salidas${planned ? ', según el horario' : ''}${zoneNote(new Date(now), zone)}`

    return (
        <div className={styles.departures}>
            <h4>{title}</h4>
            <ol aria-label={title}>
                {departures.map(departure => {
                    const { id, plannedAt, expectedAt, status, destination } = departure
                    const { day, time, wait, note } = departureTexts(departure, now, zone)

                    return (
                        <li key={`${id}/${plannedAt}`}>
                            <time dateTime={expectedAt} className={classNames(styles.time, status === 'CANCELLED' && styles.cancelled)}>{day && <span className={styles.day}>{day} </span>}{time}</time>
                            {' '}<span className={styles.wait}>{wait}</span>
                            {!planned && <>{' '}<span className={status === 'SCHEDULED' ? styles.quiet : styles.known}>{note}</span></>}
                            {destination && <>{' '}<span className={styles.destination}>a {destination}</span></>}
                        </li>
                    )
                })}
            </ol>
        </div>
    )
}
