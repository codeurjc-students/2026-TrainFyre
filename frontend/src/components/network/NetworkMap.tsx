import 'maplibre-gl/dist/maplibre-gl.css'
import * as maplibregl from 'maplibre-gl'
import workerUrl from 'maplibre-gl/dist/maplibre-gl-worker.mjs?worker&url'
import { Protocol } from 'pmtiles'
import { useEffect, useEffectEvent, useMemo, useRef, useState } from 'react'
import { createRoot } from 'react-dom/client'

import { ATTRIBUTION, bearingOf, declutter, decorate, decorateOpen, hoverFilter, isCovered, LABEL, LINE_LAYERS, LINES_SOURCE, linesExtent, mapExtent, mapStyle, namedStops, placeLabels, platesOf, selectedFilter, SPAIN_COVERAGE, STOP_LAYERS, stopPoints, STOPS_SOURCE } from '../../model'
import { MapPlate } from './MapPlate'
import styles from './NetworkMap.module.css'
import { Vehicle } from './Vehicle'

import type { GeoJSONSource, Map as MapLibreMap, MapLayerMouseEvent, Marker, PositionAnchor } from 'maplibre-gl'
import type { Root } from 'react-dom/client'
import type { LineView } from '../../hooks/useLineView'
import type { Extent, LineFeatureCollection, LineStatus, MapBounds, Plate, Side, StopPoints, Train } from '../../model'

interface NetworkMapProps {
    readonly name: string
    readonly geometry: LineFeatureCollection
    readonly bounds?: MapBounds | null
    readonly statuses: LineStatus[]
    /** Lines of the user. */
    readonly mine: ReadonlySet<number>
    /** The status of the lines is not known yet: all of them are drawn the same and without plates. */
    readonly neutral: boolean
    /** The lines being looked at: the one that is open or all the ones of an incidence. */
    readonly selectedIds: readonly number[]
    /** The line that is open, whose stops are drawn. */
    readonly openLine?: LineView
    readonly onOpen: (lineId: number) => void
    /** The cards (by their id) that float over the left of the map: neither the framing nor the plates end up under them. */
    readonly coveredBy?: readonly string[]
    /** Space covered by the floating panels, so that the framing does not end up under them. */
    readonly inset?: { readonly top: number; readonly right: number; readonly bottom: number; readonly left: number }
    /** The map is one more part of a page that scrolls: one finger, or the wheel, moves the page and not the map. */
    readonly sharesScroll: boolean
}

const NOTHING: readonly string[] = []
const NO_PLATES: Plate[] = []
const NO_TRAINS: readonly Train[] = []
const NO_INSET = { top: 0, right: 0, bottom: 0, left: 0 }
const FIT_MARGIN = 32
const MAX_FIT_ZOOM = 15
const MAX_ZOOM = 17
/** From this zoom on the "zoom in" hint is not needed: at that scale the lines are already seen one by one. */
const HINT_UNTIL_ZOOM = 14
/** From this zoom on only a few stops fit, and a vehicle is drawn as it is and no longer as a sign. */
const VEHICLES_FROM_ZOOM = 13

/**
 * Tells the styles whether the vehicles are drawn and how big: more the closer they are, so that they do not get lost over
 * their line. It is done in every step of the zoom, without React, so that they change with it and not when it ends.
 */
function scaleVehicles(map: MapLibreMap) {
    const container = map.getContainer()
    const closer = Math.max(map.getZoom() - VEHICLES_FROM_ZOOM, 0)

    container.toggleAttribute('data-near', map.getZoom() >= VEHICLES_FROM_ZOOM)
    container.style.setProperty('--vehicle-scale', String(0.8 + closer * 0.25))
}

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

/** From where the name of a stop hangs, and how far, for each side of the stop. */
const HANGING: Readonly<Record<Side, { readonly anchor: PositionAnchor, readonly offset: [number, number] }>> = {
    right: { anchor: 'left', offset: [LABEL.gap, 0] },
    left: { anchor: 'right', offset: [-LABEL.gap, 0] },
    top: { anchor: 'bottom', offset: [0, -LABEL.gap] },
    bottom: { anchor: 'top', offset: [0, LABEL.gap] },
}

/** The closest stop to the press: on a line of buses there are several under a finger. */
function closestStop(map: MapLibreMap, { features = [], point }: MapLayerMouseEvent): string | undefined {
    const distance = (place: [number, number]) => {
        const { x, y } = map.project(place)

        return Math.hypot(x - point.x, y - point.y)
    }
    const [closest] = features
        .map(({ geometry, properties }) => ({ id: String(properties.stopId), away: distance((geometry as StopPoints['features'][number]['geometry']).coordinates) }))
        .sort((a, b) => a.away - b.away)

    return closest?.id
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
 * the rider and the affected ones stand out and have a plate; the rest recede. With a line open, only that one stands
 * out, with its stops. It is loaded on demand (MapLibre is heavy).
 */
export default function NetworkMap({ name, geometry, bounds, statuses, mine, neutral, selectedIds, openLine, onOpen, coveredBy = NOTHING, inset = NO_INSET, sharesScroll }: NetworkMapProps) {
    const container = useRef<HTMLDivElement>(null)
    const mapRef = useRef<MapLibreMap | null>(null)
    const [loaded, setLoaded] = useState(false)
    // Changes every time the map moves: the plates that fit depend on the framing.
    const [view, setView] = useState(0)
    const [zoom, setZoom] = useState(0)
    // The rider has already zoomed in: the hint to zoom in is not needed.
    const [zoomed, setZoomed] = useState(false)
    const [shown, setShown] = useState<Plate[]>([])
    const { line: opened, route, itinerary, stopId, trains = NO_TRAINS } = openLine ?? {}
    // A line without a path has nothing to stand out: the network is seen as always.
    const lineId = openLine?.line.hasGeometry ? openLine.line.id : undefined
    const markers = useRef<{ marker: Marker; root: Root }[]>([])
    const decorated = useMemo(
        () => (lineId === undefined ? decorate(geometry, statuses, mine, neutral) : decorateOpen(geometry, statuses, lineId)),
        [geometry, statuses, mine, neutral, lineId],
    )
    // The panel already says which line is open: its stops need the room of the plates.
    const plates = useMemo(() => (lineId === undefined ? platesOf(decorated) : NO_PLATES), [decorated, lineId])
    const stops = useMemo(() => [...(route?.stops ?? []), ...(itinerary?.apart ?? [])], [route, itinerary])
    const open = useEffectEvent(onOpen)
    const pickStop = useEffectEvent((id: string) => openLine?.onStop(id))
    /** A vehicle leads to its stop; pressing another one of the same stop does not leave it. */
    const pickTrain = useEffectEvent(({ stop }: Train) => {
        if (stop && stop.id !== openLine?.stopId) openLine?.onStop(stop.id)
    })

    // The line under the pointer is highlighted whole; among hundreds of identical lines it is what lets one be
    // followed.
    const hovered = useRef<number | undefined>(undefined)
    const hover = useEffectEvent((lineId: number | undefined) => {
        if (hovered.current === lineId || !mapRef.current) return

        hovered.current = lineId
        mapRef.current.setFilter(LINE_LAYERS.hoverCasing, hoverFilter(lineId))
        mapRef.current.setFilter(LINE_LAYERS.hover, hoverFilter(lineId))
    })

    const fit = useEffectEvent((extent: Extent | undefined, maxZoom = MAX_FIT_ZOOM) => {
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
            maxZoom,
            duration: reducedMotion() ? 0 : 600,
        })
    })

    /** What is seen of the map, without the panels that float over it. */
    const freeRoom = useEffectEvent((map: MapLibreMap) => {
        const { clientWidth, clientHeight } = map.getContainer()

        return {
            area: { left: inset.left, top: inset.top, right: clientWidth - inset.right, bottom: clientHeight - inset.bottom },
            avoid: rectsOver(map, coveredBy),
        }
    })

    /** If a stop chosen in the list is out of view, the map moves to it without changing its scale. */
    const reveal = useEffectEvent((id: string) => {
        const map = mapRef.current
        const stop = stops.find(candidate => candidate.id === id)

        if (!map || !stop) return

        const { x, y } = map.project([...stop.place])
        const { area, avoid } = freeRoom(map)
        const under = (zone: typeof area) => x > zone.left && x < zone.right && y > zone.top && y < zone.bottom

        if (!under(area) || avoid.some(zone => under(zone))) fit([stop.place, stop.place], map.getZoom())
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
        // The stops go first: under them there is always a line, which must not hear their press.
        map.on('click', STOP_LAYERS.hit, (event: MapLayerMouseEvent) => {
            const id = closestStop(map, event)

            if (!id) return

            event.preventDefault()
            pickStop(id)
        })
        map.on('click', LINE_LAYERS.hit, (event: MapLayerMouseEvent) => {
            const lineId = Number(event.features?.[0]?.properties?.lineId)

            if (Number.isFinite(lineId) && !event.defaultPrevented) open(lineId)
        })
        map.on('mousemove', STOP_LAYERS.hit, (event: MapLayerMouseEvent) => {
            event.preventDefault()
            map.getCanvas().style.cursor = 'pointer'
            hover(undefined)
        })
        map.on('mouseleave', STOP_LAYERS.hit, () => { map.getCanvas().style.cursor = '' })
        map.on('mousemove', LINE_LAYERS.hit, (event: MapLayerMouseEvent) => {
            if (event.defaultPrevented) return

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
        map.on('zoom', () => scaleVehicles(map))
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

    // The stops of the line that is open.
    useEffect(() => {
        const source = loaded ? mapRef.current?.getSource(STOPS_SOURCE) as GeoJSONSource | undefined : undefined

        source?.setData(stopPoints(stops, stopId) as never)
    }, [loaded, stops, stopId])

    // Only when another stop is chosen: a change of line already frames the map.
    useEffect(() => {
        if (loaded && stopId) reveal(stopId)
    }, [loaded, stopId])

    // If the network fits in what the base map covers, it cannot be left: outside there is only a blurry world and the
    // cut with the detail would be seen.
    useEffect(() => {
        if (loaded) mapRef.current?.setMaxBounds(isCovered(mapExtent(bounds, geometry)) ? SPAIN_COVERAGE as never : null)
    }, [loaded, bounds, geometry])

    // The chosen lines are highlighted and the map is framed on them; without any with a path, on the whole network.
    useEffect(() => {
        if (!loaded) return

        mapRef.current?.setFilter(LINE_LAYERS.selected, selectedFilter(selectedIds))
        mapRef.current?.setFilter(LINE_LAYERS.selectedLine, selectedFilter(selectedIds))

        const chosen = geometry.features.filter(candidate => selectedIds.includes(candidate.properties.lineId))

        fit(linesExtent(chosen) ?? mapExtent(bounds, geometry))
    }, [loaded, selectedIds, bounds, geometry])

    // The plates that fit without covering each other in this framing and outside the panels that float on top.
    useEffect(() => {
        const map = mapRef.current

        if (!map || !loaded) return

        setShown(declutter(plates, anchor => map.project([...anchor]), new Set(selectedIds), freeRoom(map)))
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
            root.render(<MapPlate plate={plate} selected={selectedIds.includes(plate.lineId)} onSelect={id => open(id)} />)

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

    // The names of the ends of the route and of the chosen stop. Only for the eye: the list of stops has all of them.
    useEffect(() => {
        const map = mapRef.current

        if (!map || !loaded || !route || !itinerary) return

        const labels = placeLabels(namedStops(route.stops, itinerary.apart, stopId), [...stops, ...trains.flatMap(({ place }) => (place ? [{ place }] : []))], place => map.project([...place]), freeRoom(map))
        const created = labels.map(({ stop, side, width }) => {
            const element = document.createElement('div')

            element.className = styles.stopName
            element.textContent = stop.name
            element.style.maxWidth = `${width}px`
            element.ariaHidden = 'true'

            return new maplibregl.Marker({ element, ...HANGING[side] }).setLngLat([...stop.place]).addTo(map)
        })

        return () => created.forEach(marker => marker.remove())
    }, [loaded, route, itinerary, stops, trains, stopId, view, inset, coveredBy])

    // The vehicles of the line, each with its sign, seen from far, and its drawing, which follows the path and is seen from
    // near: the styles choose. Also only for the eye: each one is said in the row of its stop.
    useEffect(() => {
        const map = mapRef.current

        if (!map || !loaded || !opened) return

        const paths = geometry.features.find(({ properties }) => properties.lineId === opened.id)?.geometry.coordinates ?? []
        const created = trains.flatMap(train => {
            if (!train.place) return []

            const element = document.createElement('div')
            const root = createRoot(element)
            const bearing = bearingOf(train, paths)

            element.className = styles.vehicle
            element.ariaHidden = 'true'
            // It is inside the map, which would also choose the stop or the line under it.
            element.addEventListener('click', event => {
                event.stopPropagation()
                pickTrain(train)
            })
            root.render(<Vehicle type={opened.type} color={opened.color} bearing={bearing} />)

            return [{ root, marker: new maplibregl.Marker({ element }).setLngLat([...train.place]).addTo(map) }]
        })

        return () => created.forEach(({ marker, root }) => {
            marker.remove()
            queueMicrotask(() => root.unmount())
        })
    }, [loaded, opened, trains, geometry])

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
