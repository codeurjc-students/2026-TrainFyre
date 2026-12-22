import styles from './ChoiceSwitch.module.css'

interface ChoiceSwitchProps<T extends string> {
    /** What is chosen; screen readers announce it. */
    readonly label: string
    /** Groups the radio buttons of this group. */
    readonly name: string
    readonly options: readonly { readonly value: T, readonly label: string }[]
    readonly value: T
    readonly onChange: (value: T) => void
}

/** A choice among a few options: radio buttons shaped as chips, the chosen one marked with border and weight. */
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
