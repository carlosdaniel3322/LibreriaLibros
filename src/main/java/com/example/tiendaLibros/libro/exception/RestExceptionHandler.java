package com.example.tiendaLibros.libro.exception;

import java.time.OffsetDateTime;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.example.tiendaLibros.revista.exception.RevistaNotFoundException;

@RestControllerAdvice
public class RestExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(RestExceptionHandler.class);

	@ExceptionHandler(LibroNotFoundException.class)
	public ResponseEntity<ApiError> handleNotFound(LibroNotFoundException ex, HttpServletRequest request) {
		return notFoundResponse(ex, request);
	}

	@ExceptionHandler(RevistaNotFoundException.class)
	public ResponseEntity<ApiError> handleNotFound(RevistaNotFoundException ex, HttpServletRequest request) {
		return notFoundResponse(ex, request);
	}

	@ExceptionHandler(BadCredentialsException.class)
	public ResponseEntity<ApiError> handleBadCredentials(BadCredentialsException ex, HttpServletRequest request) {
		return errorResponse(
				HttpStatus.UNAUTHORIZED,
				"Usuario o contraseña incorrectos",
				request.getRequestURI());
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
		return errorResponse(
				HttpStatus.FORBIDDEN,
				"No tiene permisos para realizar esta operación",
				request.getRequestURI());
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request) throws Exception {
		// Deja que Spring resuelva las excepciones propias del framework (400, 404, 405...)
		// en lugar de convertirlas en un 500.
		if (ex instanceof ErrorResponse) {
			throw ex;
		}

		log.error("Error no controlado en {}", request.getRequestURI(), ex);
		return errorResponse(
				HttpStatus.INTERNAL_SERVER_ERROR,
				"Error interno del servidor",
				request.getRequestURI());
	}

	private ResponseEntity<ApiError> notFoundResponse(RuntimeException ex, HttpServletRequest request) {
		return errorResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request.getRequestURI());
	}

	private ResponseEntity<ApiError> errorResponse(HttpStatus status, String message, String path) {
		return ResponseEntity.status(status)
				.body(new ApiError(
						OffsetDateTime.now().toString(),
						status.value(),
						status.getReasonPhrase(),
						message,
						path));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
		List<String> errores = ex.getBindingResult()
				.getFieldErrors()
				.stream()
				.map(error -> error.getField() + ": " + error.getDefaultMessage())
				.toList();

		return errorResponse(HttpStatus.BAD_REQUEST, String.join(" | ", errores), request.getRequestURI());
	}
}
