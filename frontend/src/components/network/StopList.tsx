import { Link } from 'react-router'

import { delayLabel, lineAddress, routeName, trainLabel } from '../../model'
import { classNames } from '../../styles/classNames'
import { LinePlate } from '../LineChoice'
import { DepartureList } from './DepartureList'
import styles from './StopList.module.css'
import { VehicleIcon } from './VehicleIcon'

import type { CSSProperties } from 'react'
import type { LineDeparture, LineStop, LineType, NetworkLine, Train, TransportMap } from '../../model'

/** The lines that a stop names before it is chosen: in some stops of buses there are nineteen. */
const NAMED_TRANSFERS = 3

/** The transfers of a stop at a glance, as part of its button. */
function TransferSummary({ lines }: { readonly lines: readonly NetworkLine[] }) {
    const more = lines.length - NAMED_TRANSFERS

    return (
        <>
            <span className="sr-only">. Transbordo con </span>
            {lines.slice(0, NAMED_TRANSFERS).map(line => <span className={styles.plate} key={line.id}><LinePlate line={line} />{' '}</span>)}
            {more > 0 && <span className={styles.more}><span aria-hidden="true">+{more}</span><span className="sr-only">y {more} más</span></span>}
        </>
    )
}

/** The vehicles of a stop in words, as part of its button: how late each one is and what it does. */
function TrainTexts({ trains, now }: { readonly trains: readonly Train[], readonly now: number }) {
    return trains.map(train => {
        const delay = delayLabel(train.delaySeconds)

        return (
            <span key={train.id} className={styles.train}>
                <span className="sr-only">. </span>
                {delay && <><b>{delay}</b>{' · '}</>}
                {trainLabel(train, now)}
            </span>
        )
    })
}

/** The vehicles drawn on the line: over the stop where they are, or before the one they go to. */
function TrainMarks({ trains, type }: { readonly trains: readonly Train[], readonly type: LineType }) {
    return trains.map(({ id, status }, index) => {
        const inFront = trains.slice(0, index).filter(other => (other.status === 'STOPPED') === (status === 'STOPPED')).length
        const style: CSSProperties = { ['--in-front' as string]: inFront }

        return <span key={id} className={classNames(styles.mark, status === 'STOPPED' && styles.stopped)} style={style}><VehicleIcon type={type} /></span>
    })
}

const NO_DEPARTURES: readonly LineDeparture[] = []

interface StopRowProps {
    readonly map: TransportMap
    readonly stop: LineStop
    readonly trains: readonly Train[]
    /** What leaves it next, once it is chosen. */
    readonly departures: readonly LineDeparture[]
    readonly type: LineType
    readonly now: number
    readonly end: boolean
    readonly chosen: boolean
    readonly onStop: (stopId: string) => void
}

/** A stop: the whole row is its button and, once chosen, it says what leaves next and each transfer leads to its line. */
function StopRow({ map, stop, trains, departures, type, now, end, chosen, onStop }: StopRowProps) {
    const { id, name, transfers } = stop

    return (
        <li data-stop={id} className={classNames(styles.stop, end && styles.end, (end || transfers.length > 0) && styles.ring, chosen && styles.chosen)}>
            <button type="button" className={styles.choose} aria-pressed={chosen} onClick={() => onStop(id)}>
                <span>{name}</span>
                {!chosen && transfers.length > 0 && <TransferSummary lines={transfers} />}
                <TrainTexts trains={trains} now={now} />
            </button>
            <TrainMarks trains={trains} type={type} />

            {departures.length > 0 && <DepartureList departures={departures} timezone={map.timezone} now={now} />}

            {chosen && transfers.length > 0 && (
                <ul className={styles.transfers} aria-label={`Transbordos en ${name}`}>
                    {transfers.map(line => (
                        <li key={line.id}>
                            <Link to={lineAddress(map, line)} aria-label={`Línea ${line.shortName}: ${routeName(line.longName)}`}><LinePlate line={line} /></Link>
                        </li>
                    ))}
                </ul>
            )}
        </li>
    )
}

interface StopListProps {
    readonly map: TransportMap
    readonly line: NetworkLine
    readonly stops: readonly LineStop[]
    /** The vehicles on their way; the ones of other stops are left out. */
    readonly trains: readonly Train[]
    /** What leaves the chosen stop next. */
    readonly departures: readonly LineDeparture[]
    readonly now: number
    /** What the list is, for screen readers. */
    readonly label: string
    /** The stops are not one after another: they are not joined and have no ends. */
    readonly loose?: boolean
    readonly stopId?: string
    readonly onStop: (stopId: string) => void
}

/** The stops drawn as the line itself: its color, a ring in the ends and the transfers and a tick in the others. */
export function StopList({ map, line, stops, trains, departures, now, label, loose = false, stopId, onStop }: StopListProps) {
    const style: CSSProperties = { ['--line-color' as string]: `#${line.color}` }
    // A ring passes twice by the same stop, and what leaves it is said once.
    const leaving = stops.find(stop => stop.id === stopId)

    return (
        <ol className={classNames(styles.stops, loose && styles.loose)} style={style} aria-label={label}>
            {stops.map(stop => (
                <StopRow
                    key={stop.position}
                    map={map}
                    stop={stop}
                    trains={trains.filter(train => train.stop === stop)}
                    departures={stop === leaving ? departures : NO_DEPARTURES}
                    type={line.type}
                    now={now}
                    end={!loose && (stop === stops[0] || stop === stops.at(-1))}
                    chosen={stop.id === stopId}
                    onStop={onStop}
                />
            ))}
        </ol>
    )
}
