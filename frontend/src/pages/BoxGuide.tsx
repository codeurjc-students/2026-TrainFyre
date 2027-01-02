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
import { rememberedMap } from '../lib/browser'
import { addressParams, boxAddress, boxCode, boxHeight, boxTitle, readLineAddress } from '../model'
import styles from './BoxGuide.module.css'

import type { ReactNode } from 'react'
import type { BoxChoice, BoxTheme } from '../model'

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

/**
 * How to show TrainFyre in another web, in three steps: choose, copy and paste. What is chosen is in the address, so
 * that the page of a line can bring here with that line already chosen.
 */
export function BoxGuide() {
    const [params, setParams] = useSearchParams()
    const address = readLineAddress(params)
    const [remembered] = useState(rememberedMap)
    const { catalog, maps, current } = useChosenMap(address ? undefined : remembered, address)
    const detail = useMap(current?.id)
    const map = detail.data
    const line = lineOf(map, address)
    const [theme, setTheme] = useState<BoxTheme | 'reader'>('reader')
    const choice: BoxChoice | undefined = map && { kind: 'estado', map, line, theme: theme === 'reader' ? undefined : theme }

    return (
        <>
            <Heading title="Pon TrainFyre en tu web">
                Enseña a tus lectores el estado de una línea o de toda una red. Es gratis, se actualiza solo y basta con copiar y pegar.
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
                                    onSelect={chosen => chosen && setParams(addressParams(chosen), { replace: true })}
                                />
                            )}
                        </MapCatalog>
                        <MapStatus mapId={current?.id} resource={detail} />
                        {map && map.lines.length > 0 && (
                            <LineSearch
                                lines={map.lines}
                                lineId={line?.id}
                                onLine={id => setParams(addressParams(map, map.lines.find(candidate => candidate.id === id)), { replace: true })}
                            />
                        )}
                        <h3 className={styles.label}>Colores</h3>
                        <ChoiceSwitch label="Colores" name="colores" options={THEMES} value={theme} onChange={setTheme} />
                        <p className={styles.hint}>En automático, cada lector lo ve claro u oscuro según su dispositivo.</p>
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
