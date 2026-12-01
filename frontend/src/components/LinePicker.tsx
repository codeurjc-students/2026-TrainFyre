import { loadNetwork } from '../api'
import { useResource } from '../hooks/useResource'
import { routeName } from '../model'
import { Field } from './Field'
import styles from './LinePicker.module.css'
import { Notice } from './Notice'

interface LinePickerProps {
    /** Identificadores de las líneas seleccionadas al empezar. */
    readonly selected: number[]
}

/**
 * Elige líneas por su nombre, agrupadas por red. Los controles se llaman `lines`, como el
 * campo de texto de reserva, de modo que el formulario recibe los identificadores de ambos.
 */
export function LinePicker({ selected }: LinePickerProps) {
    const network = useResource('network', loadNetwork)

    if (network.loading) return <output>Cargando las líneas…</output>

    if (!network.data?.length) {
        return (
            <>
                <Notice error>{network.error || 'No hay líneas disponibles.'} Indica los identificadores a mano.</Notice>
                <Field label="IDs de líneas" hint="Separados por comas.">
                    <input name="lines" required defaultValue={selected.join(', ')} />
                </Field>
            </>
        )
    }

    const known = new Set(network.data.flatMap(map => map.lines.map(line => line.id)))
    const unknown = selected.filter(id => !known.has(id))

    return (
        <fieldset className={styles.picker}>
            <legend>Líneas que quieres seguir</legend>

            {network.data.map(map => (
                <div className={styles.group} key={map.id}>
                    <h3>{map.name}</h3>
                    <div className={styles.options}>
                        {map.lines.map(line => (
                            <label className={styles.option} key={line.id}>
                                <input
                                    type="checkbox"
                                    name="lines"
                                    value={line.id}
                                    defaultChecked={selected.includes(line.id)}
                                />
                                <span
                                    className={styles.code}
                                    style={{ background: `#${line.color}`, color: `#${line.textColor}` }}
                                >
                                    {line.shortName}
                                </span>
                                {routeName(line.longName)}
                            </label>
                        ))}
                    </div>
                </div>
            ))}

            {unknown.map(id => (
                <input key={id} type="hidden" name="lines" value={id} />
            ))}
        </fieldset>
    )
}
