import { useId, useMemo, useState } from 'react'

import { Field } from '../../components/Field'
import { Notice } from '../../components/Notice'
import { Button } from '../../components/ui/Button'
import { countryLabel, findCountry, orderZones, zonesForCountry } from '../../model'
import shared from '../../styles/shared.module.css'
import { useGeoOptions } from './geo'

import type { MapDefaults } from './geo'

interface MapFieldsProps {
    readonly defaults: MapDefaults
    /** Al editar, el origen queda en solo lectura hasta que se pide cambiarlo. */
    readonly lockOrigin?: boolean
    /** El servidor dijo que ya existe un mapa con este origen: se marcan los dos campos. */
    readonly originConflict?: boolean
}

/**
 * Los campos de los datos de un mapa. Los nombres de los campos son `provider`, `externalId`, `name`,
 * `timezone`, `country` y `website`; el formulario que los contiene los lee con `FormData`.
 */
export function MapFields({ defaults, lockOrigin = false, originConflict = false }: MapFieldsProps) {
    const { countries, zones } = useGeoOptions()
    const base = useId()
    const [unlocked, setUnlocked] = useState(!lockOrigin)
    const readOnly = !unlocked
    const [countryText, setCountryText] = useState(defaults.country)
    const country = findCountry(countryText, countries)
    const countryZones = useMemo(() => (country ? zonesForCountry(country.code) : []), [country])
    const orderedZones = useMemo(() => orderZones(zones, countryZones), [zones, countryZones])

    return (
        <>
            <Field label="Nombre">
                <input name="name" required maxLength={255} defaultValue={defaults.name} />
            </Field>

            <div className={shared.formGrid}>
                <Field label="País" hint="Escribe el nombre o el código y elige de la lista. Es opcional.">
                    <input name="country" list={`${base}-countries`} autoComplete="off" defaultValue={defaults.country} onChange={event => setCountryText(event.target.value)} />
                    <datalist id={`${base}-countries`}>
                        {countries.map(option => (
                            <option key={option.code} value={countryLabel(option)} />
                        ))}
                    </datalist>
                </Field>

                <Field label="Zona horaria" hint={countryZones.length > 0 && country ? `Primero, las zonas de ${country.name}.` : 'Por ejemplo Europe/Madrid. Se ha sugerido la de tu navegador.'}>
                    <input name="timezone" required list={`${base}-zones`} autoComplete="off" defaultValue={defaults.timezone} />
                    <datalist id={`${base}-zones`}>
                        {orderedZones.map(zone => <option key={zone} value={zone} />)}
                    </datalist>
                </Field>
            </div>

            <Field label="Web" hint="Opcional. Debe empezar por http:// o https://.">
                <input name="website" type="url" maxLength={2048} defaultValue={defaults.website} />
            </Field>

            <fieldset className={shared.block}>
                <legend>Origen del mapa</legend>
                <p className={`${shared.muted} ${shared.small}`}>
                    Cómo nombra este mapa tu fuente de datos. Las incidencias lo usan para encontrarlo.
                </p>

                <div className={shared.formGrid}>
                    <Field label="Proveedor">
                        <input name="provider" required maxLength={255} readOnly={readOnly} aria-invalid={originConflict || undefined} defaultValue={defaults.provider} />
                    </Field>
                    <Field label="Identificador del mapa" hint={originConflict ? 'Ya hay un mapa con este origen. Cambia el proveedor o el identificador.' : undefined}>
                        <input name="externalId" required maxLength={255} readOnly={readOnly} aria-invalid={originConflict || undefined} defaultValue={defaults.externalId} />
                    </Field>
                </div>

                {readOnly && (
                    <Button compact onClick={() => setUnlocked(true)}>Cambiar origen (avanzado)</Button>
                )}

                {lockOrigin && unlocked && (
                    <Notice>Las incidencias y las suscripciones que apuntan a este origen dejarán de encontrarlo.</Notice>
                )}
            </fieldset>
        </>
    )
}
