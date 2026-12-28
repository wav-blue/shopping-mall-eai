package io.github.wav_blue.eai.shipment;

import java.util.List;

import io.github.wav_blue.eai.EaiProperties;
import io.github.wav_blue.eai.common.IdGenerator;
import io.github.wav_blue.eai.entity.Order;
import io.github.wav_blue.eai.entity.OrderStatus;
import io.github.wav_blue.eai.order.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.RecoverableDataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.CannotCreateTransactionException;

/**
 * 운송 등록 배치. 주기는 application.yaml의 eai.shipment.batch-cron으로 정한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ShipmentBatch {

	private final OrderRepository orderRepository;
	private final ShipmentRepository shipmentRepository;
	private final ShipmentService shipmentService;
	private final IdGenerator idGenerator;
	private final EaiProperties properties;

	/** 저장 완료된 주문과 운송 DB 연결에 실패했던 주문을 한 건씩 운송으로 등록한다. 데이터가 잘못된 주문을 제외하고, 등록하지 못한 주문은 다음 주기에 다시 시도한다. */
	@Scheduled(cron = "${eai.shipment.batch-cron}")
	public void run() {
		try {
			registerAll(orderRepository.findByStatus(properties.applicantKey(), OrderStatus.ORDER_SAVED,
					OrderStatus.SHIPMENT_CONNECTION_FAILED));
		}
		catch (CannotCreateTransactionException | DataAccessResourceFailureException
				| RecoverableDataAccessException e) {
			log.error("주문 DB 연결 실패로 운송 등록을 중단합니다. 남은 주문은 다음 주기에 다시 시도합니다.", e);
		}
	}

	private void registerAll(List<Order> orders) {
		if (orders.isEmpty()) {
			return;
		}
		int processed = 0;
		int registered = 0;
		try {
			List<String> ids = idGenerator.nextIds("SHIPMENT_ID",
					shipmentRepository.findLastShipmentId(properties.applicantKey()), orders.size());
			for (; processed < orders.size(); processed++) {
				if (register(orders.get(processed), ids.get(processed))) {
					registered++;
				}
			}
		}
		catch (ShipmentConnectionException e) {
			List<Order> remaining = orders.subList(processed, orders.size());
			log.error("운송 DB 연결 실패로 운송 등록을 중단합니다. 남은 주문 {}건은 다음 주기에 다시 시도합니다.",
					remaining.size(), e);
			shipmentService.markConnectionFailed(remaining);
		}
		log.info("운송 {}건 등록, {}건 제외", registered, processed - registered);
	}

	private boolean register(Order order, String shipmentId) {
		try {
			return shipmentService.register(order, shipmentId);
		}
		catch (ShipmentConnectionException | CannotCreateTransactionException | DataAccessResourceFailureException
				| RecoverableDataAccessException e) {
			throw e;
		}
		catch (DuplicateKeyException e) {
			// 주문 데이터의 문제가 아니므로 상태를 유지해 다음 주기에 새 ID로 다시 시도한다.
			log.warn("SHIPMENT_ID 중복: ORDER_ID={}, SHIPMENT_ID={}", order.orderId(), shipmentId);
		}
		catch (DataIntegrityViolationException e) {
			log.warn("운송 데이터가 유효하지 않은 주문: ORDER_ID={}", order.orderId(), e);
			shipmentService.markInvalid(order);
		}
		catch (RuntimeException e) {
			log.error("운송 등록 실패: ORDER_ID={}", order.orderId(), e);
		}
		return false;
	}
}
