import { classNames } from '../../styles/classNames'
import styles from './ColumnChart.module.css'

export interface Column {
    readonly key: string
    /** What screen readers read, complete: «08:00». */
    readonly label: string
    /** What is seen under the column; it can be empty so as not to crowd the axis. */
    readonly short: string
    /** `null` when there is no data for that column. */
    readonly value: number | null
    readonly selected?: boolean
}

interface ColumnChartProps {
    /** What the chart shows; the list is announced with this name. */
    readonly label: string
    readonly columns: readonly Column[]
    /** The value as text: «3», «2 h 30 min». */
    readonly format: (value: number) => string
    /** The value in a few letters, to write it over the column; if not given, the same text. */
    readonly formatShort?: (value: number) => string
    /** The value of a column of the whole height; if it is not given, the highest one. */
    readonly max?: number
    /** Whether every column has its value written on top, or only the highest and the chosen one. */
    readonly showValues?: boolean
    /** Makes each column a button that chooses that period. */
    readonly onSelect?: (key: string) => void
    /** A reference value, such as the average, drawn as a dashed line at its height. */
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

/** The columns at the ends open their tooltip inwards so that it does not leave the chart. */
function edgeOf(index: number, count: number): string | undefined {
    if (index === 0) return styles.first
    return index === count - 1 ? styles.last : undefined
}

/** Every value of the chart in a table, for whoever cannot hover: touch, keyboard and screen readers. */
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
 * Flat columns over a baseline. Each column has its value for screen readers, and the highest and the chosen one also
 * show it; this way the height is never the only thing that tells the figure. On hovering or focusing a column, a
 * tooltip appears with its complete value and the column is highlighted as a guide.
 */
export function ColumnChart({ label, columns, format, formatShort = format, max: full, showValues = false, onSelect, reference }: ColumnChartProps) {
    const max = full ?? Math.max(1, reference ?? 0, ...columns.map(column => column.value ?? 0))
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
