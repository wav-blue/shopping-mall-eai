package io.github.wav_blue.eai.entity;

/**
 * 운송 (SHIPMENT_TB). PK: SHIPMENT_ID + APPLICANT_KEY
 */
public record Shipment(
		String shipmentId,
		String applicantKey,
		String orderId,
		String itemId,
		String address
) {
}
