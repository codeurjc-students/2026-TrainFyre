import { classNames } from '../../styles/classNames'
import styles from './Button.module.css'

type Variant = 'primary' | 'secondary' | 'danger'

export interface ButtonStyle {
    readonly variant?: Variant
    readonly compact?: boolean
}

/** Clases de un botón; también para un `<a>` que se comporta como botón fuera del enrutador. */
export function buttonClasses({ variant = 'secondary', compact = false }: ButtonStyle): string {
    return classNames(styles.button, styles[variant], compact && styles.compact)
}
