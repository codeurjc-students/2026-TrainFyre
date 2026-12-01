interface LogoMarkProps {
    readonly size?: number
}

/**
 * Marca de TrainFyre: una línea de diagrama a 45° que termina en una parada cuya
 * silueta es una llama. Dibujada a mano; el color de la llama es la marca.
 */
export function LogoMark({ size = 40 }: LogoMarkProps) {
    return (
        <svg
            width={size}
            height={size}
            viewBox="0 0 64 64"
            fill="none"
            aria-hidden="true"
            focusable="false"
        >
            <path d="M3 60H21L32 49" stroke="#004b8d" strokeWidth="8" strokeLinecap="round" strokeLinejoin="round" />
            <path
                d="M42 2C42 14 56 20 56 38A14 14 0 0 1 28 38C28 30 33 28 33 20C37 22 39 25 39 29C44 22 42 12 42 2Z"
                fill="#f26b21"
            />
            <circle cx="42" cy="40" r="5.5" fill="#fff" />
        </svg>
    )
}
