import { durationSeconds } from './datetime'
import { DAYPARTS } from './statistics'

import type { Granularity } from './statistics'
import type { LineType, NetworkLine } from './types'

/** How late one arrives: each band includes its limit, and the first one also has the ones that were early. */
export type DelayBand = 'UP_TO_3' | 'UP_TO_5' | 'UP_TO_10' | 'UP_TO_15' | 'OVER_15'

/** The quarters of the day, in the same order as in the rest of the statistics. */
const DAY_PARTS = ['EARLY_MORNING', 'MORNING', 'AFTERNOON', 'NIGHT'] as const
export type DayPart = typeof DAY_PARTS[number]

const INVALID_PUNCTUALITY = 'La API devolvió una puntualidad no válida.'
export const WHOLE_PERCENT = 100

/** How a group of trips arrived, with the durations already in seconds. */
export interface PunctualityFigures {
    readonly trips: number
    /** The ones that count: the cancelled ones and the ones that it is known how they arrived. */
    readonly known: number
    readonly onTime: number
    readonly cancelled: number
    /** `null` if too few are known to say it. */
    readonly onTimePercentage: number | null
    /** How late the ones that were not on time arrived; `null` if it is not known or there were none. */
    readonly meanLatenessSeconds: number | null
    readonly delays: Readonly<Record<DelayBand, number>>
}

export interface Punctuality {
    readonly mapId: string
    /** `null` when it is of the whole map. */
    readonly lineId: number | null
    readonly granularity: Granularity
    /** First day of the period, `YYYY-MM-DD`. */
    readonly periodStart: string
    readonly whole: PunctualityFigures
    readonly byDayPart: Readonly<Record<DayPart, PunctualityFigures>>
}

interface FiguresResponse {
    trips: number
    known: number
    onTime: number
    cancelled: number
    onTimePercentage: number | null
    meanLateness: string | null
    delays: Record<DelayBand, number>
}

/** The response of the API as it arrives. */
export interface PunctualityResponse {
    mapId: string
    lineId: number | null
    granularity: Granularity
    periodStart: string
    whole: FiguresResponse
    byDayPart: Record<DayPart, FiguresResponse>
}

function toFigures({ meanLateness, ...figures }: FiguresResponse): PunctualityFigures {
    return { ...figures, meanLatenessSeconds: meanLateness === null ? null : durationSeconds(meanLateness) }
}

/** Converts the response of the API; it rejects the one that does not have every part of the day. */
export function toPunctuality({ mapId, lineId, granularity, periodStart, whole, byDayPart }: PunctualityResponse): Punctuality {
    if (!whole || DAY_PARTS.some(part => !byDayPart?.[part])) throw new Error(INVALID_PUNCTUALITY)

    return {
        mapId,
        lineId,
        granularity,
        periodStart,
        whole: toFigures(whole),
        byDayPart: {
            EARLY_MORNING: toFigures(byDayPart.EARLY_MORNING),
            MORNING: toFigures(byDayPart.MORNING),
            AFTERNOON: toFigures(byDayPart.AFTERNOON),
            NIGHT: toFigures(byDayPart.NIGHT),
        },
    }
}

/** «51 %», without letting the sign go to another line. */
export function percentText(percentage: number): string {
    return `${percentage}\u00a0%`
}

/** What runs on some lines: the type of more than half of them, or none in particular. */
export function commonType(lines: readonly NetworkLine[]): LineType {
    const isCommon = ({ type }: NetworkLine) => lines.filter(line => line.type === type).length * 2 > lines.length

    return lines.find(line => isCommon(line))?.type ?? 'OTHER'
}

/** How late the ones that were not on time arrived: zero if all of the ones that arrived were, `null` if it is not known. */
export function latenessOf({ onTimePercentage, meanLatenessSeconds, known, cancelled }: PunctualityFigures): number | null {
    if (meanLatenessSeconds !== null) return meanLatenessSeconds

    return onTimePercentage === null || known === cancelled ? null : 0
}

export interface ArrivalRow {
    readonly key: string
    readonly label: string
    readonly detail?: string
    readonly count: number
}

/** How they arrive, from the best to the worst. */
export function arrivalRows({ onTime, delays, cancelled }: PunctualityFigures): ArrivalRow[] {
    return [
        { key: 'ON_TIME', label: 'A tiempo', detail: '5 min o menos', count: onTime },
        { key: 'UP_TO_10', label: 'De 5 a 10 min tarde', count: delays.UP_TO_10 },
        { key: 'UP_TO_15', label: 'De 10 a 15 min tarde', count: delays.UP_TO_15 },
        { key: 'OVER_15', label: 'Más de 15 min tarde', count: delays.OVER_15 },
        { key: 'CANCELLED', label: 'Cancelados', count: cancelled },
    ]
}

export interface DaypartFigures {
    /** «Mañana». */
    readonly title: string
    /** «6–12 h». */
    readonly range: string
    readonly figures: PunctualityFigures
}

/** How the ones of each part of the day arrive; a part in which nothing runs is not there. */
export function daypartFigures({ byDayPart }: Punctuality): DaypartFigures[] {
    return DAYPARTS
        .map(({ title, range }, index) => ({ title, range, figures: byDayPart[DAY_PARTS[index]] }))
        .filter(({ figures }) => figures.trips > 0)
}

/** How punctual a line is, when it is known. */
export interface LinePunctuality {
    readonly lineId: number | null
    readonly percentage: number
    readonly figures: PunctualityFigures
}

/** The lines that it is known how punctual they are, from the least to the most; if equal, first the one that is later. */
export function rankByPunctuality(lines: readonly Punctuality[]): LinePunctuality[] {
    return lines
        .flatMap(({ lineId, whole }) => (whole.onTimePercentage === null ? [] : [{ lineId, percentage: whole.onTimePercentage, figures: whole }]))
        .sort((first, second) => (first.percentage - second.percentage) || (Number(second.figures.meanLatenessSeconds) - Number(first.figures.meanLatenessSeconds)))
}

/** «De C1 y C9 no se conocen bastantes trenes para saberlo.» */
export function unknownLinesNote(codes: readonly string[], vehicles: string): string {
    return `De ${new Intl.ListFormat('es').format(codes)} no se conocen bastantes ${vehicles} para saberlo.`
}
