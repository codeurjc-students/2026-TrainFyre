import { useAfterDelay } from '../../hooks/useAfterDelay'
import { classNames } from '../../styles/classNames'
import styles from './Skeleton.module.css'

import type { CSSProperties, ReactNode } from 'react'

interface LoadingProps {
    /** What is announced to screen readers while it loads. */
    readonly label: string
    /** The blocks with the shape of the final content; they are only seen if the load takes long. */
    readonly children: ReactNode
}

/**
 * Marks an area as loading. The notice for screen readers is immediate. The blocks take their place from the first
 * moment (so the page does not shift) but are only seen if the load takes more than 200 ms, so that a fast load does
 * not flicker.
 */
export function Loading({ label, children }: LoadingProps) {
    const visible = useAfterDelay()

    return (
        <output className={styles.loading} aria-busy="true">
            <span className="sr-only">{label}</span>
            <div className={classNames(styles.shapes, !visible && styles.reserved)} aria-hidden="true">{children}</div>
        </output>
    )
}

interface BarProps {
    readonly width?: string
    readonly height?: string
    readonly radius?: string
    readonly className?: string
}

/** A block of tinted gray with the size and the radius of the element it replaces. */
export function Bar({ width = '100%', height = '1rem', radius, className }: BarProps) {
    const style: CSSProperties = { width, ...(height !== 'auto' && { height }), ...(radius && { borderRadius: radius }) }

    return <span className={classNames(styles.bar, className)} style={style} />
}

/** A line panel: its plate, two lines of text and the mark. */
export function LinePanelSkeleton() {
    return (
        <div className={styles.panel}>
            <Bar width="3.75rem" height="3.5rem" radius="var(--radius-control)" />
            <div className={styles.panelText}>
                <Bar width="85%" height="1.25rem" />
                <Bar width="55%" height="0.9rem" />
            </div>
            <Bar width="2.25rem" height="2.25rem" radius="50%" />
        </div>
    )
}

/** Several line panels. */
export function LinePanelsSkeleton({ count = 3 }: { readonly count?: number }) {
    return (
        <div className={styles.stack}>
            {Array.from({ length: count }, (_, index) => <LinePanelSkeleton key={index} />)}
        </div>
    )
}

/** Rows of a table: title and subtitle, and two short cells. */
export function TableRowsSkeleton({ rows = 5 }: { readonly rows?: number }) {
    return (
        <div className={styles.rows}>
            {Array.from({ length: rows }, (_, index) => (
                <div className={styles.row} key={index}>
                    <div className={styles.rowMain}>
                        <Bar width="70%" height="1.1rem" />
                        <Bar width="40%" height="0.8rem" />
                    </div>
                    <Bar width="5.5rem" height="1.75rem" radius="999px" />
                    <Bar width="4rem" height="1rem" />
                </div>
            ))}
        </div>
    )
}

/** The diagram of the network before its lines are known: gray tracks with a plate at each end. */
export function DiagramSkeleton({ lanes = 7 }: { readonly lanes?: number }) {
    return (
        <div className={styles.diagram}>
            {Array.from({ length: lanes }, (_, index) => (
                <div className={styles.lane} key={index}>
                    <Bar width="3.5rem" height="2.5rem" radius="8px" />
                    <Bar width="100%" height="0.5rem" radius="999px" />
                    <Bar width="3.5rem" height="2.5rem" radius="8px" />
                </div>
            ))}
        </div>
    )
}

const PLATE_WIDTHS = ['9rem', '12rem', '15rem', '10rem', '13rem', '9.5rem', '14rem', '11rem', '12.5rem']

/** The lines of a map while they arrive: its title, the button to check them all and several rows of plates. */
export function PlatesSkeleton({ count = 9 }: { readonly count?: number }) {
    return (
        <div className={styles.platesBlock}>
            <Bar width="14rem" height="1.25rem" />
            <Bar width="12rem" height="2.75rem" radius="var(--radius-control)" />
            <div className={styles.plates}>
                {Array.from({ length: count }, (_, index) => (
                    <Bar key={index} width={PLATE_WIDTHS[index % PLATE_WIDTHS.length]} height="2.75rem" radius="var(--radius-control)" />
                ))}
            </div>
        </div>
    )
}

/** The placeholder of a form field. */
export function FieldSkeleton() {
    return <Bar height="2.75rem" radius="var(--radius-control)" />
}

/** A card with a title and some lines of text. */
export function CardSkeleton({ lines = 3 }: { readonly lines?: number }) {
    return (
        <div className={styles.card}>
            <Bar width="45%" height="1.5rem" />
            {Array.from({ length: lines }, (_, index) => <Bar key={index} width={index === lines - 1 ? '60%' : '100%'} />)}
        </div>
    )
}

/** A placeholder inside a sentence (a name that arrives later): it reserves its place and is only tinted if it takes long. */
export function InlineSkeleton({ width = '8rem' }: { readonly width?: string }) {
    const visible = useAfterDelay()

    return <Bar width={width} height="1em" className={visible ? undefined : styles.reserved} />
}

/** The back link, the verdict panel and the detail card of an incidence. */
export function IncidenceDetailSkeleton() {
    return (
        <div className={styles.stack}>
            <Bar width="11rem" height="1.25rem" />
            <Bar className={styles.verdict} radius="var(--radius-panel)" height="auto" />
            <CardSkeleton lines={5} />
        </div>
    )
}

/** A form card: title, two fields and a button. */
function FormCardSkeleton() {
    return (
        <div className={styles.card}>
            <Bar width="45%" height="1.5rem" />
            <Bar width="70%" height="0.9rem" />
            <FieldSkeleton />
            <FieldSkeleton />
            <Bar width="9rem" height="2.75rem" radius="var(--radius-control)" />
        </div>
    )
}

/** The account: title and subtitle, two cards side by side, the photo and the subscriptions. */
export function AccountSkeleton() {
    return (
        <div className={styles.stack}>
            <div className={styles.titleBlock}>
                <Bar width="14rem" height="2.5rem" />
                <Bar width="22rem" height="1rem" />
            </div>
            <div className={styles.pair}>
                <FormCardSkeleton />
                <CardSkeleton lines={4} />
            </div>
            <CardSkeleton lines={2} />
            <CardSkeleton lines={3} />
        </div>
    )
}

/** Quiet text that explains what is being waited for; like the rest, it is only seen if the load takes long. */
export function PendingText({ children }: { readonly children: ReactNode }) {
    const visible = useAfterDelay()

    return <span className={classNames(styles.pending, !visible && styles.reserved)}>{children}</span>
}
