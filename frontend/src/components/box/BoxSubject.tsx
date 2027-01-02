import { getMapBySource } from '../../api'
import { lineOf } from '../../hooks/useChosenMap'
import { useResource } from '../../hooks/useResource'
import { Retry } from '../Retry'
import { BoxFrame, BoxLoading } from './BoxFrame'

import type { ReactNode } from 'react'
import type { LineAddress, NetworkLine, TransportMap } from '../../model'

/** What a box is about. */
export interface Subject {
    readonly map: TransportMap
    /** Without it, the box is about the whole map. */
    readonly line?: NetworkLine
}

interface BoxSubjectProps {
    readonly address: LineAddress
    readonly children: (subject: Subject) => ReactNode
}

/** Finds the map and the line of a box. A line that does not exist is said, and never answered with the whole map. */
export function BoxSubject({ address, children }: BoxSubjectProps) {
    const { provider, mapExternalId, lineExternalId } = address
    const { data: map, error, reload } = useResource(`box:${provider}/${mapExternalId}`, () => getMapBySource(provider, mapExternalId))
    const line = lineOf(map, address)

    if (error) return <BoxFrame><Retry error={error} retry={reload} bare /></BoxFrame>
    if (!map) return <BoxLoading />
    if (lineExternalId && !line) return <BoxFrame map={map}><p>Esta línea ya no está en TrainFyre.</p></BoxFrame>

    return <>{children({ map, line })}</>
}
