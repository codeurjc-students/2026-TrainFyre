/** Une los nombres de clase que sí se aplican, saltando los que no (`false`, vacío o `undefined`). */
export function classNames(...names: readonly (string | false | undefined)[]): string {
    return names.filter(Boolean).join(' ')
}
