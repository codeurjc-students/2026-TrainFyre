import { describe, expect, it } from 'vitest'

import { textParts } from '../../src/model'

const PLAN = 'https://www.renfe.com/es/es/avisos/plan-alternativo-obras'

describe('textParts', () => {
    it.each([
        ['without links', 'Sin servicio por obras.', [{ text: 'Sin servicio por obras.' }]],
        ['with a link at the end', `Más información: ${PLAN}`, [{ text: 'Más información: ' }, { text: PLAN, href: PLAN }]],
        ['with a link at the start', `${PLAN} para consultar`, [{ text: PLAN, href: PLAN }, { text: ' para consultar' }]],
        ['with a full stop that is not of the link', `Consulte ${PLAN}. Disculpen.`, [{ text: 'Consulte ' }, { text: PLAN, href: PLAN }, { text: '. Disculpen.' }]],
        ['with a link in brackets', `Horarios (${PLAN}).`, [{ text: 'Horarios (' }, { text: PLAN, href: PLAN }, { text: ').' }]],
        ['with its own marks inside the link', 'Vea https://www.renfe.com/horarios#/buscar?a=1&b=2', [{ text: 'Vea ' }, { text: 'https://www.renfe.com/horarios#/buscar?a=1&b=2', href: 'https://www.renfe.com/horarios#/buscar?a=1&b=2' }]],
        ['with two links', `${PLAN} y http://emtmadrid.es`, [{ text: PLAN, href: PLAN }, { text: ' y ' }, { text: 'http://emtmadrid.es', href: 'http://emtmadrid.es' }]],
        ['with a link that was cut, which would lead nowhere', 'Horarios: https://www.renfe.com/es/plan-alt…', [{ text: 'Horarios: https://www.renfe.com/es/plan-alt…' }]],
        ['with something that is not a web link', 'javascript:alert(1) ftp://renfe.com', [{ text: 'javascript:alert(1) ftp://renfe.com' }]],
    ])('should split a text %s', (_, text, parts) => {
        expect(textParts(text)).toMatchObject(parts)
        expect(textParts(text).map(part => part.text).join('')).toBe(text)
    })

    it('should say where each piece starts, so a link that appears twice is two pieces', () => {
        expect(textParts(`${PLAN} ${PLAN}`).map(part => part.start)).toEqual([0, PLAN.length, PLAN.length + 1])
    })
})
