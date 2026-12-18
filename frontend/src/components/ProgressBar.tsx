import { classNames } from '../styles/classNames'
import styles from './ProgressBar.module.css'

interface ProgressBarProps {
    readonly value: number
    readonly max: number
    /** Qué mide la barra; lo anuncian los lectores de pantalla. */
    readonly label: string
    /** Se ha llegado a la meta: la barra cambia de color, y quien la usa lo dice también con palabras. */
    readonly done: boolean
}

/** Una barra plana que se llena con `value` hasta `max` y cambia de color al llegar. Nunca es lo único que dice el progreso. */
export function ProgressBar({ value, max, label, done }: ProgressBarProps) {
    const ratio = Math.min(Math.max(value / max, 0), 1)

    return (
        <div
            className={classNames(styles.track, done && styles.done)}
            role="progressbar"
            aria-label={label}
            aria-valuemin={0}
            aria-valuemax={max}
            aria-valuenow={Math.min(value, max)}
        >
            <span className={styles.fill} style={{ width: `${ratio * 100}%` }} />
        </div>
    )
}
