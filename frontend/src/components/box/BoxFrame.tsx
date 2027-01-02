import { routeName } from '../../model'
import { LinePlate } from '../LineChoice'
import { Bar, Loading } from '../ui/Skeleton'
import { OutLink } from './OutLink'
import styles from './BoxFrame.module.css'

import type { ReactNode } from 'react'
import type { NetworkLine, TransportMap } from '../../model'

interface BoxFrameProps {
    /** What the box is about, once it is known. */
    readonly map?: TransportMap
    readonly line?: NetworkLine
    /** Where the data comes from or how old it is. */
    readonly note?: ReactNode
    /** Where the same is in TrainFyre. */
    readonly to?: string
    /** What the link to it says. */
    readonly link?: string
    readonly children: ReactNode
}

/** The edge of every box: what it is about at the top and the way to TrainFyre at the bottom. */
export function BoxFrame({ map, line, note, to = '/', link = 'Ver en TrainFyre', children }: BoxFrameProps) {
    return (
        <main className={styles.box}>
            {map && (
                <header className={styles.head}>
                    {line && <LinePlate line={line} />}
                    <h1 className={line ? styles.route : styles.network}>
                        {line ? <><span className="sr-only">Línea {line.shortName}:</span>{' '}{routeName(line.longName)}</> : map.name}
                    </h1>
                </header>
            )}
            <div className={styles.body}>{children}</div>
            <footer className={styles.foot}>
                <span>{note}</span>
                <OutLink to={to}>{link}</OutLink>
            </footer>
        </main>
    )
}

/** A box whose data is on its way. */
export function BoxLoading({ map, line }: Pick<BoxFrameProps, 'map' | 'line'>) {
    return (
        <BoxFrame map={map} line={line}>
            <Loading label="Cargando el recuadro…"><Bar height="8rem" radius="var(--radius-control)" /></Loading>
        </BoxFrame>
    )
}
