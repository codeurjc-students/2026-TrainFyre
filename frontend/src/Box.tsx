import { useLayoutEffect } from 'react'
import { useLocation } from 'react-router'

import { BoxFrame } from './components/box/BoxFrame'
import { StatusBox } from './components/box/StatusBox'
import { readLineAddress, themeOf } from './model'

/**
 * What another web shows of TrainFyre: a single box, without the header, the footer or the session of the site. The
 * address says of which map or line, and the theme if the other web fixes it.
 */
export default function Box() {
    const { search } = useLocation()
    const params = new URLSearchParams(search)
    const address = readLineAddress(params)
    const theme = themeOf(params)

    useLayoutEffect(() => {
        if (theme) document.documentElement.dataset.theme = theme
    }, [theme])

    if (!address) {
        return (
            <BoxFrame>
                <p>A este recuadro le falta decir de qué mapa es. Vuelve a copiar su código en TrainFyre.</p>
            </BoxFrame>
        )
    }

    return <StatusBox address={address} />
}
