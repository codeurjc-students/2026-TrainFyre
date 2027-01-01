import * as maplibregl from 'maplibre-gl'
import { useEffect, useEffectEvent, useRef } from 'react'
import { createRoot } from 'react-dom/client'

import { bearingOf } from '../../model'
import styles from './NetworkMap.module.css'
import { reducedMotion } from './reducedMotion'
import { Vehicle } from './Vehicle'

import type { Map as MapLibreMap, Marker } from 'maplibre-gl'
import type { RefObject } from 'react'
import type { Root } from 'react-dom/client'
import type { LineFeatureCollection, NetworkLine, Train } from '../../model'

/** As long as the framing of the map takes, with `--ease-out`. */
const GLIDE: KeyframeAnimationOptions = { duration: 600, easing: 'cubic-bezier(0.22, 1, 0.36, 1)' }

/** A train that is known where to draw. */
type PlacedTrain = Train & Required<Pick<Train, 'place'>>

/** A vehicle that is on the map, with the last thing known of it. */
interface Drawn {
    readonly element: HTMLElement
    readonly marker: Marker
    readonly root: Root
    train: PlacedTrain
}

interface VehiclesOfLine {
    /** The line that is open. */
    readonly line: NetworkLine | undefined
    readonly trains: readonly Train[]
    readonly geometry: LineFeatureCollection
    readonly onPick: (train: Train) => void
}

const isPlaced = (train: Train): train is PlacedTrain => train.place !== undefined

function draw(map: MapLibreMap, train: PlacedTrain, onPick: (train: Train) => void): Drawn {
    const element = document.createElement('div')
    const marker = new maplibregl.Marker({ element }).setLngLat([...train.place]).addTo(map)
    const drawn: Drawn = { element, marker, root: createRoot(element), train }

    element.classList.add(styles.vehicle)
    element.ariaHidden = 'true'
    // It is inside the map, which would also choose the stop or the line under it.
    element.addEventListener('click', event => {
        event.stopPropagation()
        onPick(drawn.train)
    })

    return drawn
}

/** Puts it where it is now. The marker is there at once, and is seen coming from where it was. */
function move(map: MapLibreMap, { element, marker, train: { place: from } }: Drawn, to: PlacedTrain['place']) {
    if (from[0] === to[0] && from[1] === to[1]) return

    marker.setLngLat([...to])
    if (reducedMotion()) return

    const [before, after] = [map.project([...from]), map.project([...to])]

    element.animate([{ translate: `${before.x - after.x}px ${before.y - after.y}px` }, { translate: '0px 0px' }], GLIDE)
}

function erase({ marker, root }: Drawn) {
    marker.remove()
    queueMicrotask(() => root.unmount())
}

/**
 * The vehicles of the line that is open, each with its sign, seen from far, and its drawing, which follows the path and is
 * seen from near: the styles choose. Each one stays on the map while it runs, and only the ones that move are moved. Only for
 * the eye: each one is said in the row of its stop.
 */
export function useVehicleMarkers(mapRef: RefObject<MapLibreMap | null>, loaded: boolean, { line, trains, geometry, onPick }: VehiclesOfLine) {
    const vehicles = useRef(new Map<string, Drawn>())
    const pick = useEffectEvent(onPick)

    useEffect(() => {
        const map = mapRef.current

        if (!map || !loaded) return

        const before = vehicles.current
        const now = new Map<string, Drawn>()

        if (line) {
            const paths = geometry.features.find(({ properties }) => properties.lineId === line.id)?.geometry.coordinates ?? []

            for (const train of trains.filter(train => isPlaced(train))) {
                const vehicle = before.get(train.id) ?? draw(map, train, picked => pick(picked))

                move(map, vehicle, train.place)
                vehicle.train = train
                vehicle.root.render(<Vehicle type={line.type} color={line.color} bearing={bearingOf(train, paths)} />)
                now.set(train.id, vehicle)
            }
        }

        before.forEach((vehicle, id) => { if (!now.has(id)) erase(vehicle) })
        vehicles.current = now
    }, [mapRef, loaded, line, trains, geometry])

    useEffect(() => () => {
        vehicles.current.forEach(vehicle => erase(vehicle))
        vehicles.current = new Map()
    }, [])
}
