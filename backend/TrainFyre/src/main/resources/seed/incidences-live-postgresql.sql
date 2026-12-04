-- TrainFyre: SOLO DESARROLLO. 6 incidencias FICTICIAS vigentes en el momento de arrancar la aplicacion.
-- Las 300 incidencias de seed/incidences-postgresql.sql son de 2026-09 y 2026-10 y ya han terminado:
-- estas se calculan con now() para que la pantalla "Mi red" siempre muestre estados reales.
-- Mismos mapas y lineas que seed/network-postgresql.sql (providers 'seed', 'emt-madrid' y 'renfe').
-- timestamp en UTC (la columna no guarda zona); duration es un BIGINT en NANOSEGUNDOS.
-- INFORMATIONAL lleva duration=0. Ids fijos para que el arranque sea repetible.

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
