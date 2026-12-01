import { useState } from 'react'

import { Field } from '../../components/Field'
import { Button } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { causeLabels, severityLabels } from '../../model'
import styles from './Incidences.module.css'

import type { Filters } from '../../model'

/** En pantallas estrechas los filtros empiezan plegados para no empujar el listado fuera de la vista. */
const NARROW = '(max-width: 720px)'

interface IncidenceFiltersProps {
    readonly filters: Filters
    readonly onChange: (key: keyof Filters, value: string) => void
    readonly onClear: () => void
}

export function IncidenceFilters({ filters, onChange, onClear }: IncidenceFiltersProps) {
    const [open] = useState(() => !globalThis.matchMedia?.(NARROW).matches)

    return (
        <Card>
            <details open={open}>
            <summary className={styles.summary}>Filtros</summary>
            <div className={styles.filters}>
                <Field label="Buscar">
                    <input
                        type="search"
                        placeholder="Nombre o descripción"
                        value={filters.text}
                        onChange={event => onChange('text', event.target.value)}
                    />
                </Field>
                <Field label="ID externo del mapa">
                    <input value={filters.map} onChange={event => onChange('map', event.target.value)} />
                </Field>
                <Field label="ID externo de línea">
                    <input value={filters.line} onChange={event => onChange('line', event.target.value)} />
                </Field>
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
