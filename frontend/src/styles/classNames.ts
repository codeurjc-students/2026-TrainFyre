/** Joins the class names that do apply, skipping the ones that do not (`false`, empty or `undefined`). */
export function classNames(...names: readonly (string | false | undefined)[]): string {
    return names.filter(Boolean).join(' ')
}
