package io.github.wav_blue.eai.order.parser;

/**
 * 주문 한 건의 원본 데이터. XML 형식과 무관한 공통 결과이며, 값이 없는 항목은 null이다.
 */
public record OrderLine(
		String userId,
		String name,
		String address,
		String itemId,
		String itemName,
		String price
) {
}
