package io.github.wav_blue.eai.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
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

	private ResponseEntity<ErrorResponse> respond(ErrorCode errorCode, String message) {
		return ResponseEntity.status(errorCode.getHttpStatus()).body(new ErrorResponse(errorCode, message));
	}
}
