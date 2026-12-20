import { useRef, useState } from 'react'
import { useNavigate } from 'react-router'

import { networkApi, notifySuccess } from '../../api'
import { Form } from '../../components/Form'
import { Heading } from '../../components/Heading'
import { Button } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { EMPTY_LINE, isUuid, readLine, readMap } from '../../model'
import shared from '../../styles/shared.module.css'
import { AdminNav } from './AdminNav'
import { LineFields } from './LineFields'
import { MapFields } from './MapFields'
import { emptyMapDefaults, isOriginConflict, mapValues, useGeoOptions } from './geo'
import styles from './Admin.module.css'

import type { LineValues } from '../../model'

interface Row {
    readonly key: number
    readonly values: LineValues
}

/** Crea un mapa y, si se quiere, varias líneas de una vez. */
export function MapCreate() {
    const navigate = useNavigate()
    const { countries, zones } = useGeoOptions()
    const [defaults] = useState(emptyMapDefaults)
    const [lines, setLines] = useState<Row[]>([])
    const [conflict, setConflict] = useState(false)
    const nextKey = useRef(0)

    function change(key: number, values: LineValues) {
        setLines(current => current.map(row => (row.key === key ? { key, values } : row)))
    }

    function add() {
        nextKey.current += 1
        setLines(current => [...current, { key: nextKey.current, values: { ...EMPTY_LINE } }])
    }

    return (
        <div className={shared.stack}>
            <AdminNav />

            <Heading title="Nuevo mapa">Define el mapa y, si quieres, sus primeras líneas. Podrás añadir más después.</Heading>

            <Card as="section">
                <Form label="Crear mapa" onSubmit={async data => {
                    const metadata = readMap(mapValues(data), countries, zones)
                    const initial = lines.map(row => readLine(row.values))

                    setConflict(false)

                    const id = await networkApi.createMap(metadata, initial).catch((error: unknown) => {
                        setConflict(isOriginConflict(error))
                        throw error
                    })

                    notifySuccess('Mapa creado.')
                    navigate(isUuid(id) ? `/admin/mapas/${id}` : '/admin/mapas')
                }}>
                    <MapFields defaults={defaults} originConflict={conflict} />

                    <fieldset className={shared.block}>
                        <legend>Líneas iniciales (opcional)</legend>

                        {lines.map((row, index) => (
                            <div className={styles.initialLine} key={row.key}>
                                <div className={styles.initialHead}>
                                    <h2>Línea {index + 1}</h2>
                                    <Button compact onClick={() => setLines(current => current.filter(item => item.key !== row.key))}>
                                        Quitar línea {index + 1}
                                    </Button>
                                </div>
                                <LineFields values={row.values} onChange={values => change(row.key, values)} />
                            </div>
                        ))}

                        <Button onClick={add}>Añadir una línea</Button>
                    </fieldset>
                </Form>
            </Card>
        </div>
    )
}
