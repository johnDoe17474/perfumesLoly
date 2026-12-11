// Configuración para desarrollo (`ng serve`).
// usarMock = true: la app responde con datos de ejemplo en memoria (ver core/mock.interceptor.ts),
// útil mientras el backend no está listo. Cámbialo a false para hablar con Spring Boot en local.
export const environment = {
  apiUrl: 'http://localhost:8080/api/v1',
  usarMock: true,
};
