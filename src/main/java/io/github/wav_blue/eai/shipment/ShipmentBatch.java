package io.github.wav_blue.eai.shipment;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 운송 등록 배치. 주기는 application.yaml의 eai.shipment.batch-cron으로 정한다.
 */
@Slf4j
@Component
public class ShipmentBatch {

	@Scheduled(cron = "${eai.shipment.batch-cron}")
	public void run() {
		log.info("운송 등록 배치 실행");
		// TODO: ORDER_SAVED 주문을 조회해 SHIPMENT_TB에 일괄 추가한다.
	}
}
