import { LinePlate } from '../../components/LineChoice'
import { Field } from '../../components/Field'
import { contrastNote, isHexColor, lineTypeLabels, normalizeHex } from '../../model'
import shared from '../../styles/shared.module.css'
import styles from './Admin.module.css'

import type { LineValues, NetworkLine } from '../../model'

interface LineFieldsProps {
    readonly values: LineValues
    readonly onChange: (values: LineValues) => void
    /** Al editar, el identificador de la línea no se puede cambiar. */
    readonly lockId?: boolean
    /** Si la vista previa va al final de los campos; el panel de edición la lleva en su cabecera. */
    readonly inlinePreview?: boolean
}

/** La línea tal como se vería con estos valores, aunque aún no se haya guardado. */
function previewOf(values: LineValues): NetworkLine {
    return {
        id: 0,
        externalId: values.externalId,
        shortName: values.shortName || '?',
        longName: values.longName,
        type: 'OTHER',
        color: isHexColor(values.color) ? normalizeHex(values.color) : '66788A',
        textColor: isHexColor(values.textColor) ? normalizeHex(values.textColor) : 'FFFFFF',
    }
}

interface ColorFieldProps {
    readonly label: string
    readonly name: 'color' | 'textColor'
    readonly values: LineValues
    readonly onChange: (values: LineValues) => void
}

/** Un color como texto hexadecimal con un selector del navegador al lado, sincronizados. */
function ColorField({ label, name, values, onChange }: ColorFieldProps) {
    const value = values[name]
    const valid = isHexColor(value)

    return (
        <Field label={label} hint={valid ? undefined : 'Seis dígitos hexadecimales, por ejemplo 004B8D.'}>
            <span className={styles.colorRow}>
                <input
                    value={value}
                    maxLength={7}
                    aria-invalid={!valid}
                    onChange={event => onChange({ ...values, [name]: event.target.value })}
                />
                <input
                    type="color"
                    className={styles.swatch}
                    aria-label={`${label}: elegir con el selector`}
                    value={`#${valid ? normalizeHex(value) : '000000'}`}
                    onChange={event => onChange({ ...values, [name]: event.target.value.slice(1).toUpperCase() })}
                />
            </span>
        </Field>
    )
}

const PRESETS = [
    { name: 'azul', color: '004B8D', textColor: 'FFFFFF' },
    { name: 'rojo', color: 'C8102E', textColor: 'FFFFFF' },
    { name: 'verde', color: '007A3D', textColor: 'FFFFFF' },
    { name: 'amarillo', color: 'FFD400', textColor: '121212' },
    { name: 'morado', color: '6B2C91', textColor: 'FFFFFF' },
    { name: 'turquesa', color: '00808A', textColor: 'FFFFFF' },
    { name: 'gris', color: '4A5568', textColor: 'FFFFFF' },
    { name: 'negro', color: '121212', textColor: 'FFFFFF' },
] as const

/** Pares de colores habituales: un clic rellena la placa y el texto a la vez. */
function ColorPresets({ values, onChange }: Pick<LineFieldsProps, 'values' | 'onChange'>) {
    return (
        <div role="group" aria-label="Colores habituales" className={styles.presets}>
            {PRESETS.map(preset => {
                const active = normalizeHex(values.color) === preset.color && normalizeHex(values.textColor) === preset.textColor

                return (
                    <button
                        key={preset.name}
                        type="button"
                        className={styles.preset}
                        style={{ background: `#${preset.color}`, color: `#${preset.textColor}` }}
                        aria-label={`Usar el ${preset.name}`}
                        aria-pressed={active}
                        onClick={() => onChange({ ...values, color: preset.color, textColor: preset.textColor })}
                    >
                        Aa
                    </button>
                )
            })}
        </div>
    )
}

/** La placa tal como quedaría, con el aviso de contraste. Informa: nunca impide guardar. */
export function LinePreview({ values }: { readonly values: LineValues }) {
    return (
        <div className={styles.preview} aria-live="polite">
            <LinePlate line={previewOf(values)} />
            <span className={`${shared.muted} ${shared.small}`}>{contrastNote(values) ?? 'Escribe los dos colores para ver la placa.'}</span>
        </div>
    )
}

/**
 * Los campos de una línea, controlados. El aviso de contraste informa: no impide guardar, porque la placa
 * se dibuja con tinta sobre blanco si el par de colores no se lee.
 */
export function LineFields({ values, onChange, lockId = false, inlinePreview = true }: LineFieldsProps) {
    const set = (name: keyof LineValues) => (event: { target: { value: string } }) => onChange({ ...values, [name]: event.target.value })

    return (
        <>
            <Field label="Identificador de la línea" hint={lockId ? 'No se puede cambiar una vez creada.' : 'Cómo la nombra tu fuente de datos.'}>
                <input value={values.externalId} required maxLength={255} readOnly={lockId} onChange={set('externalId')} />
            </Field>

            <div className={shared.formGrid}>
                <Field label="Nombre corto" hint="Es lo que se ve en la placa.">
                    <input value={values.shortName} required maxLength={255} onChange={set('shortName')} />
                </Field>
                <Field label="Nombre largo" hint="Opcional. Por ejemplo, Línea 1: Norte - Sur.">
                    <input value={values.longName} maxLength={255} onChange={set('longName')} />
                </Field>
            </div>

            <Field label="Tipo">
                <select value={values.type} onChange={set('type')}>
                    {Object.entries(lineTypeLabels).map(([value, label]) => (
                        <option key={value} value={value}>{label}</option>
                    ))}
                </select>
            </Field>

            <div className={shared.formGrid}>
                <ColorField label="Color de la placa" name="color" values={values} onChange={onChange} />
                <ColorField label="Color del texto" name="textColor" values={values} onChange={onChange} />
            </div>

            <ColorPresets values={values} onChange={onChange} />

            {inlinePreview && <LinePreview values={values} />}
        </>
    )
}
