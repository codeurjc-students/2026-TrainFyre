export const severityLabels = {
    CRITICAL: 'Crítica',
    HIGH: 'Alta',
    MODERATE: 'Moderada',
    LOW: 'Baja',
    INFORMATIONAL: 'Informativa',
} as const

export const causeLabels = {
    WEATHER: 'Meteorología',
    MAINTENANCE: 'Mantenimiento',
    STRIKE: 'Huelga',
    TECHNICAL_PROBLEM: 'Problema técnico',
    MEDICAL_EMERGENCY: 'Emergencia médica',
    POLICE_ACTION: 'Intervención policial',
    HOLIDAY: 'Festivo',
    OTHER: 'Otra causa',
} as const

export const dayLabels = {
    MONDAY: 'Lunes',
    TUESDAY: 'Martes',
    WEDNESDAY: 'Miércoles',
    THURSDAY: 'Jueves',
    FRIDAY: 'Viernes',
    SATURDAY: 'Sábado',
    SUNDAY: 'Domingo',
} as const

export const lineTypeLabels = {
    TRAM: 'Tranvía',
    METRO: 'Metro',
    RAIL: 'Tren',
    BUS: 'Autobús',
    FERRY: 'Ferri',
    OTHER: 'Otro',
} as const

/** El tipo de cuenta, en palabras de quien la usa. */
export const roleLabels = {
    USER: 'Usuario',
    ADMIN: 'Administrador',
} as const
