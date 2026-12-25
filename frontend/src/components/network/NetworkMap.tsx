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
    /** Lines of the user. */
    readonly mine: ReadonlySet<number>
    /** The status of the lines is not known yet: all of them are drawn the same and without plates. */
    readonly neutral: boolean
    /** The lines being looked at: one chosen on the map or all the ones of an incidence. */
    readonly selectedIds: readonly number[]
    readonly onSelect: (lineIds: readonly number[]) => void
    /** The cards (by their id) that float over the left of the map: neither the framing nor the plates end up under them. */
    readonly coveredBy?: readonly string[]
    /** Space covered by the floating panels, so that the framing does not end up under them. */
    readonly inset?: { readonly top: number; readonly right: number; readonly bottom: number; readonly left: number }
    /** The map is one more part of a page that scrolls: one finger, or the wheel, moves the page and not the map. */
    readonly sharesScroll: boolean
}

const NOTHING: readonly string[] = []
const NO_INSET = { top: 0, right: 0, bottom: 0, left: 0 }
const FIT_MARGIN = 32
const MAX_FIT_ZOOM = 15
const MAX_ZOOM = 17
/** From this zoom on the "zoom in" hint is not needed: at that scale the lines are already seen one by one. */
const HINT_UNTIL_ZOOM = 14
const SPANISH = {
    'NavigationControl.ZoomIn': 'Acercar',
    'NavigationControl.ZoomOut': 'Alejar',
    'AttributionControl.ToggleAttribution': 'Mostrar la atribución del mapa',
    'AttributionControl.MapFeedback': 'Comentarios sobre el mapa',
    'CooperativeGesturesHandler.MobileHelpText': 'Usa dos dedos para mover el mapa',
    'CooperativeGesturesHandler.WindowsHelpText': 'Usa Ctrl y la rueda para acercar el mapa',
    'CooperativeGesturesHandler.MacHelpText': 'Usa ⌘ y la rueda para acercar el mapa',
}

const CANVAS_LABEL = 'Mapa interactivo. Flechas para moverlo, más y menos para acercar.'

let ready = false

/**
 * Prepares MapLibre only once: the protocol that reads the PMTiles files and the worker that draws, which is bundled
 * with the application (with the security policy of the page it cannot come from anywhere else).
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

/** Where the elements that float over the map are, measured from its corner. */
function rectsOver(map: MapLibreMap, ids: readonly string[]) {
    const origin = map.getContainer().getBoundingClientRect()

    return ids.flatMap(id => {
        const rect = document.getElementById(id)?.getBoundingClientRect()

        return rect ? [{ left: rect.left - origin.left, top: rect.top - origin.top, right: rect.right - origin.left, bottom: rect.bottom - origin.top }] : []
    })
}

/**
 * The map of the network: the lines with their real path over a base map that the server itself serves. The lines of
 * the rider and the affected ones stand out and have a plate; the rest recede. It is loaded on demand (MapLibre is
 * heavy).
 */
export default function NetworkMap({ name, geometry, bounds, statuses, mine, neutral, selectedIds, onSelect, coveredBy = NOTHING, inset = NO_INSET, sharesScroll }: NetworkMapProps) {
    const container = useRef<HTMLDivElement>(null)
    const mapRef = useRef<MapLibreMap | null>(null)
    const [loaded, setLoaded] = useState(false)
    // Changes every time the map moves: the plates that fit depend on the framing.
    const [view, setView] = useState(0)
    const [zoom, setZoom] = useState(0)
    // The rider has already zoomed in: the hint to zoom in is not needed.
    const [zoomed, setZoomed] = useState(false)
    const [shown, setShown] = useState<Plate[]>([])
    const markers = useRef<{ marker: Marker; root: Root }[]>([])
    const decorated = useMemo(() => decorate(geometry, statuses, mine, neutral), [geometry, statuses, mine, neutral])
    const plates = useMemo(() => platesOf(decorated), [decorated])
    const select = useEffectEvent(onSelect)
    const chosen = useEffectEvent(() => selectedIds.length > 0)

    // The line under the pointer is highlighted whole; among hundreds of identical lines it is what lets one be
    // followed.
    const hovered = useRef<number | undefined>(undefined)
    const hover = useEffectEvent((lineId: number | undefined) => {
        if (hovered.current === lineId || !mapRef.current) return

        hovered.current = lineId
        mapRef.current.setFilter(LINE_LAYERS.hoverCasing, hoverFilter(lineId))
        mapRef.current.setFilter(LINE_LAYERS.hover, hoverFilter(lineId))
    })

    const fit = useEffectEvent((extent: ReturnType<typeof mapExtent>) => {
        if (!extent || !mapRef.current) return

        // The cards float on the left: the network is framed beside them, not under them.
        const covered = Math.max(inset.left, ...rectsOver(mapRef.current, coveredBy).map(rect => rect.right))

        mapRef.current.fitBounds([extent[0], extent[1]] as [[number, number], [number, number]], {
            padding: {
                top: inset.top + FIT_MARGIN,
                right: inset.right + FIT_MARGIN,
                bottom: inset.bottom + FIT_MARGIN,
                left: covered + FIT_MARGIN,
            },
            maxZoom: MAX_FIT_ZOOM,
            duration: reducedMotion() ? 0 : 600,
        })
    })

    // The map is created once; everything else is updated by the other effects.
    useEffect(() => {
        if (!container.current) return

        ensureMapLibre()
        const map = new maplibregl.Map({
            container: container.current,
            // The theme is taken here: `NetworkStage` creates the map again when it changes.
            style: mapStyle(globalThis.location.origin, globalThis.matchMedia?.('(prefers-color-scheme: dark)').matches ?? false),
            attributionControl: false,
            maxZoom: MAX_ZOOM,
            dragRotate: false,
            pitchWithRotate: false,
            touchPitch: false,
            locale: SPANISH,
        })

        map.touchZoomRotate.disableRotation()
        // The canvas has its own label in English: it is replaced by one in Spanish that says how to move it.
        map.getCanvas().setAttribute('aria-label', CANVAS_LABEL)
        map.addControl(new maplibregl.NavigationControl({ showCompass: false }), 'bottom-left')
        // The attribution goes with the zoom, on the left: on the right the floating panels would cover it.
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
        // Without the base map file (not generated yet) the map still draws the lines: it is not a failure.
        map.on('error', () => undefined)
        // Only the zoom made by the rider counts (wheel, pinch or buttons), not the automatic framing.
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

    // Turning the device can change it with the map open.
    useEffect(() => {
        const gestures = mapRef.current?.cooperativeGestures

        if (sharesScroll) gestures?.enable()
        else gestures?.disable()
    }, [sharesScroll])

    // The paths.
    useEffect(() => {
        const source = loaded ? mapRef.current?.getSource(LINES_SOURCE) as GeoJSONSource | undefined : undefined

        source?.setData(decorated as never)
    }, [loaded, decorated])

    // The chosen lines: they are highlighted and the map is framed on them.
    useEffect(() => {
        if (!loaded) return

        mapRef.current?.setFilter(LINE_LAYERS.selected, selectedFilter(selectedIds))
        mapRef.current?.setFilter(LINE_LAYERS.selectedLine, selectedFilter(selectedIds))

        const chosen = geometry.features.filter(candidate => selectedIds.includes(candidate.properties.lineId))

        if (chosen.length > 0) fit(linesExtent(chosen))
    }, [loaded, selectedIds, geometry])

    // The framing of the whole map, when the map changes. If it fits in what the base map covers, it cannot be left:
    // outside there is only a blurry world and the cut with the detail would be seen.
    useEffect(() => {
        if (!loaded) return

        const extent = mapExtent(bounds, geometry)

        mapRef.current?.setMaxBounds(isCovered(extent) ? MADRID_COVERAGE as never : null)
        // If the map opens with a line already chosen (phones unfold it on pressing «Ver en el mapa»), it stays on it.
        if (!chosen()) fit(extent)
    }, [loaded, bounds, geometry])

    // The plates that fit without covering each other in this framing and outside the panels that float on top.
    useEffect(() => {
        const map = mapRef.current

        if (!map || !loaded) return

        const { clientWidth, clientHeight } = map.getContainer()
        const area = { left: inset.left, top: inset.top, right: clientWidth - inset.right, bottom: clientHeight - inset.bottom }

        setShown(declutter(plates, anchor => map.project([...anchor]), new Set(selectedIds), { area, avoid: rectsOver(map, coveredBy) }))
    }, [loaded, plates, selectedIds, view, inset, coveredBy])

    // The plates of the lines that stand out, as HTML markers (they have text, focus and an accessible name).
    useEffect(() => {
        const map = mapRef.current

        if (!map || !loaded) return

        const created = shown.map(plate => {
            const element = document.createElement('div')
            const root = createRoot(element)
            const marker = new maplibregl.Marker({ element, anchor: 'center' }).setLngLat([...plate.anchor]).addTo(map)

            // The plate is inside the map, which would also choose the line that passes under it.
            element.addEventListener('click', event => event.stopPropagation())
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
