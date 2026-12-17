/**
 * Colores por familia olfativa.
 *
 * El cliente no puede oler en línea, así que cada familia tiene un color fijo que le da una pista de cómo huele
 * (café = amaderada, rosa = floral, ámbar = oriental, amarillo = cítrica).
 * La familia llega como texto libre (ADR-011), por eso se reconoce por la palabra con la que empieza:
 * "Amaderada aromática" usa el color de "amaderada".
 */
export interface ColorFamilia {
  /** Color fuerte: puntos, frasco dibujado. */
  color: string;
  /** Tono claro: fondo de la foto del producto. */
  claro: string;
}

const COLORES: Record<string, ColorFamilia> = {
  amaderada: { color: '#8a5a3c', claro: '#f3e9e1' },
  floral: { color: '#d2497a', claro: '#fce6ee' },
  oriental: { color: '#c46f1e', claro: '#fbebdb' },
  citrica: { color: '#c99a00', claro: '#fcf4d2' },
};

/** Color neutro para familias que aún no tienen color asignado (o productos sin familia). */
const NEUTRO: ColorFamilia = { color: '#5c5c5c', claro: '#f3f3f1' };

/** Quita acentos y mayúsculas para comparar ("Cítrica" -> "citrica"). */
function normalizar(texto: string): string {
  return texto
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .trim();
}

export function colorDeFamilia(familia?: string): ColorFamilia {
  if (!familia) return NEUTRO;
  const texto = normalizar(familia);
  const clave = Object.keys(COLORES).find((c) => texto.startsWith(c));
  return clave ? COLORES[clave] : NEUTRO;
}

/**
 * Convierte un campo de texto libre con comas ("Oficina, noche") en valores limpios (["Oficina", "Noche"]).
 * Sirve para armar los filtros de ocasión y temporada.
 */
export function separarValores(texto?: string): string[] {
  if (!texto) return [];
  return texto
    .split(',')
    .map((v) => v.trim())
    .filter((v) => v.length > 0)
    .map((v) => v[0].toUpperCase() + v.slice(1));
}
