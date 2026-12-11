import { HttpErrorResponse } from '@angular/common/http';

/** Convierte un error HTTP en un mensaje legible usando el formato único de errores del API. */
export function mensajeDeError(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.error?.mensaje) return error.error.mensaje;
    if (error.status === 0) return 'No hay conexión con el servidor.';
    if (error.status === 403) return 'No tienes permiso para esta acción.';
  }
  return 'Ocurrió un error inesperado. Intenta de nuevo.';
}
