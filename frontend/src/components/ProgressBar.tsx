import { classNames } from '../styles/classNames'
import styles from './ProgressBar.module.css'

interface ProgressBarProps {
    readonly value: number
    readonly max: number
    /** What the bar measures; screen readers announce it. */
    readonly label: string
    /** The goal has been reached: the bar changes color, and whoever uses it also says it in words. */
    readonly done: boolean
}

/**
 * A flat bar that fills with `value` up to `max` and changes color when it gets there. It is never the only thing that
 * tells the progress. The bar is drawn by hand and a native `<progress>`, visually hidden, is what screen readers
 * read.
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
