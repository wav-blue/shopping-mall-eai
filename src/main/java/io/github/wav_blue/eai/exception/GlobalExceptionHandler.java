package io.github.wav_blue.eai.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler
	ResponseEntity<ErrorResponse> handle(EaiException e) {
		log.warn("요청 처리 실패: {}", e.getErrorCode(), e);
		return respond(e.getErrorCode(), e.getMessage());
	}

	@ExceptionHandler
	ResponseEntity<ErrorResponse> handle(MissingServletRequestPartException e) {
		return respond(ErrorCode.FILE_REQUIRED, ErrorCode.FILE_REQUIRED.getMessage());
	}

	@ExceptionHandler
	ResponseEntity<ErrorResponse> handle(DataIntegrityViolationException e) {
		log.error("DB 제약 조건 위반", e);
		return respond(ErrorCode.DB_CONSTRAINT_VIOLATION, ErrorCode.DB_CONSTRAINT_VIOLATION.getMessage());
	}

	@ExceptionHandler({ CannotCreateTransactionException.class, DataAccessResourceFailureException.class })
	ResponseEntity<ErrorResponse> handleConnectionFailure(RuntimeException e) {
		log.error("DB 연결 실패", e);
		return respond(ErrorCode.DB_CONNECTION_FAILED, ErrorCode.DB_CONNECTION_FAILED.getMessage());
	}

	private ResponseEntity<ErrorResponse> respond(ErrorCode errorCode, String message) {
		return ResponseEntity.status(errorCode.getHttpStatus()).body(new ErrorResponse(errorCode, message));
	}
}
