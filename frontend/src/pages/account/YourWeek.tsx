import { useState } from 'react'

import { LinePlate } from '../../components/LineChoice'
import { Retry } from '../../components/Retry'
import { Button, ButtonLink } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { Bar, Loading } from '../../components/ui/Skeleton'
import { useLastWeek } from '../../hooks/useLastWeek'
import { periodReference, routeName, weekText } from '../../model'
import shared from '../../styles/shared.module.css'
import styles from './YourWeek.module.css'

import type { FollowedLine } from '../../model'

/** How many lines are seen at first. */
const FIRST_LINES = 10
const ROW_HEIGHT_REM = 7

interface YourWeekProps {
    /** The lines of the alerts of the account. */
    readonly lines: readonly number[]
}

/** How the lines that the account follows were last week: their score, why, and the way to all their statistics. */
export function YourWeek({ lines }: YourWeekProps) {
    const { data, error, reload, week } = useLastWeek(lines)

    return (
        <Card as="section">
            <h2>Tu semana</h2>
            <p className={`${shared.muted} ${styles.lead}`}>Cómo fueron las líneas de tus alertas en {periodReference('WEEK', week)}.</p>
            <Content data={data} error={error} reload={reload} week={week} expected={lines.length} />
        </Card>
    )
}

interface ContentProps {
    readonly data: readonly FollowedLine[] | undefined
    readonly error: string
    readonly reload: () => void
    readonly week: string
    /** How many lines are awaited, to keep their place. */
    readonly expected: number
}

function Content({ data, error, reload, week, expected }: ContentProps) {
    if (error) return <Retry error={error} retry={reload} bare />
    if (!data) return <Loading label="Cargando tu semana…"><Bar height={`${Math.min(expected, FIRST_LINES) * ROW_HEIGHT_REM}rem`} /></Loading>
    if (!data.some(({ figures, incidences }) => figures?.trips || incidences !== undefined)) return <p>Todavía no hay datos de esa semana.</p>

    return <WeekRows lines={data} week={week} />
}

function WeekRows({ lines, week }: { readonly lines: readonly FollowedLine[], readonly week: string }) {
    const [expanded, setExpanded] = useState(false)

    return (
        <>
            <ul className={styles.rows} aria-label="Tus líneas, de la menos a la más fiable">
                {(expanded ? lines : lines.slice(0, FIRST_LINES)).map(followed => <WeekRow key={followed.line.id} followed={followed} week={week} />)}
            </ul>

            {lines.length > FIRST_LINES && (
                <Button onClick={() => setExpanded(!expanded)}>{expanded ? 'Ver solo las primeras' : `Ver las ${lines.length} líneas`}</Button>
            )}
        </>
    )
}

function WeekRow({ followed, week }: { readonly followed: FollowedLine, readonly week: string }) {
    const { line, map } = followed
    const score = followed.figures?.reliability ?? undefined
    const address = new URLSearchParams({ mapa: map.id, linea: String(line.id), periodo: 'semana', fecha: week, vista: 'fiabilidad' })

    return (
        <li className={styles.row}>
            <LinePlate line={line} />
            <div className={styles.text}>
                <strong>{routeName(line.longName)}</strong>
                <span className={styles.map}>{map.name}</span>
                <span>{weekText(followed)}</span>
            </div>
            {score !== undefined && <span className={styles.score}><b>{score}</b>de 100</span>}
            <ButtonLink compact to={`/estadisticas?${address}`} aria-label={`Ver las estadísticas de la línea ${line.shortName} de ${map.name}`}>Ver</ButtonLink>
            {score !== undefined && <span className={styles.track} aria-hidden="true"><span className={styles.bar} style={{ width: `${score}%` }} /></span>}
        </li>
    )
}
