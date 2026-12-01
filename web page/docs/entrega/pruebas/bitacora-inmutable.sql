\echo '-- Últimos 3 eventos de la bitácora'
SELECT id, to_char(fecha,'YYYY-MM-DD HH24:MI') AS fecha, accion, entidad, entidad_id FROM bitacora_auditoria ORDER BY id DESC LIMIT 3;
\echo '-- Intento de modificar un evento'
UPDATE bitacora_auditoria SET detalle = 'alterado' WHERE id = (SELECT max(id) FROM bitacora_auditoria);
\echo '-- Intento de borrar un evento'
DELETE FROM bitacora_auditoria WHERE id = (SELECT max(id) FROM bitacora_auditoria);
\echo '-- Intento de vaciar la tabla'
TRUNCATE bitacora_auditoria;
\echo '-- El evento sigue intacto'
SELECT id, accion, left(detalle,60) AS detalle FROM bitacora_auditoria ORDER BY id DESC LIMIT 1;
