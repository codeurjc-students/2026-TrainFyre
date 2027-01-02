import { useLayoutEffect } from 'react'
import { useLocation } from 'react-router'

import { BoxFrame } from './components/box/BoxFrame'
import { BoxSubject } from './components/box/BoxSubject'
import { IncidencesBox } from './components/box/IncidencesBox'
import { StatusBox } from './components/box/StatusBox'
import { boxKindOf, readBoxOptions, readLineAddress } from './model'

import type { ReactNode } from 'react'
import type { Subject } from './components/box/BoxSubject'
import type { BoxKind, BoxPeriod } from './model'

const CONTENTS: Readonly<Record<BoxKind, (subject: Subject, period: BoxPeriod) => ReactNode>> = {
    estado: subject => <StatusBox {...subject} />,
    incidencias: (subject, period) => <IncidencesBox {...subject} period={period} />,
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

    return <BoxSubject address={address}>{subject => CONTENTS[kind](subject, period)}</BoxSubject>
}
