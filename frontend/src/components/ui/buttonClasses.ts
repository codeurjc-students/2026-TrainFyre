import { classNames } from '../../styles/classNames'
import styles from './Button.module.css'

type Variant = 'primary' | 'secondary' | 'danger'

export interface ButtonStyle {
    readonly variant?: Variant
    readonly compact?: boolean
}

/** Classes of a button; also for an `<a>` that behaves as a button outside the router. */
export function buttonClasses({ variant = 'secondary', compact = false }: ButtonStyle): string {
    return classNames(styles.button, styles[variant], compact && styles.compact)
}
