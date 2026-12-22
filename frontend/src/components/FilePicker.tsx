import { useState } from 'react'

import styles from './FilePicker.module.css'

interface FilePickerProps {
    readonly name: string
    readonly accept: string
    /** What is chosen, in singular: «imagen» gives «Elegir imagen» and «Ninguna imagen elegida». */
    readonly noun: string
}

/**
 * A file picker with the texts of the application. The native one speaks the language of the browser («Choose File»,
 * «No file chosen») and not the one of the page. The real control is still there, invisible and on top: the click, the
 * keyboard, the focus and the name that the screen reader reads are its own; what is drawn is only what is seen.
 */
export function FilePicker({ name, accept, noun }: FilePickerProps) {
    const [chosen, setChosen] = useState('')

    return (
        <span className={styles.picker}>
            <input
                className={styles.input}
                name={name}
                type="file"
                accept={accept}
                onChange={event => setChosen(event.target.files?.[0]?.name ?? '')}
            />
            <span className={styles.button} aria-hidden="true">Elegir {noun}</span>
            <span className={styles.chosen} aria-hidden="true">{chosen || `Ninguna ${noun} elegida`}</span>
        </span>
    )
}
