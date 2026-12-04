-- TrainFyre: SOLO DESARROLLO. 3 mapas y 27 lineas, alineados con seed/incidences-postgresql.sql.
-- Los external_id coinciden con los de las incidencias:
--   proveedor 'seed': mapa '1' metro (lineas 101-108) y mapa '2' autobus (lineas 201-210), ficticios.
--   proveedor 'renfe': mapa '10' Cercanias Madrid (lineas C1..C10) con los codigos reales de Renfe, para que
--   coincida con el feed GTFS-Realtime que lee ingest; sus nombres y colores son inventados.
-- Requiere esquema vacio generado por Hibernate (ddl-auto=create-drop). version=0.
-- last_updated_at en UTC. Los ids de linea los genera la base de datos.

INSERT INTO transport_map (id, version, provider, external_id, name, timezone, country, website, last_updated_at)
VALUES
    ('22222222-2222-4222-8222-222222222201', 0, 'seed', '1', 'Metro (datos de desarrollo)', 'Europe/Madrid', 'ES', NULL, '2026-10-02 00:00:00'),
    ('22222222-2222-4222-8222-222222222202', 0, 'seed', '2', 'Autobuses (datos de desarrollo)', 'Europe/Madrid', 'ES', NULL, '2026-10-02 00:00:00'),
    ('22222222-2222-4222-8222-222222222203', 0, 'renfe', '10', 'Cercanías Madrid (datos de desarrollo)', 'Europe/Madrid', 'ES', NULL, '2026-10-02 00:00:00');

INSERT INTO line (map_id, external_id, short_name, long_name, type, color, text_color)
SELECT m.id, v.external_id, v.short_name, v.long_name, v.type, v.color, v.text_color
FROM transport_map m
JOIN (VALUES
    ('101', 'L1', 'Línea 1: Norte - Sur', 'METRO', '2DBEF0', 'FFFFFF'),
    ('102', 'L2', 'Línea 2: Este - Oeste', 'METRO', 'ED1C24', 'FFFFFF'),
    ('103', 'L3', 'Línea 3: Centro - Sur', 'METRO', 'FFDF00', '000000'),
    ('104', 'L4', 'Línea 4: Circular norte', 'METRO', 'B65518', 'FFFFFF'),
    ('105', 'L5', 'Línea 5: Parques', 'METRO', '8DC63F', '000000'),
    ('106', 'L6', 'Línea 6: Circular', 'METRO', '9A9A9A', 'FFFFFF'),
    ('107', 'L7', 'Línea 7: Corredor del Henares', 'METRO', 'F68712', '000000'),
    ('108', 'L8', 'Línea 8: Aeropuerto', 'METRO', 'F7A8B8', '000000')
) AS v(external_id, short_name, long_name, type, color, text_color) ON TRUE
WHERE m.provider = 'seed' AND m.external_id = '1';

INSERT INTO line (map_id, external_id, short_name, long_name, type, color, text_color)
SELECT m.id, v.external_id, v.short_name, v.long_name, v.type, v.color, v.text_color
FROM transport_map m
JOIN (VALUES
    ('201', '27', 'Línea 27: Embajadores - Plaza de Castilla', 'BUS', '0069B4', 'FFFFFF'),
    ('202', '44', 'Línea 44: Atocha - Chamartín', 'BUS', '0069B4', 'FFFFFF'),
    ('203', '132', 'Línea 132: Sol - Barajas', 'BUS', '0069B4', 'FFFFFF'),
    ('204', '133', 'Línea 133: Moncloa - Aluche', 'BUS', '0069B4', 'FFFFFF'),
    ('205', '34', 'Línea 34: Cibeles - Vallecas', 'BUS', '0069B4', 'FFFFFF'),
    ('206', '65', 'Línea 65: Legazpi - Ventas', 'BUS', '0069B4', 'FFFFFF'),
    ('207', '21', 'Línea 21: Retiro - Moratalaz', 'BUS', '0069B4', 'FFFFFF'),
    ('208', '5', 'Línea 5: Circular centro', 'BUS', '0069B4', 'FFFFFF'),
    ('209', 'N1', 'Búho N1: Cibeles - Hortaleza', 'BUS', '1B1B3A', 'FFFFFF'),
    ('210', 'N2', 'Búho N2: Cibeles - Carabanchel', 'BUS', '1B1B3A', 'FFFFFF')
) AS v(external_id, short_name, long_name, type, color, text_color) ON TRUE
WHERE m.provider = 'seed' AND m.external_id = '2';

INSERT INTO line (map_id, external_id, short_name, long_name, type, color, text_color)
SELECT m.id, v.external_id, v.short_name, v.long_name, v.type, v.color, v.text_color
FROM transport_map m
JOIN (VALUES
    ('C1', 'C1', 'Cercanías C1: Príncipe Pío - Aeropuerto', 'RAIL', '5DA9DD', 'FFFFFF'),
    ('C2', 'C2', 'Cercanías C2: Guadalajara - Chamartín', 'RAIL', '00A651', 'FFFFFF'),
    ('C3', 'C3', 'Cercanías C3: Aranjuez - Chamartín', 'RAIL', 'A93DA2', 'FFFFFF'),
    ('C4', 'C4', 'Cercanías C4: Alcobendas - Parla', 'RAIL', '1C4B9C', 'FFFFFF'),
    ('C5', 'C5', 'Cercanías C5: Humanes - Móstoles', 'RAIL', 'FDCC09', '000000'),
    ('C7', 'C7', 'Cercanías C7: Alcalá - Fuente de la Mora', 'RAIL', 'E33A31', 'FFFFFF'),
    ('C8', 'C8', 'Cercanías C8: Guadalajara - Cercedilla', 'RAIL', '87AA3C', '000000'),
    ('C9', 'C9', 'Cercanías C9: Cercedilla - Cotos', 'RAIL', 'B5651D', 'FFFFFF'),
    ('C10', 'C10', 'Cercanías C10: Villalba - Atocha', 'RAIL', 'B3D235', '000000')
) AS v(external_id, short_name, long_name, type, color, text_color) ON TRUE
WHERE m.provider = 'renfe' AND m.external_id = '10';
