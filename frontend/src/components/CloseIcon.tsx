/**
 * A cross drawn with the same stroke as the arrows (2.5 and round caps). Unlike the character «×» of the font, which
 * falls below the middle line and changes with each typeface, it is centered in its button. It is decorative: the
 * button that holds it already has a name.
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
