import { HttpErrorResponse } from '@angular/common/http';
import { mensajeDeError } from './errores';

describe('mensajeDeError', () => {
  it('usa el mensaje del formato único de errores del API', () => {
    const error = new HttpErrorResponse({
      status: 409,
      error: { codigo: 'STOCK_INSUFICIENTE', mensaje: 'No hay piezas.' },
    });
    expect(mensajeDeError(error)).toBe('No hay piezas.');
  });

  it('avisa cuando no hay conexión con el servidor', () => {
    expect(mensajeDeError(new HttpErrorResponse({ status: 0 }))).toBe(
      'No hay conexión con el servidor.',
    );
  });
});
