package lt.concertsafe.api;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import lt.concertsafe.service.InvalidRequestException;
import lt.concertsafe.service.NotFoundException;
import lt.concertsafe.service.SeatConflictException;

/** Turns exceptions into HTTP status codes and a small JSON error body. */
@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(NotFoundException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public ErrorResponse handleNotFound(NotFoundException e) {
		return new ErrorResponse("NOT_FOUND", e.getMessage());
	}

	@ExceptionHandler(SeatConflictException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	public ErrorResponse handleConflict(SeatConflictException e) {
		return new ErrorResponse("CONFLICT", e.getMessage());
	}

	/** Safety net: the database unique index refused a second active reservation for a seat. */
	@ExceptionHandler(DataIntegrityViolationException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	public ErrorResponse handleDatabaseConflict(DataIntegrityViolationException e) {
		return new ErrorResponse("CONFLICT", "A requested seat is no longer available.");
	}

	@ExceptionHandler(InvalidRequestException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ErrorResponse handleInvalidRequest(InvalidRequestException e) {
		return new ErrorResponse("BAD_REQUEST", e.getMessage());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ErrorResponse handleValidation(MethodArgumentNotValidException e) {
		String field = e.getBindingResult().getFieldErrors().isEmpty() ? "request"
				: e.getBindingResult().getFieldErrors().get(0).getField();
		return new ErrorResponse("BAD_REQUEST", "Invalid or missing field: " + field + ".");
	}

	@ExceptionHandler(MissingRequestHeaderException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ErrorResponse handleMissingHeader(MissingRequestHeaderException e) {
		return new ErrorResponse("BAD_REQUEST", "Missing header " + e.getHeaderName() + ".");
	}

	@ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class })
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ErrorResponse handleUnreadable(Exception e) {
		return new ErrorResponse("BAD_REQUEST", "Request could not be read.");
	}

}
