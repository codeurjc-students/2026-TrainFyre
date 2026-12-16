import styles from './ChoiceSwitch.module.css'

interface ChoiceSwitchProps<T extends string> {
    /** Qué se elige; lo anuncian los lectores de pantalla. */
    readonly label: string
    /** Agrupa los botones de radio de este grupo. */
    readonly name: string
    readonly options: readonly { readonly value: T, readonly label: string }[]
    readonly value: T
    readonly onChange: (value: T) => void
}

/** Una elección entre pocas opciones: botones de radio con forma de ficha, la elegida marcada con borde y peso. */
export function ChoiceSwitch<T extends string>({ label, name, options, value, onChange }: ChoiceSwitchProps<T>) {
    return (
        <fieldset className={styles.choice}>
            <legend className="sr-only">{label}</legend>
            {options.map(option => (
                <label key={option.value} className={styles.option}>
                    <input type="radio" name={name} checked={value === option.value} onChange={() => onChange(option.value)} />
                    {option.label}
                </label>
            ))}
        </fieldset>
    )
}
