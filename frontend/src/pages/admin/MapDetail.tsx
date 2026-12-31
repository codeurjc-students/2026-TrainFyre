import { useState } from 'react'
import { useNavigate } from 'react-router'

import { networkApi, notifySuccess } from '../../api'
import { ConfirmDialog } from '../../components/ConfirmDialog'
import { Field } from '../../components/Field'
import { Form } from '../../components/Form'
import { Heading } from '../../components/Heading'
import { Retry } from '../../components/Retry'
import { Button } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { CardSkeleton, Loading, TableRowsSkeleton } from '../../components/ui/Skeleton'
import { useMap } from '../../hooks/useMapCatalog'
import { displayDate, lineTypeLabels, normalizeText, readMap } from '../../model'
import { classNames } from '../../styles/classNames'
import shared from '../../styles/shared.module.css'
import incidences from '../incidences/Incidences.module.css'
import { AdminNav } from './AdminNav'
import { LineEditorPanel } from './LineEditorPanel'
import { LinesTable } from './LinesTable'
import { MapFields } from './MapFields'
import { countryText, isOriginConflict, mapValues, useGeoOptions } from './geo'
import styles from './Admin.module.css'

import type { NetworkLine, TransportMap } from '../../model'

type Panel = { readonly line?: NetworkLine } | undefined

/** The lines that match what was typed in the filter: by name, identifier or type. */
function matching(lines: readonly NetworkLine[], filter: string): NetworkLine[] {
    const typed = normalizeText(filter)

    if (!typed) return [...lines]

    return lines.filter(line => normalizeText(`${line.shortName} ${line.longName} ${line.externalId} ${lineTypeLabels[line.type]}`).includes(typed))
}

/** What is lost when a map is deleted, in one sentence. */
function deleteText(name: string, lines: number): string {
    if (lines === 0) return `Se borrará el mapa «${name}», que no tiene líneas.`

    return lines === 1
        ? `Se borrarán el mapa «${name}» y su única línea.`
        : `Se borrarán el mapa «${name}» y sus ${lines} líneas.`
}

function MapFacts({ map }: { readonly map: TransportMap }) {
    const { countries } = useGeoOptions()

    return (
        <dl className={styles.facts}>
            <dt>País</dt><dd>{countryText(map.country, countries) || '—'}</dd>
            <dt>Zona horaria</dt><dd>{map.timezone}</dd>
            <dt>Web</dt><dd>{map.website ? <a href={map.website} rel="noreferrer noopener">{map.website}</a> : '—'}</dd>
            <dt>Origen</dt><dd>{map.provider} · {map.externalId}</dd>
            <dt>Actualizado</dt><dd>{displayDate(map.lastUpdatedAt)}</dd>
        </dl>
    )
}

interface MapEditorProps {
    readonly map: TransportMap
    readonly onCancel: () => void
    readonly onSaved: () => void
}

function MapEditor({ map, onCancel, onSaved }: MapEditorProps) {
    const { countries, zones } = useGeoOptions()
    const [conflict, setConflict] = useState(false)
    const defaults = {
        provider: map.provider,
        externalId: map.externalId,
        name: map.name,
        timezone: map.timezone,
        country: countryText(map.country, countries),
        website: map.website ?? '',
    }

    return (
        <Form
            label="Guardar datos"
            actionsClassName={styles.formActions}
            secondary={<Button onClick={onCancel}>Cancelar</Button>}
            onSubmit={async data => {
                setConflict(false)
                await networkApi.updateMap(map.id, readMap(mapValues(data), countries, zones)).catch((error: unknown) => {
                    setConflict(isOriginConflict(error))
                    throw error
                })
                notifySuccess('Mapa actualizado.')
                onSaved()
            }}
        >
            <MapFields defaults={defaults} lockOrigin originConflict={conflict} />
        </Form>
    )
}

interface LinesSectionProps {
    readonly map: TransportMap
    readonly onSaved: () => void
}

/** The table of lines with its filter and the panel to create or edit one. */
function LinesSection({ map, onSaved }: LinesSectionProps) {
    const [filter, setFilter] = useState('')
    const [panel, setPanel] = useState<Panel>()
    const [unsaved, setUnsaved] = useState(false)
    /** Where to go once it is confirmed that what was typed in the panel is lost. */
    const [leaving, setLeaving] = useState<{ readonly to: Panel }>()
    const [removing, setRemoving] = useState<NetworkLine>()
    const shown = matching(map.lines, filter)

    /** Opens another line in the panel, or closes it, asking first if there is something to lose. */
    function leave(to?: Panel) {
        if (unsaved && !(to && to.line?.id === panel?.line?.id)) setLeaving({ to })
        else setPanel(to)
    }

    function saved(keepOpen: boolean) {
        if (!keepOpen) setPanel(undefined)
        onSaved()
    }

    return (
        <div className={classNames(styles.linesLayout, panel && styles.withPanel)}>
            <Card flush as="section">
                <div className={`${shared.split} ${incidences.heading}`}>
                    <h2>Líneas ({map.lines.length})</h2>
                    <Button variant="primary" onClick={() => leave({})}>Nueva línea</Button>
                </div>

                {map.lines.length === 0 ? (
                    <div className={incidences.empty}>
                        <h3>Este mapa no tiene líneas todavía</h3>
                        <Button variant="primary" onClick={() => leave({})}>Añadir línea</Button>
                    </div>
                ) : (
                    <>
                        <div className={styles.tools}>
                            <div className={styles.filter}>
                                <Field label="Filtrar las líneas">
                                    <input type="search" value={filter} placeholder="Nombre, identificador o tipo" onChange={event => setFilter(event.target.value)} />
                                </Field>
                            </div>
                        </div>

                        {shown.length > 0
                            ? <LinesTable lines={shown} activeId={panel?.line?.id} onEdit={line => leave({ line })} onDelete={setRemoving} />
                            : <div className={incidences.empty}><h3>Ninguna línea coincide con «{filter.trim()}»</h3></div>}
                    </>
                )}
            </Card>

            {panel && (
                <LineEditorPanel
                    key={panel.line?.id ?? 'new'}
                    mapId={map.id}
                    mapName={map.name}
                    line={panel.line}
                    onDirty={setUnsaved}
                    onClose={() => leave()}
                    onSaved={saved}
                />
            )}

            {leaving && (
                <ConfirmDialog
                    title="¿Descartar los cambios?"
                    confirmLabel="Descartar"
                    onCancel={() => setLeaving(undefined)}
                    onConfirm={async () => {
                        setLeaving(undefined)
                        setPanel(leaving.to)
                    }}
                >
                    <p>Lo que has escrito en esta línea no se ha guardado y se perderá.</p>
                </ConfirmDialog>
            )}

            {removing && (
                <ConfirmDialog
                    title={`Borrar la línea ${removing.shortName}`}
                    confirmLabel="Borrar línea"
                    onCancel={() => setRemoving(undefined)}
                    onConfirm={async () => {
                        await networkApi.deleteLine(map.id, removing.id)
                        notifySuccess('Línea borrada.')
                        setRemoving(undefined)
                        // The panel cannot stay on a line that no longer exists.
                        if (panel?.line?.id === removing.id) setPanel(undefined)
                        onSaved()
                    }}
                >
                    <p>Se borrará la línea «{removing.shortName}» de {map.name}.</p>
                    <p>Quien tenga esta línea en sus alertas o en incidencias ya publicadas dejará de ver su nombre.</p>
                </ConfirmDialog>
            )}
        </div>
    )
}

/** Data of a map and its lines, with everything needed to edit or delete them. */
export function MapDetail({ id }: { readonly id: string }) {
    const navigate = useNavigate()
    const detail = useMap(id)
    const [editing, setEditing] = useState(false)
    const [deleting, setDeleting] = useState(false)
    const map = detail.data

    if (detail.error) {
        return (
            <div className={shared.stack}>
                <AdminNav />
                <Retry error={detail.error} retry={detail.reload} />
            </div>
        )
    }

    if (!map) {
        return (
            <div className={shared.stack}>
                <AdminNav />
                <Loading label="Cargando el mapa…">
                    <CardSkeleton lines={4} />
                    <TableRowsSkeleton rows={4} />
                </Loading>
            </div>
        )
    }

    return (
        <div className={shared.stack}>
            <AdminNav />

            <Heading
                title={map.name}
                actions={(
                    <>
                        {!editing && <Button onClick={() => setEditing(true)}>Editar datos</Button>}
                        <Button variant="danger" onClick={() => setDeleting(true)}>Borrar mapa</Button>
                    </>
                )}
            >
                Datos del mapa y sus líneas.
            </Heading>

            <Card as="section">
                <h2>Datos del mapa</h2>
                {editing
                    ? <MapEditor map={map} onCancel={() => setEditing(false)} onSaved={() => { setEditing(false); detail.reload() }} />
                    : <MapFacts map={map} />}
            </Card>

            <LinesSection map={map} onSaved={detail.reload} />

            <Card as="section">
                <h2>Imagen y logos</h2>
                <p className={styles.reserved}>
                    Próximamente: sube el esquema del mapa en SVG y los logos del mapa y de sus líneas.
                </p>
            </Card>

            {deleting && (
                <ConfirmDialog
                    title="Borrar el mapa"
                    confirmLabel="Borrar mapa"
                    requireText={map.name}
                    onCancel={() => setDeleting(false)}
                    onConfirm={async () => {
                        await networkApi.deleteMap(map.id)
                        notifySuccess('Mapa borrado.')
                        navigate('/admin/mapas')
                    }}
                >
                    <p>{deleteText(map.name, map.lines.length)}</p>
                    <p>Quien tenga alertas o incidencias de estas líneas dejará de ver sus nombres.</p>
                </ConfirmDialog>
            )}
        </div>
    )
}
