import { useState } from 'react'

import styles from './FilePicker.module.css'

interface FilePickerProps {
    readonly name: string
    readonly accept: string
    /** Qué se elige, en singular: «imagen» da «Elegir imagen» y «Ninguna imagen elegida». */
    readonly noun: string
}

/**
 * Un selector de archivo con los textos de la aplicación. El nativo habla el idioma del navegador («Choose File»,
 * «No file chosen») y no el de la página. El control real sigue ahí, invisible y encima: el clic, el teclado, el
 * foco y el nombre que lee el lector de pantalla son los suyos; lo dibujado es solo lo que se ve.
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
