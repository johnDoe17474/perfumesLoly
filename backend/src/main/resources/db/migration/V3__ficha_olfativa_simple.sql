-- La ficha olfativa se simplifica a familia, ocasión, temporada y descripción (ADR-015).
-- Las notas de salida/corazón/fondo y "similar a" ya no se capturan ni se muestran.
ALTER TABLE producto DROP COLUMN notas_salida;
ALTER TABLE producto DROP COLUMN notas_corazon;
ALTER TABLE producto DROP COLUMN notas_fondo;
ALTER TABLE producto DROP COLUMN similar_a;
