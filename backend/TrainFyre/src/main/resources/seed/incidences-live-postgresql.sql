-- TrainFyre: DEVELOPMENT ONLY. 6 FICTITIOUS incidences that are current when the application starts.
-- The 300 incidences of seed/incidences-postgresql.sql are from 2026-09 and 2026-10 and are already over:
-- these ones are calculated with now() so that the home page always shows real statuses.
-- Same maps and lines as seed/network-postgresql.sql (providers 'seed', 'emt-madrid' and 'renfe').
-- timestamp in UTC (the column does not store a zone); duration is a BIGINT in NANOSECONDS.
-- INFORMATIONAL has duration=0. Fixed ids so that the start is repeatable.

INSERT INTO incidence
    (id, map_provider, map_external_id, line_external_ids, timestamp, duration, name, summary, severity, cause)
VALUES
    ('99999999-9999-4999-8999-999999999901', 'seed', '1', ARRAY['106']::text[],
        (now() AT TIME ZONE 'UTC') - interval '30 minutes', 7200000000000,
        'Retrasos en la línea 6', 'Trenes con retrasos de unos 10 minutos entre Nuevos Ministerios y Príncipe Pío.',
        'MODERATE', 'TECHNICAL_PROBLEM'),
    ('99999999-9999-4999-8999-999999999902', 'seed', '1', ARRAY['103']::text[],
        (now() AT TIME ZONE 'UTC') - interval '20 minutes', 6000000000000,
        'Avería en la línea 3', 'Servicio reducido por una avería en el material móvil.',
        'HIGH', 'TECHNICAL_PROBLEM'),
    ('99999999-9999-4999-8999-999999999903', 'emt-madrid', 'madrid', ARRAY['027']::text[],
        (now() AT TIME ZONE 'UTC') - interval '2 hours', 21600000000000,
        'Desvío en la línea 27', 'Desvío por obras entre Embajadores y Atocha.',
        'LOW', 'MAINTENANCE'),
    ('99999999-9999-4999-8999-999999999904', 'renfe', '10', ARRAY['C4']::text[],
        (now() AT TIME ZONE 'UTC') - interval '1 hour', 18000000000000,
        'Huelga en Cercanías C4', 'Servicios mínimos del 30 %. Consulta la frecuencia antes de salir.',
        'CRITICAL', 'STRIKE'),
    ('99999999-9999-4999-8999-999999999905', 'renfe', '10', ARRAY['C1', 'C2']::text[],
        (now() AT TIME ZONE 'UTC') - interval '1 hour', 0,
        'Aviso: cambio de andén en Atocha', 'Las salidas de C1 y C2 se realizan desde otro andén.',
        'INFORMATIONAL', 'OTHER'),
    ('99999999-9999-4999-8999-999999999906', 'emt-madrid', 'madrid', ARRAY['501', '502']::text[],
        (now() AT TIME ZONE 'UTC') - interval '40 minutes', 10800000000000,
        'Lluvia intensa en los búhos', 'Posibles retrasos en los autobuses nocturnos por la lluvia.',
        'MODERATE', 'WEATHER');
