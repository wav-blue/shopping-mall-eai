package io.github.wav_blue.eai.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 주문 상태 (ORDER_TB.STATUS). DB에는 상수 이름을 그대로 저장한다.
 */
@Getter
@RequiredArgsConstructor
public enum OrderStatus {

	ORDER_SAVED("주문 저장 완료"),
	ORDER_CONNECTION_FAILED("주문 저장 중 데이터 연결 실패"),
	ORDER_INVALID_DATA("주문 데이터가 유효하지 않음"),

	SHIPMENT_SAVED("운송 등록 완료"),
	SHIPMENT_CONNECTION_FAILED("운송 등록 중 데이터 연결 실패"),
	SHIPMENT_INVALID_DATA("운송 데이터가 유효하지 않음"),

	COMPLETED("전체 완료"),
	FTP_CONNECTION_FAILED("FTP 서버 연결 실패"),
	FTP_UPLOAD_FAILED("FTP 파일 업로드 실패");

	private final String description;
}
