import { useId, useRef, useState } from 'react'
import { Link, useSearchParams } from 'react-router'

import { Heading } from '../components/Heading'
import { LineSearch } from '../components/LineSearch'
import { MapCatalog } from '../components/MapCatalog'
import { MapSearch } from '../components/MapSearch'
import { MapStatus } from '../components/MapStatus'
import { ChoiceSwitch } from '../components/statistics/ChoiceSwitch'
import { Button } from '../components/ui/Button'
import { Card } from '../components/ui/Card'
import { lineOf, useChosenMap } from '../hooks/useChosenMap'
import { useMap } from '../hooks/useMapCatalog'
import { useLatestPeriod, usePunctuality } from '../hooks/useStatistics'
import { rememberedMap } from '../lib/browser'
import { boxAddress, boxCode, boxHeight, boxTitle, boxTypeOf, guideParams, offeredKinds, readBoxOptions, readLineAddress } from '../model'
import styles from './BoxGuide.module.css'

import type { ReactNode } from 'react'
import type { BoxChoice, BoxKind, NetworkLine, TransportMap } from '../model'

const PERIODS = [
    { value: 'WEEK', label: 'Última semana' },
    { value: 'MONTH', label: 'Último mes' },
] as const

const THEMES = [
    { value: 'reader', label: 'Automático' },
    { value: 'light', label: 'Claro' },
    { value: 'dark', label: 'Oscuro' },
] as const

const COPIED = 'Código copiado. Ya puedes pegarlo en tu web.'
const NOT_COPIED = 'No se ha podido copiar. El código está seleccionado: cópialo tú.'

function Step({ title, children }: { readonly title: string, readonly children: ReactNode }) {
    const id = useId()

    return (
        <section className={styles.step} aria-labelledby={id}>
            <h2 id={id}>{title}</h2>
            {children}
        </section>
    )
}

interface ChoiceProps<T extends string> {
    readonly label: string
    readonly options: readonly { readonly value: T, readonly label: string }[]
    readonly value: T
    readonly hint: string
    readonly onChange: (value: T) => void
}

/** One of the things to choose, with its name and what it means. */
function Choice<T extends string>({ label, options, value, hint, onChange }: ChoiceProps<T>) {
    return (
        <div className={styles.option}>
            <h3 className={styles.label}>{label}</h3>
            <ChoiceSwitch label={label} name={label} options={options} value={value} onChange={onChange} />
            <p className={styles.hint}>{hint}</p>
        </div>
    )
}

interface OptionsProps {
    readonly choice: BoxChoice
    readonly kinds: readonly BoxKind[]
    readonly onChange: (changes: Partial<BoxChoice>) => void
}

function Options({ choice: { kind, period = 'MONTH', theme }, kinds, onChange }: OptionsProps) {
    return (
        <>
            <Choice label="Recuadro" options={kinds.map(offered => ({ value: offered, label: boxTypeOf(offered).title }))} value={kind} hint={boxTypeOf(kind).hint} onChange={chosen => onChange({ kind: chosen })} />
            {boxTypeOf(kind).ofPeriod && (
                <Choice label="Periodo" options={PERIODS} value={period} hint="Siempre los últimos que han terminado: al empezar otro, cambia solo." onChange={chosen => onChange({ period: chosen })} />
            )}
            <Choice label="Colores" options={THEMES} value={theme ?? 'reader'} hint="En automático, cada lector lo ve claro u oscuro según su dispositivo." onChange={chosen => onChange({ theme: chosen === 'reader' ? undefined : chosen })} />
        </>
    )
}

/** The code of the chosen box, to copy it whole with a button or by hand. */
function Code({ code }: { readonly code: string }) {
    const field = useRef<HTMLTextAreaElement>(null)
    /** What was said of a code; with another one it is not true any more. */
    const [said, setSaid] = useState({ code: '', message: '' })

    async function copy() {
        try {
            await navigator.clipboard.writeText(code)
            setSaid({ code, message: COPIED })
        } catch {
            field.current?.select()
            setSaid({ code, message: NOT_COPIED })
        }
    }

    return (
        <>
            <textarea ref={field} className={styles.code} aria-label="Código para tu web" value={code} rows={6} readOnly spellCheck={false} onFocus={event => event.target.select()} />
            <Button variant="primary" onClick={() => void copy()}>Copiar el código</Button>
            <output className={styles.said}>{said.code === code && said.message}</output>
        </>
    )
}

/** The box as the other web will have it: it is the same address and the same size. */
function Preview({ choice }: { readonly choice: BoxChoice }) {
    return (
        <section className={styles.preview} aria-label="Así se verá">
            <h2>Así se verá</h2>
            <iframe src={boxAddress(choice)} title={boxTitle(choice)} height={boxHeight(choice)} className={styles.frame} />
        </section>
    )
}

/** How to paste it and what whoever has a web asks before doing it. */
function Help() {
    return (
        <>
            <Step title="3. Pégalo en tu web">
                <ul>
                    <li><strong>WordPress:</strong> en el editor, añade un bloque «HTML personalizado», pega el código y publica.</li>
                    <li><strong>Wix, Squarespace, Google Sites y similares:</strong> busca la opción de insertar o incrustar código HTML.</li>
                    <li><strong>Tu propio HTML:</strong> pégalo donde quieras que aparezca.</li>
                </ul>
            </Step>

            <Step title="Dudas frecuentes">
                <dl className={styles.questions}>
                    <dt>¿Tengo que actualizarlo yo?</dt>
                    <dd>No. Los datos son siempre los de TrainFyre y se renuevan solos mientras alguien mira la página.</dd>
                    <dt>¿Cuesta algo o hay que pedir permiso?</dt>
                    <dd>No. Es gratis y cualquiera puede usarlo.</dd>
                    <dt>¿Qué sabe TrainFyre de mis lectores?</dt>
                    <dd>El recuadro no usa cookies ni herramientas que sigan a nadie. Más en <Link to="/privacidad">Privacidad</Link>.</dd>
                    <dt>¿Y si se ve cortado?</dt>
                    <dd>Sube el número que va detrás de <code>height</code>. En columnas muy estrechas hace falta algo más de alto.</dd>
                </dl>
            </Step>
        </>
    )
}

/** What is shown instead of a box that the chosen line or map does not have. */
const SUBSTITUTE: BoxKind = 'resumen'

/** The boxes that can be chosen. Until it is known how they arrive, the one that is already chosen stays. */
function useOfferedKinds(map: TransportMap | undefined, line: NetworkLine | undefined, chosen: BoxKind): BoxKind[] {
    const { query } = useLatestPeriod(map?.id, line?.id, 'MONTH')
    const { data } = usePunctuality(query)
    const arrivals = data ? data.whole.onTimePercentage !== null : boxTypeOf(chosen).needsArrivals === true

    return offeredKinds({ ofLine: line !== undefined, arrivals })
}

/**
 * How to show TrainFyre in another web, in three steps: choose, copy and paste. What is chosen is in the address, so
 * that the page of a line and the statistics can bring here with their box already chosen.
 */
export function BoxGuide() {
    const [params, setParams] = useSearchParams()
    const address = readLineAddress(params)
    const [remembered] = useState(rememberedMap)
    const { catalog, maps, current } = useChosenMap(address ? undefined : remembered, address)
    const detail = useMap(current?.id)
    const map = detail.data
    const line = lineOf(map, address)
    const options = readBoxOptions(params)
    const kinds = useOfferedKinds(map, line, options.kind)
    const kind = kinds.includes(options.kind) ? options.kind : SUBSTITUTE
    const choice: BoxChoice | undefined = map && { ...options, kind, map, line }

    function choose(changes: Pick<BoxChoice, 'map'> & Partial<BoxChoice>) {
        setParams(guideParams({ ...options, ...changes }), { replace: true })
    }

    return (
        <>
            <Heading title="Pon TrainFyre en tu web">
                Enseña a tus lectores cómo va una línea o toda una red, y qué le ha pasado. Es gratis, se actualiza solo y basta con copiar y pegar.
            </Heading>

            <div className={styles.layout}>
                <div className={styles.choose}><Card>
                    <Step title="1. Elige qué enseñar">
                        <MapCatalog catalog={{ ...catalog, data: maps }}>
                            {(found, loadingMore) => (
                                <MapSearch
                                    label="Mapa"
                                    maps={found}
                                    loadingMore={loadingMore}
                                    selectedId={current?.id}
                                    onSelect={chosen => chosen && choose({ map: chosen })}
                                />
                            )}
                        </MapCatalog>
                        <MapStatus mapId={current?.id} resource={detail} />
                        {map && map.lines.length > 0 && (
                            <LineSearch
                                lines={map.lines}
                                lineId={line?.id}
                                onLine={id => choose({ map, line: map.lines.find(candidate => candidate.id === id) })}
                            />
                        )}
                        {choice && <Options choice={choice} kinds={kinds} onChange={changes => choose({ ...choice, ...changes })} />}
                    </Step>

                </Card></div>

                {choice && <Preview choice={choice} />}

                <div className={styles.use}><Card>
                    {choice && <Step title="2. Copia el código"><Code code={boxCode(choice, location.origin)} /></Step>}
                    <Help />
                </Card></div>
            </div>
        </>
    )
}
