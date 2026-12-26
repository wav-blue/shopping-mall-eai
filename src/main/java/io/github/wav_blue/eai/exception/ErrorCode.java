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
	DUPLICATE_HEADER(HttpStatus.BAD_REQUEST, "USER_ID가 같은 HEADER의 내용이 서로 다릅니다.");

	private final HttpStatus httpStatus;
	private final String message;
}
