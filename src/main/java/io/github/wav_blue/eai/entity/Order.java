package io.github.wav_blue.eai.entity;

/**
 * 주문 (ORDER_TB). PK: ORDER_ID + APPLICANT_KEY
 */
public record Order(
		String orderId,
		String applicantKey,
		String userId,
		String itemId,
		String name,
		String address,
		String itemName,
		String price,
		OrderStatus status
) {
}
