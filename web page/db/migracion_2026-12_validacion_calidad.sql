-- Validación de calidad: migración idempotente que conserva los datos existentes.
ALTER TABLE solicitudes_mantenimiento
    ADD COLUMN IF NOT EXISTS calidad_validada_por BIGINT REFERENCES usuarios (id),
    ADD COLUMN IF NOT EXISTS calidad_fecha TIMESTAMP,
    ADD COLUMN IF NOT EXISTS calidad_firma CHAR(64),
    ADD COLUMN IF NOT EXISTS calidad_observaciones VARCHAR(500),
    -- PNG de la firma dibujada; queda null en las validaciones anteriores a la firma manuscrita
    ADD COLUMN IF NOT EXISTS calidad_firma_imagen BYTEA;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_solicitudes_calidad'
            AND conrelid = 'solicitudes_mantenimiento'::regclass) THEN
        ALTER TABLE solicitudes_mantenimiento ADD CONSTRAINT ck_solicitudes_calidad CHECK (
            (calidad_validada_por IS NULL AND calidad_fecha IS NULL AND calidad_firma IS NULL)
            OR (calidad_validada_por IS NOT NULL AND calidad_fecha IS NOT NULL AND calidad_firma IS NOT NULL));
    END IF;
END $$;
