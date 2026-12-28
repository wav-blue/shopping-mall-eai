package io.github.wav_blue.eai.shipment;

/**
 * 운송 DB 연결 실패. 주문 DB의 연결 실패와 구분하기 위해 사용한다.
 */
public class ShipmentConnectionException extends RuntimeException {

	public ShipmentConnectionException(Throwable cause) {
		super("운송 DB에 연결할 수 없습니다.", cause);
	}
}
