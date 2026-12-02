import { useAfterDelay } from '../../hooks/useAfterDelay'
import { classNames } from '../../styles/classNames'
import styles from './Skeleton.module.css'

import type { CSSProperties, ReactNode } from 'react'

interface LoadingProps {
    /** Lo que se anuncia a los lectores de pantalla mientras carga. */
    readonly label: string
    /** Los bloques con la forma del contenido final; solo se ven si la carga tarda. */
    readonly children: ReactNode
}

/**
 * Marca una zona como cargando. El aviso para lectores de pantalla es inmediato. Los bloques ocupan su sitio
 * desde el primer momento (así la página no se desplaza) pero solo se ven si la carga pasa de 200 ms, de
 * modo que una carga rápida no parpadea.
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

/** Un bloque de gris tintado con el tamaño y el radio del elemento al que sustituye. */
export function Bar({ width = '100%', height = '1rem', radius, className }: BarProps) {
    const style: CSSProperties = { width, ...(height !== 'auto' && { height }), ...(radius && { borderRadius: radius }) }

    return <span className={classNames(styles.bar, className)} style={style} />
}

/** Un panel de línea: su placa, dos líneas de texto y la marca. */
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

/** Varios paneles de línea. */
export function LinePanelsSkeleton({ count = 3 }: { readonly count?: number }) {
    return (
        <div className={styles.stack}>
            {Array.from({ length: count }, (_, index) => <LinePanelSkeleton key={index} />)}
        </div>
    )
}

/** Filas de una tabla: título y subtítulo, y dos celdas cortas. */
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

/** El esquema de la red antes de conocer sus líneas: carriles de gris con una placa en cada extremo. */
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

/** Las líneas de un mapa mientras llegan: su título, el botón de marcarlas todas y varias filas de placas. */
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

/** El hueco de un campo de formulario. */
export function FieldSkeleton() {
    return <Bar height="2.75rem" radius="var(--radius-control)" />
}

/** Una tarjeta con un título y algunas líneas de texto. */
export function CardSkeleton({ lines = 3 }: { readonly lines?: number }) {
    return (
        <div className={styles.card}>
            <Bar width="45%" height="1.5rem" />
            {Array.from({ length: lines }, (_, index) => <Bar key={index} width={index === lines - 1 ? '60%' : '100%'} />)}
        </div>
    )
}

/** Un hueco dentro de una frase (un nombre que llega después): reserva su sitio y se tiñe solo si tarda. */
export function InlineSkeleton({ width = '8rem' }: { readonly width?: string }) {
    const visible = useAfterDelay()

    return <Bar width={width} height="1em" className={visible ? undefined : styles.reserved} />
}

/** El enlace de vuelta, el panel de veredicto y la tarjeta de detalle de una incidencia. */
export function IncidenceDetailSkeleton() {
    return (
        <div className={styles.stack}>
            <Bar width="11rem" height="1.25rem" />
            <Bar className={styles.verdict} radius="var(--radius-panel)" height="auto" />
            <CardSkeleton lines={5} />
        </div>
    )
}

/** Una tarjeta de formulario: título, dos campos y un botón. */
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

/** La cuenta: título y subtítulo, dos tarjetas lado a lado, la foto y las suscripciones. */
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

/** Texto discreto que explica qué se está esperando; como el resto, solo se ve si la carga tarda. */
export function PendingText({ children }: { readonly children: ReactNode }) {
    const visible = useAfterDelay()

    return <span className={classNames(styles.pending, !visible && styles.reserved)}>{children}</span>
}
