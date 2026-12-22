import { classNames } from '../styles/classNames'
import styles from './Avatar.module.css'

interface AvatarProps {
    readonly url?: string
    readonly large?: boolean
}

/**
 * Decorative profile picture (the name is next to it). Without a picture nothing is shown, except in its large
 * version, which leaves a blank frame.
 */
export function Avatar({ url, large = false }: AvatarProps) {
    const className = classNames(styles.avatar, large && styles.large)

    if (url) return <img className={className} src={url} alt="" />
    if (large) return <span className={`${className} ${styles.empty}`} aria-hidden="true" />

    return null
}
