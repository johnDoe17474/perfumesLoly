package mx.perfumesloly.comun;

import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import mx.perfumesloly.pagos.PasarelaNoDisponibleException;
import mx.perfumesloly.usuarios.CredencialesInvalidasException;

/** Convierte las excepciones en respuestas con el formato {@link ErrorApi}. */
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

    @ExceptionHandler(ReglaNegocioException.class)
    ResponseEntity<ErrorApi> reglaNegocio(ReglaNegocioException e) {
        return responder(HttpStatus.CONFLICT, ErrorApi.de(e.getCodigo(), e.getMessage()));
    }

    @ExceptionHandler(NoEncontradoException.class)
    ResponseEntity<ErrorApi> noEncontrado(NoEncontradoException e) {
        return responder(HttpStatus.NOT_FOUND, ErrorApi.de("NO_ENCONTRADO", e.getMessage()));
    }

    // Una dirección que no corresponde a ningún endpoint ni archivo: 404, no un error interno.
    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ErrorApi> rutaInexistente(NoResourceFoundException e) {
        return responder(HttpStatus.NOT_FOUND, ErrorApi.de("NO_ENCONTRADO", "La ruta solicitada no existe."));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorApi> validacion(MethodArgumentNotValidException e) {
        List<ErrorApi.Detalle> detalles = e.getBindingResult().getFieldErrors().stream()
                .map(error -> new ErrorApi.Detalle(error.getField(), error.getDefaultMessage()))
                .toList();
        return responder(HttpStatus.BAD_REQUEST,
                new ErrorApi("VALIDACION", "Hay datos inválidos.", detalles, Instant.now()));
    }

    @ExceptionHandler(DatoInvalidoException.class)
    ResponseEntity<ErrorApi> datoInvalido(DatoInvalidoException e) {
        return responder(HttpStatus.BAD_REQUEST, new ErrorApi("VALIDACION", "Hay datos inválidos.",
                List.of(new ErrorApi.Detalle(e.getCampo(), e.getMessage())), Instant.now()));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<ErrorApi> peticionIlegible(Exception e) {
        return responder(HttpStatus.BAD_REQUEST, ErrorApi.de("VALIDACION", "La petición tiene un formato inválido."));
    }

    // Spring Security las maneja antes de llegar aquí en la mayoría de los casos; se dejan por @PreAuthorize.
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ErrorApi> sinPermiso(AccessDeniedException e) {
        return responder(HttpStatus.FORBIDDEN, ErrorApi.de("SIN_PERMISO", "Tu rol no tiene permiso para esta acción."));
    }

    @ExceptionHandler(CredencialesInvalidasException.class)
    ResponseEntity<ErrorApi> credenciales(CredencialesInvalidasException e) {
        return responder(HttpStatus.UNAUTHORIZED, ErrorApi.de("CREDENCIALES_INVALIDAS", e.getMessage()));
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ErrorApi> noAutenticado(AuthenticationException e) {
        return responder(HttpStatus.UNAUTHORIZED, ErrorApi.de("NO_AUTENTICADO", "Inicia sesión para continuar."));
    }

    // Mercado Pago sin configurar o sin responder. 503 = "inténtalo más tarde" (y el webhook se reintenta).
    @ExceptionHandler(PasarelaNoDisponibleException.class)
    ResponseEntity<ErrorApi> pasarelaNoDisponible(PasarelaNoDisponibleException e) {
        return responder(HttpStatus.SERVICE_UNAVAILABLE, ErrorApi.de("PAGO_NO_DISPONIBLE", e.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorApi> inesperado(Exception e) {
        log.error("Error inesperado", e);
        return responder(HttpStatus.INTERNAL_SERVER_ERROR, ErrorApi.de("ERROR_INTERNO", "Ocurrió un error inesperado."));
    }

    private ResponseEntity<ErrorApi> responder(HttpStatus estado, ErrorApi error) {
        return ResponseEntity.status(estado).body(error);
    }
}
