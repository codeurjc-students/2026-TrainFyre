import { LinePlate } from '../../components/LineChoice'
import { Badge } from '../../components/ui/Badge'
import { Button } from '../../components/ui/Button'
import { lineTypeLabels, routeName } from '../../model'
import incidences from '../incidences/Incidences.module.css'
import styles from './Admin.module.css'

import type { NetworkLine } from '../../model'

interface LinesTableProps {
    readonly lines: readonly NetworkLine[]
    /** The line being edited, to mark its row. */
    readonly activeId?: number
    readonly onEdit: (line: NetworkLine) => void
    readonly onDelete: (line: NetworkLine) => void
}

/** The lines of a map. The "Logo" column stays empty until images can be uploaded. */
export function LinesTable({ lines, activeId, onEdit, onDelete }: LinesTableProps) {
    return (
        <div className={incidences.scroll}>
            <table className={incidences.table}>
                <caption className="sr-only">Líneas del mapa</caption>
                <thead>
                    <tr>
                        <th scope="col">Placa</th>
                        <th scope="col">Nombre</th>
                        <th scope="col">Tipo</th>
                        <th scope="col">Logo</th>
                        <th scope="col">Acciones</th>
                    </tr>
                </thead>
                <tbody>
                    {lines.map(line => (
                        <tr key={line.id} className={line.id === activeId ? styles.activeRow : undefined} aria-current={line.id === activeId || undefined}>
                            <td data-label="Placa"><LinePlate line={line} /></td>
                            <td data-label="Nombre" className={styles.cell}>
                                {line.longName ? routeName(line.longName) : line.shortName}
                                <small>{line.externalId}</small>
                                {line.id === activeId && <span className={styles.editing}><Badge>En edición</Badge></span>}
                            </td>
                            <td data-label="Tipo">{lineTypeLabels[line.type]}</td>
                            <td data-label="Logo" className={styles.logoCell}>—</td>
                            <td data-label="Acciones">
                                <div className={styles.actions}>
                                    <Button compact onClick={() => onEdit(line)}>
                                        Editar{' '}<span className="sr-only">la línea {line.shortName}</span>
                                    </Button>
                                    <Button compact variant="danger" onClick={() => onDelete(line)}>
                                        Borrar{' '}<span className="sr-only">la línea {line.shortName}</span>
                                    </Button>
                                </div>
                            </td>
                        </tr>
                    ))}
                </tbody>
            </table>
        </div>
    )
}
