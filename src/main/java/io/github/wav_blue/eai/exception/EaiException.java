package io.github.wav_blue.eai.exception;

import lombok.Getter;

/**
 * 공통 예외. 오류 종류는 {@link ErrorCode}로 구분한다.
 */
@Getter
public class EaiException extends RuntimeException {

	private final ErrorCode errorCode;

	public EaiException(ErrorCode errorCode) {
		super(errorCode.getMessage());
		this.errorCode = errorCode;
	}

	/**
	 * @param detail 문제가 된 값. 메시지 뒤에 붙는다.
	 */
	public EaiException(ErrorCode errorCode, String detail) {
		super("%s (%s)".formatted(errorCode.getMessage(), detail));
		this.errorCode = errorCode;
	}

	public EaiException(ErrorCode errorCode, Throwable cause) {
		super(errorCode.getMessage(), cause);
		this.errorCode = errorCode;
	}
}
