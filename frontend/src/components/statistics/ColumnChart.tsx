import { classNames } from '../../styles/classNames'
import styles from './ColumnChart.module.css'

export interface Column {
    readonly key: string
    /** Lo que se lee a los lectores de pantalla, completo: «08:00». */
    readonly label: string
    /** Lo que se ve bajo la columna; puede ir vacío para no saturar el eje. */
    readonly short: string
    /** `null` cuando no hay dato de esa columna. */
    readonly value: number | null
    readonly selected?: boolean
}

interface ColumnChartProps {
    /** Qué muestra la gráfica; la lista la anuncia con este nombre. */
    readonly label: string
    readonly columns: readonly Column[]
    /** El valor como texto: «3», «2 h 30 min». */
    readonly format: (value: number) => string
    /** El valor en pocas letras, para escribirlo sobre la columna; si no se da, el mismo texto. */
    readonly formatShort?: (value: number) => string
    /** Si todas las columnas llevan su valor escrito encima, o solo la más alta y la elegida. */
    readonly showValues?: boolean
    /** Hace de cada columna un botón que elige ese periodo. */
    readonly onSelect?: (key: string) => void
    /** Un valor de referencia, como la media, que se dibuja como una línea discontinua a su altura. */
    readonly reference?: number
}

const MIN_VISIBLE_PERCENT = 3

function peakKey(columns: readonly Column[]): string | undefined {
    const peak = Math.max(0, ...columns.map(column => column.value ?? 0))

    return peak > 0 ? columns.find(column => column.value === peak)?.key : undefined
}

function spoken(column: Column, format: (value: number) => string): string {
    return `${column.label}: ${column.value === null ? 'sin datos' : format(column.value)}`
}

/** Las columnas de los extremos abren su globo hacia dentro para que no se salga de la gráfica. */
function edgeOf(index: number, count: number): string | undefined {
    if (index === 0) return styles.first
    return index === count - 1 ? styles.last : undefined
}

/** Todos los valores de la gráfica en una tabla, para quien no puede pasar el ratón: táctil, teclado y lectores de pantalla. */
function ValuesTable({ label, columns, format }: Pick<ColumnChartProps, 'label' | 'columns' | 'format'>) {
    return (
        <details className={styles.values}>
            <summary>Ver los valores</summary>
            <table>
                <caption className="sr-only">{label}</caption>
                <tbody>
                    {columns.map(column => (
                        <tr key={column.key}>
                            <th scope="row">{column.label}</th>
                            <td>{column.value === null ? 'sin datos' : format(column.value)}</td>
                        </tr>
                    ))}
                </tbody>
            </table>
        </details>
    )
}

/**
 * Columnas planas sobre una línea base. Cada columna lleva su valor para lectores de pantalla y la más alta
 * y la elegida lo llevan también a la vista; así la altura nunca es lo único que dice la cifra. Al pasar el
 * ratón o enfocar una columna aparece un globo con su valor completo y la columna se resalta como guía.
 */
export function ColumnChart({ label, columns, format, formatShort = format, showValues = false, onSelect, reference }: ColumnChartProps) {
    const max = Math.max(1, reference ?? 0, ...columns.map(column => column.value ?? 0))
    const referencePercent = reference === undefined ? undefined : (reference / max) * 100
    const peak = peakKey(columns)

    return (
        <>
        <ol className={styles.chart} aria-label={label} style={{ '--columns': columns.length } as React.CSSProperties}>
            {columns.map((column, index) => {
                const visible = column.value !== null && (showValues || column.key === peak || column.selected)
                const percent = column.value ? Math.max(MIN_VISIBLE_PERCENT, (column.value / max) * 100) : 0
                const cell = (
                    <>
                        <span className={styles.value} aria-hidden="true">{visible && column.value !== null ? formatShort(column.value) : ''}</span>
                        <span className={styles.track} aria-hidden="true">
                            {referencePercent !== undefined && <span className={styles.reference} style={{ bottom: `${referencePercent}%` }} />}
                            {column.value === null
                                ? <span className={styles.missing} />
                                : <span className={classNames(styles.bar, column.value === 0 && styles.empty)} style={{ height: `${percent}%` }} />}
                        </span>
                        <span className={styles.axis} aria-hidden="true">{column.short}</span>
                        <span className="sr-only">{spoken(column, format)}</span>
                    </>
                )

                return (
                    <li
                        key={column.key}
                        className={classNames(styles.column, column.selected && styles.selected, edgeOf(index, columns.length))}
                        data-tip={spoken(column, format)}
                    >
                        {onSelect
                            ? <button type="button" className={styles.cell} aria-pressed={Boolean(column.selected)} onClick={() => onSelect(column.key)}>{cell}</button>
                            : <div className={styles.cell}>{cell}</div>}
                    </li>
                )
            })}
        </ol>
        <ValuesTable label={label} columns={columns} format={format} />
        </>
    )
}
