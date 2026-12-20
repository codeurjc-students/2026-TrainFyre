import 'maplibre-gl/dist/maplibre-gl.css'
import * as maplibregl from 'maplibre-gl'
import workerUrl from 'maplibre-gl/dist/maplibre-gl-worker.mjs?worker&url'
import { Protocol } from 'pmtiles'
import { useEffect, useEffectEvent, useMemo, useRef, useState } from 'react'
import { createRoot } from 'react-dom/client'

import { ATTRIBUTION, declutter, decorate, hoverFilter, isCovered, LINE_LAYERS, LINES_SOURCE, linesExtent, MADRID_COVERAGE, mapExtent, mapStyle, platesOf, selectedFilter } from '../../model'
import { MapPlate } from './MapPlate'
import styles from './NetworkMap.module.css'

import type { GeoJSONSource, Map as MapLibreMap, MapLayerMouseEvent, Marker } from 'maplibre-gl'
import type { Root } from 'react-dom/client'
import type { LineFeatureCollection, LineStatus, MapBounds, Plate } from '../../model'

interface NetworkMapProps {
    readonly name: string
    readonly geometry: LineFeatureCollection
    readonly bounds?: MapBounds | null
    readonly statuses: LineStatus[]
    /** Líneas del usuario. */
    readonly mine: ReadonlySet<number>
    /** Aún no se conoce el estado de las líneas: todas se dibujan igual y sin placas. */
    readonly neutral: boolean
    /** Las líneas que se están mirando: una elegida en el mapa o todas las de una incidencia. */
    readonly selectedIds: readonly number[]
    readonly onSelect: (lineIds: readonly number[]) => void
    /** Los elementos que flotan sobre el mapa (por su id): las placas no se ponen debajo de ellos. */
    readonly coveredBy?: readonly string[]
    /** Espacio que tapan los paneles flotantes, para que el encuadre no quede debajo de ellos. */
    readonly inset?: { readonly top: number; readonly right: number; readonly bottom: number; readonly left: number }
}

const NOTHING: readonly string[] = []
const NO_INSET = { top: 0, right: 0, bottom: 0, left: 0 }
const FIT_MARGIN = 32
const MAX_FIT_ZOOM = 15
const MAX_ZOOM = 17
/** Desde este zoom la pista de "acerca" sobra: a esa escala ya se ven las líneas de una en una. */
const HINT_UNTIL_ZOOM = 14
const SPANISH = {
    'NavigationControl.ZoomIn': 'Acercar',
    'NavigationControl.ZoomOut': 'Alejar',
    'AttributionControl.ToggleAttribution': 'Mostrar la atribución del mapa',
    'AttributionControl.MapFeedback': 'Comentarios sobre el mapa',
}

const CANVAS_LABEL = 'Mapa interactivo. Flechas para moverlo, más y menos para acercar.'

let ready = false

/**
 * Prepara MapLibre una sola vez: el protocolo que lee los ficheros PMTiles y el trabajador que dibuja, que se
 * empaqueta con la aplicación (con la política de seguridad de la página no puede venir de otro sitio).
 */
function ensureMapLibre() {
    if (ready) return

    maplibregl.addProtocol('pmtiles', new Protocol().tile)
    maplibregl.setWorkerUrl(workerUrl)
    ready = true
}

function reducedMotion(): boolean {
    return globalThis.matchMedia?.('(prefers-reduced-motion: reduce)').matches ?? false
}

/**
 * El mapa de la red: las líneas con su trazado real sobre un mapa base que sirve el propio servidor. Las líneas
 * del viajero y las afectadas destacan y llevan placa; el resto se retira. Se carga bajo demanda (MapLibre pesa).
 */
export default function NetworkMap({ name, geometry, bounds, statuses, mine, neutral, selectedIds, onSelect, coveredBy = NOTHING, inset = NO_INSET }: NetworkMapProps) {
    const container = useRef<HTMLDivElement>(null)
    const mapRef = useRef<MapLibreMap | null>(null)
    const [loaded, setLoaded] = useState(false)
    // Cambia cada vez que el mapa se mueve: las placas que caben dependen del encuadre.
    const [view, setView] = useState(0)
    const [zoom, setZoom] = useState(0)
    // El viajero ya acercó el mapa por su cuenta: la pista de acercar sobra.
    const [zoomed, setZoomed] = useState(false)
    const [shown, setShown] = useState<Plate[]>([])
    const markers = useRef<{ marker: Marker; root: Root }[]>([])
    const decorated = useMemo(() => decorate(geometry, statuses, mine, neutral), [geometry, statuses, mine, neutral])
    const plates = useMemo(() => platesOf(decorated), [decorated])
    const select = useEffectEvent(onSelect)
    const chosen = useEffectEvent(() => selectedIds.length > 0)

    // La línea bajo el puntero se resalta entera; entre cientos de líneas iguales es lo que permite seguir una.
    const hovered = useRef<number | undefined>(undefined)
    const hover = useEffectEvent((lineId: number | undefined) => {
        if (hovered.current === lineId || !mapRef.current) return

        hovered.current = lineId
        mapRef.current.setFilter(LINE_LAYERS.hoverCasing, hoverFilter(lineId))
        mapRef.current.setFilter(LINE_LAYERS.hover, hoverFilter(lineId))
    })

    const fit = useEffectEvent((extent: ReturnType<typeof mapExtent>) => {
        if (!extent || !mapRef.current) return

        mapRef.current.fitBounds([extent[0], extent[1]] as [[number, number], [number, number]], {
            padding: {
                top: inset.top + FIT_MARGIN,
                right: inset.right + FIT_MARGIN,
                bottom: inset.bottom + FIT_MARGIN,
                left: inset.left + FIT_MARGIN,
            },
            maxZoom: MAX_FIT_ZOOM,
            duration: reducedMotion() ? 0 : 600,
        })
    })

    // El mapa se crea una vez; todo lo demás lo actualizan los otros efectos.
    useEffect(() => {
        if (!container.current) return

        ensureMapLibre()
        const map = new maplibregl.Map({
            container: container.current,
            // El mapa toma el tema del dispositivo al crearse; si cambia con la página abierta, se ve al recargar.
            style: mapStyle(globalThis.location.origin, globalThis.matchMedia?.('(prefers-color-scheme: dark)').matches ?? false),
            attributionControl: false,
            maxZoom: MAX_ZOOM,
            dragRotate: false,
            pitchWithRotate: false,
            touchPitch: false,
            locale: SPANISH,
        })

        map.touchZoomRotate.disableRotation()
        // El lienzo trae su propia etiqueta en inglés: se sustituye por una en español que dice cómo moverlo.
        map.getCanvas().setAttribute('aria-label', CANVAS_LABEL)
        map.addControl(new maplibregl.NavigationControl({ showCompass: false }), 'bottom-left')
        // La atribución va con el zoom, a la izquierda: a la derecha la taparían los paneles flotantes.
        map.addControl(new maplibregl.AttributionControl({ compact: true, customAttribution: ATTRIBUTION }), 'bottom-left')
        map.on('click', LINE_LAYERS.hit, (event: MapLayerMouseEvent) => {
            const lineId = Number(event.features?.[0]?.properties?.lineId)

            if (Number.isFinite(lineId)) select([lineId])
        })
        map.on('mousemove', LINE_LAYERS.hit, (event: MapLayerMouseEvent) => {
            const lineId = Number(event.features?.[0]?.properties?.lineId)

            map.getCanvas().style.cursor = 'pointer'
            hover(Number.isFinite(lineId) ? lineId : undefined)
        })
        map.on('mouseleave', LINE_LAYERS.hit, () => {
            map.getCanvas().style.cursor = ''
            hover(undefined)
        })
        // Sin el fichero del mapa base (aún no generado) el mapa sigue dibujando las líneas: no es un fallo.
        map.on('error', () => undefined)
        map.on('zoomstart', (event: { originalEvent?: unknown }) => {
            if (event.originalEvent) setZoomed(true)
        })
        // Solo cuenta el zoom que hace el viajero (rueda, pellizco o botones), no el encuadre automático.
        map.on('zoomstart', (event: { originalEvent?: unknown }) => {
            if (event.originalEvent) setZoomed(true)
        })
        map.on('moveend', () => {
            setZoom(map.getZoom())
            setView(count => count + 1)
        })
        map.once('load', () => setLoaded(true))
        mapRef.current = map

        return () => {
            markers.current.forEach(({ marker, root }) => {
                marker.remove()
                queueMicrotask(() => root.unmount())
            })
            markers.current = []
            map.remove()
            mapRef.current = null
        }
    }, [])

    // Los trazados.
    useEffect(() => {
        const source = loaded ? mapRef.current?.getSource(LINES_SOURCE) as GeoJSONSource | undefined : undefined

        source?.setData(decorated as never)
    }, [loaded, decorated])

    // Las líneas elegidas: se resaltan y el mapa se encuadra en ellas.
    useEffect(() => {
        if (!loaded) return

        mapRef.current?.setFilter(LINE_LAYERS.selected, selectedFilter(selectedIds))
        mapRef.current?.setFilter(LINE_LAYERS.selectedLine, selectedFilter(selectedIds))

        const chosen = geometry.features.filter(candidate => selectedIds.includes(candidate.properties.lineId))

        if (chosen.length > 0) fit(linesExtent(chosen))
    }, [loaded, selectedIds, geometry])

    // El encuadre del mapa entero, al cambiar de mapa. Si cabe en lo que cubre el mapa base, no se deja salir de
    // ahí: fuera solo hay un mundo borroso y el corte con el detalle se vería.
    useEffect(() => {
        if (!loaded) return

        const extent = mapExtent(bounds, geometry)

        mapRef.current?.setMaxBounds(isCovered(extent) ? MADRID_COVERAGE as never : null)
        // Si el mapa se abre con una línea ya elegida (el móvil lo despliega al pulsar «Ver en el mapa»), se queda en ella.
        if (!chosen()) fit(extent)
    }, [loaded, bounds, geometry])

    // Las placas que caben sin taparse en este encuadre y fuera de los paneles que flotan encima.
    useEffect(() => {
        const map = mapRef.current

        if (!map || !loaded) return

        const { clientWidth, clientHeight } = map.getContainer()
        const area = { left: inset.left, top: inset.top, right: clientWidth - inset.right, bottom: clientHeight - inset.bottom }

        const origin = map.getContainer().getBoundingClientRect()
        const avoid = coveredBy.flatMap(id => {
            const rect = document.getElementById(id)?.getBoundingClientRect()

            return rect ? [{ left: rect.left - origin.left, top: rect.top - origin.top, right: rect.right - origin.left, bottom: rect.bottom - origin.top }] : []
        })

        setShown(declutter(plates, anchor => map.project([...anchor]), new Set(selectedIds), { area, avoid }))
    }, [loaded, plates, selectedIds, view, inset, coveredBy])

    // Las placas de las líneas que destacan, como marcadores HTML (llevan texto, foco y nombre accesible).
    useEffect(() => {
        const map = mapRef.current

        if (!map || !loaded) return

        const created = shown.map(plate => {
            const element = document.createElement('div')
            const root = createRoot(element)
            const marker = new maplibregl.Marker({ element, anchor: 'center' }).setLngLat([...plate.anchor]).addTo(map)

            root.render(<MapPlate plate={plate} selected={selectedIds.includes(plate.lineId)} onSelect={lineId => select([lineId])} />)

            return { marker, root }
        })

        markers.current = created

        return () => {
            created.forEach(({ marker, root }) => {
                marker.remove()
                queueMicrotask(() => root.unmount())
            })
        }
    }, [loaded, shown, selectedIds])

    const hidden = plates.length - shown.length

    return (
        <>
            <section
                ref={container}
                id="mapa"
                className={styles.map}
                aria-label={`Mapa de ${name}. Las líneas y su estado también están en los paneles.`}
            />
            {loaded && hidden > 0 && !zoomed && zoom < HINT_UNTIL_ZOOM && (
                <output className={styles.hint} style={{ right: `${inset.right + FIT_MARGIN}px` }}>
                    Acerca el mapa para ver más placas de línea.
                </output>
            )}
        </>
    )
}
