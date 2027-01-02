import { useLayoutEffect } from 'react'
import { useLocation } from 'react-router'

import { BoxFrame } from './components/box/BoxFrame'
import { BoxPeriod } from './components/box/BoxPeriod'
import { BoxSubject } from './components/box/BoxSubject'
import { ComparisonBox } from './components/box/ComparisonBox'
import { IncidencesBox } from './components/box/IncidencesBox'
import { PunctualityBox } from './components/box/PunctualityBox'
import { StatusBox } from './components/box/StatusBox'
import { SummaryBox } from './components/box/SummaryBox'
import { boxKindOf, readBoxOptions, readLineAddress } from './model'

import type { ReactNode } from 'react'
import type { Subject } from './components/box/BoxSubject'
import type { BoxKind, BoxPeriod as Period } from './model'

/** The boxes of a period; the others tell how things are now. */
const PERIOD_BOXES = { resumen: SummaryBox, incidencias: IncidencesBox, puntualidad: PunctualityBox, comparativa: ComparisonBox } as const

function contentOf(kind: BoxKind, subject: Subject, period: Period): ReactNode {
    if (kind === 'estado') return <StatusBox {...subject} />

    const Content = PERIOD_BOXES[kind]

    return <BoxPeriod subject={subject} period={period}>{found => <Content {...found} />}</BoxPeriod>
}

/**
 * What another web shows of TrainFyre: a single box, without the header, the footer or the session of the site. The
 * address says which one, of which map or line and, if the other web chooses them, its period and its theme.
 */
export default function Box() {
    const { pathname, search } = useLocation()
    const params = new URLSearchParams(search)
    const address = readLineAddress(params)
    const { theme, period } = readBoxOptions(params)
    const kind = boxKindOf(pathname)

    useLayoutEffect(() => {
        if (theme) document.documentElement.dataset.theme = theme
    }, [theme])

    if (!address || !kind) {
        return (
            <BoxFrame>
                <p>A este recuadro le falta decir de qué mapa es. Vuelve a copiar su código en TrainFyre.</p>
            </BoxFrame>
        )
    }

    return <BoxSubject address={address}>{subject => contentOf(kind, subject, period)}</BoxSubject>
}
