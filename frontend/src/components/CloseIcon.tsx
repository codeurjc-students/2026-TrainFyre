/**
 * Un aspa dibujada con el mismo trazo que las flechas (2,5 y puntas redondas). A diferencia del carácter «×» de la
 * fuente, que cae bajo la línea media y cambia con cada tipo de letra, queda centrada en su botón. Es decorativa:
 * el botón que la lleva ya se nombra.
 */
export function CloseIcon() {
    return (
        <svg
            width="20"
            height="20"
            viewBox="0 0 20 20"
            fill="none"
            stroke="currentColor"
            strokeWidth="2.5"
            strokeLinecap="round"
            aria-hidden="true"
            focusable="false"
        >
            <path d="M5.5 5.5l9 9M14.5 5.5l-9 9" />
        </svg>
    )
}
