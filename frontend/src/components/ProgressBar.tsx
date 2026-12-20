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

/**
 * Una barra plana que se llena con `value` hasta `max` y cambia de color al llegar. Nunca es lo único que dice el progreso.
 * La barra se dibuja a mano y un `<progress>` nativo, oculto a la vista, es lo que leen los lectores de pantalla.
 */
export function ProgressBar({ value, max, label, done }: ProgressBarProps) {
    const ratio = Math.min(Math.max(value / max, 0), 1)

    return (
        <div className={classNames(styles.track, done && styles.done)}>
            <span className={styles.fill} style={{ width: `${ratio * 100}%` }} />
            <progress className="sr-only" aria-label={label} value={Math.min(Math.max(value, 0), max)} max={max} />
        </div>
    )
}
