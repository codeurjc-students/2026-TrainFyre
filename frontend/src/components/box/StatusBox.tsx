import { getMapBySource } from '../../api'
import { lineOf } from '../../hooks/useChosenMap'
import { useAutoRefresh } from '../../hooks/useAutoRefresh'
import { useMapIncidences } from '../../hooks/useIncidences'
import { useResource } from '../../hooks/useResource'
import { incidenceGroups, lineAddress, lineStatuses, mapAddress, noticeCount, severityLabels, timeLabel, timingLabel } from '../../model'
import { classNames } from '../../styles/classNames'
import { LinePlate } from '../LineChoice'
import { SeverityMark } from '../network/SeverityMark'
import { Retry } from '../Retry'
import { SeverityBadge } from '../ui/Badge'
import { Bar, Loading } from '../ui/Skeleton'
import { BoxFrame } from './BoxFrame'
import { OutLink } from './OutLink'
import panel from '../network/LinePanel.module.css'
import styles from './StatusBox.module.css'

import type { Incidence, IncidenceGroup, LineAddress, LineStatus, TransportMap } from '../../model'

/** The most incidences of a map that fit in the box, and the most lines that an incidence names. */
const SHOWN_INCIDENCES = 2
const NAMED_LINES = 3

/** When it ends; an instant notice does not say it. */
function Until({ incidence, map }: { readonly incidence: Incidence, readonly map: TransportMap }) {
    return incidence.occurrence.duration === 'PT0S' ? null : <span className={styles.until}>{timingLabel(incidence, map)}</span>
}

function More({ count }: { readonly count: number }) {
    if (count === 0) return null

    return <p className={styles.more}>{count === 1 ? 'Y otra incidencia más' : `Y ${count} incidencias más`}</p>
}

function Quiet() {
    return (
        <p className={classNames(styles.state, styles.quiet)}>
            <SeverityMark kind="OK" />
            <strong>Sin incidencias publicadas</strong>
        </p>
    )
}

/** The most serious incidence of a line, with the color of its severity; the whole panel leads to it. */
function LineState({ status: { incidence, severity, map, others } }: { readonly status: LineStatus }) {
    if (!incidence || !severity) return <Quiet />

    return (
        <>
            <OutLink to={`/incidencias/${incidence.id}`} className={classNames(panel[`tone-${severity}`], styles.state)}>
                <SeverityMark kind={severity} />
                <span className={styles.text}>
                    <strong className={styles.name}>{severityLabels[severity]}. {incidence.description.name}</strong>
                    <Until incidence={incidence} map={map} />
                </span>
            </OutLink>
            <More count={others.length} />
        </>
    )
}

function MapIncidence({ group: { incidence, severity, lines, map } }: { readonly group: IncidenceGroup }) {
    return (
        <li className={styles.row}>
            <span className={styles.plates}>
                {lines.slice(0, NAMED_LINES).map(line => <LinePlate key={line.id} line={line} />)}
                {lines.length > NAMED_LINES && <span>y {lines.length - NAMED_LINES} más</span>}
                <SeverityBadge severity={severity} />
            </span>
            <OutLink to={`/incidencias/${incidence.id}`} className={styles.name}>{incidence.description.name}</OutLink>
            <Until incidence={incidence} map={map} />
        </li>
    )
}

/** The most serious incidences of a map, with their lines, and how many lines run well. */
function MapState({ statuses }: { readonly statuses: readonly LineStatus[] }) {
    const groups = incidenceGroups(statuses)
    const shown = groups.slice(0, SHOWN_INCIDENCES)
    const quiet = statuses.filter(status => !status.incidence).length

    if (groups.length === 0) return <Quiet />

    return (
        <>
            <ul className={styles.rows} aria-label="Incidencias">
                {shown.map(group => <MapIncidence key={group.incidence.id} group={group} />)}
            </ul>
            <More count={noticeCount(groups) - shown.length} />
            {quiet > 0 && <p className={styles.more}>{quiet === 1 ? '1 línea sin incidencias' : `${quiet} líneas sin incidencias`}</p>}
        </>
    )
}

/** How a line or a whole map runs now. It is renewed while it is in view, like the home page. */
export function StatusBox({ address }: { readonly address: LineAddress }) {
    const { provider, mapExternalId, lineExternalId } = address
    const found = useResource(`box:${provider}/${mapExternalId}`, () => getMapBySource(provider, mapExternalId))
    const map = found.data
    const line = lineOf(map, address)
    const incidences = useMapIncidences(map)
    const failed = [found, incidences].find(({ error }) => error)

    useAutoRefresh(incidences.updatedAt, incidences.reload)

    if (failed) return <BoxFrame map={map} line={line}><Retry error={failed.error} retry={failed.reload} bare /></BoxFrame>

    if (map && lineExternalId && !line) return <BoxFrame map={map}><p>Esta línea ya no está en TrainFyre.</p></BoxFrame>

    if (!map || !incidences.data || !incidences.updatedAt) {
        return <BoxFrame map={map} line={line}><Loading label="Cargando el estado…"><Bar height="5rem" radius="var(--radius-control)" /></Loading></BoxFrame>
    }

    // What is current is decided with the time of the data, which is the one that is told.
    const statuses = lineStatuses(map, incidences.data, incidences.updatedAt)
    const status = line && statuses.find(candidate => candidate.line.id === line.id)

    return (
        <BoxFrame
            map={map}
            line={line}
            note={`Actualizado a las ${timeLabel(incidences.updatedAt)}`}
            to={line ? lineAddress(map, line) : mapAddress(map)}
        >
            {status ? <LineState status={status} /> : <MapState statuses={statuses} />}
            {status && <OutLink to="/registro" className={styles.alert}>Avísame por correo</OutLink>}
        </BoxFrame>
    )
}
