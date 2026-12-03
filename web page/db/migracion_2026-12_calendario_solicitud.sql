-- =====================================================================================
-- Migración (diciembre 2026): liga el calendario con las solicitudes y agrega la fecha programada.
-- Para una base que ya existe y no se quiere recrear con `ant load-db`. Se puede ejecutar varias veces.
--   psql -h localhost -U sigma -d sigma_sgm -f db/migracion_2026-12_calendario_solicitud.sql
-- =====================================================================================
ALTER TABLE solicitudes_mantenimiento ADD COLUMN IF NOT EXISTS fecha_programada DATE;

ALTER TABLE programa_anual
    ADD COLUMN IF NOT EXISTS solicitud_id BIGINT REFERENCES solicitudes_mantenimiento (id) ON DELETE SET NULL;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uq_programa_solicitud') THEN
        ALTER TABLE programa_anual ADD CONSTRAINT uq_programa_solicitud UNIQUE (solicitud_id);
    END IF;
END $$;
