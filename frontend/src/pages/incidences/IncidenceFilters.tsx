import { useState } from 'react'

import { Field } from '../../components/Field'
import { NetworkFilter } from './NetworkFilter'
import { Button } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { activeFilters, causeLabels, severityLabels } from '../../model'
import shared from '../../styles/shared.module.css'
import styles from './Incidences.module.css'

import type { Filters } from '../../model'

interface IncidenceFiltersProps {
    readonly filters: Filters
    readonly onChange: <K extends keyof Filters>(key: K, value: Filters[K]) => void
    readonly onClear: () => void
}

export function IncidenceFilters({ filters, onChange, onClear }: IncidenceFiltersProps) {
    const active = activeFilters(filters)
    // If it is reached with filters (on going back or through a link), they are seen open: what is being filtered is
    // not hidden.
    const [open] = useState(active > 0)

    return (
        <Card flush>
            <details open={open || undefined}>
            <summary className={`${shared.disclosure} ${styles.filtersSummary}`}>
                <span>
                    Filtros
                    {active > 0 && <span className={styles.activeCount}> · {active === 1 ? '1 activo' : `${active} activos`}</span>}
                </span>
            </summary>
            <div className={`${styles.filters} ${styles.filtersBody}`}>
                <Field label="Buscar">
                    <input
                        type="search"
                        placeholder="Nombre o descripción"
                        value={filters.text}
                        onChange={event => onChange('text', event.target.value)}
                    />
                </Field>
                <div className={styles.wide}>
                    <NetworkFilter filters={filters} onChange={onChange} />
                </div>
                <Field label="Gravedad">
                    <select value={filters.severity} onChange={event => onChange('severity', event.target.value)}>
                        <option value="">Todas</option>
                        {Object.entries(severityLabels).map(([value, label]) => (
                            <option key={value} value={value}>{label}</option>
                        ))}
                    </select>
                </Field>
                <Field label="Causa">
                    <select value={filters.cause} onChange={event => onChange('cause', event.target.value)}>
                        <option value="">Todas</option>
                        {Object.entries(causeLabels).map(([value, label]) => (
                            <option key={value} value={value}>{label}</option>
                        ))}
                    </select>
                </Field>
                <Field label="Desde">
                    <input type="date" value={filters.from} onChange={event => onChange('from', event.target.value)} />
                </Field>
                <Field label="Hasta">
                    <input type="date" value={filters.to} onChange={event => onChange('to', event.target.value)} />
                </Field>
                <Button onClick={onClear}>Limpiar filtros</Button>
            </div>
            </details>
        </Card>
    )
}
