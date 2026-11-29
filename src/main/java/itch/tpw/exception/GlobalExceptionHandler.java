package itch.tpw.exception;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	//errores que lanzamos en el servicio (404 no existe, 409 duplicado)
	@ExceptionHandler(ResponseStatusException.class)
	public ResponseEntity<Map<String, Object>> manejarResponseStatus(ResponseStatusException ex) {
		return construirRespuesta(HttpStatus.valueOf(ex.getStatusCode().value()), ex.getReason(), null);
	}

	//errores de validación del DTO (@NotBlank, @Pattern, @Size)
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<Map<String, Object>> manejarValidacion(MethodArgumentNotValidException ex) {
		Map<String, String> errores = new HashMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(error -> errores.put(error.getField(), error.getDefaultMessage()));
		return construirRespuesta(HttpStatus.BAD_REQUEST, "Datos de entrada inválidos", errores);
	}

	//JSON mal escrito (falta una coma, una llave, etc.)
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<Map<String, Object>> manejarJsonInvalido(HttpMessageNotReadableException ex) {
		return construirRespuesta(HttpStatus.BAD_REQUEST, "El JSON enviado no es válido", null);
	}

	//ruta que no existe, por ejemplo /api/categoriass
	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<Map<String, Object>> manejarRutaInexistente(NoResourceFoundException ex) {
	    return construirRespuesta(HttpStatus.NOT_FOUND, "La ruta solicitada no existe", null);
	}

	//metodo HTTP no permitido, por ejemplo DELETE a /api/categorias sin id
	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<Map<String, Object>> manejarMetodoNoPermitido(HttpRequestMethodNotSupportedException ex) {
	    return construirRespuesta(HttpStatus.METHOD_NOT_ALLOWED,
	            "Metodo " + ex.getMethod() + " no permitido en esta ruta", null);
	}
	
	//id que no es número, por ejemplo /api/categorias/abc
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<Map<String, Object>> manejarTipoInvalido(MethodArgumentTypeMismatchException ex) {
		return construirRespuesta(HttpStatus.BAD_REQUEST,
				"El parámetro '" + ex.getName() + "' tiene un valor inválido: " + ex.getValue(), null);
	}

	//cualquier otro error no previsto
	@ExceptionHandler(Exception.class)
	public ResponseEntity<Map<String, Object>> manejarGeneral(Exception ex) {
		System.out.println("Error no controlado: " + ex.getMessage());
		return construirRespuesta(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error interno en el servidor", null);
	}

	//arma el JSON de respuesta, siempre con el mismo formato
	private ResponseEntity<Map<String, Object>> construirRespuesta(HttpStatus status, String mensaje,
			Map<String, String> errores) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("timestamp", LocalDateTime.now());
		body.put("status", status.value());
		body.put("error", status.getReasonPhrase());
		body.put("mensaje", mensaje);
		if (errores != null) {
			body.put("errores", errores);
		}
		return new ResponseEntity<>(body, status);
	}
	
	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<Map<String, Object>> manejarNoAutenticado(AuthenticationException ex) {
	    return construirRespuesta(HttpStatus.UNAUTHORIZED, "Se requiere un access token válido", null);
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<Map<String, Object>> manejarAccesoDenegado(AccessDeniedException ex) {
	    return construirRespuesta(HttpStatus.FORBIDDEN, "No tiene permisos para realizar esta operación", null);
	}
}