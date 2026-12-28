package io.github.wav_blue.eai.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * API 요청의 실패 원인
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

	FILE_REQUIRED(HttpStatus.BAD_REQUEST, "XML 파일이 없습니다."),
	UNSUPPORTED_ENCODING(HttpStatus.BAD_REQUEST, "지원하지 않는 문자 인코딩입니다."),
	INVALID_XML_FORMAT(HttpStatus.BAD_REQUEST, "지원하지 않는 XML 형식입니다."),
	UNKNOWN_XML_TAG(HttpStatus.BAD_REQUEST, "알 수 없는 태그가 있습니다."),
	DUPLICATE_HEADER(HttpStatus.BAD_REQUEST, "USER_ID가 같은 HEADER의 내용이 서로 다릅니다."),
	NO_VALID_ORDER(HttpStatus.BAD_REQUEST, "저장할 수 있는 주문이 없습니다."),
	DB_CONSTRAINT_VIOLATION(HttpStatus.BAD_REQUEST, "DB 제약 조건에 맞지 않는 데이터가 있습니다."),

	ORDER_ID_CONFLICT(HttpStatus.CONFLICT, "일시적인 문제로 주문을 저장하지 못했습니다. 다시 시도해 주세요."),

	FILE_SAVE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "파일을 저장할 수 없습니다."),
	SEQUENTIAL_ID_EXHAUSTED(HttpStatus.INTERNAL_SERVER_ERROR, "사용할 수 있는 ID가 부족합니다."),
	DB_CONNECTION_FAILED(HttpStatus.SERVICE_UNAVAILABLE, "DB에 연결할 수 없습니다.");

	private final HttpStatus httpStatus;
	private final String message;
}
