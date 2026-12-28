package io.github.wav_blue.eai.shipment;

import java.util.List;

import io.github.wav_blue.eai.entity.Order;
import io.github.wav_blue.eai.entity.OrderStatus;
import io.github.wav_blue.eai.entity.Shipment;
import io.github.wav_blue.eai.order.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 주문 DB와 운송 DB를 함께 사용한다. 트랜잭션은 주문 DB에만 적용되며, 운송 DB에는 저장 즉시 커밋된다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShipmentService {

	private final OrderRepository orderRepository;
	private final ShipmentRepository shipmentRepository;

	/**
	 * 주문 한 건을 운송으로 등록한다. 상태를 먼저 바꿔 주문 행을 잠그므로 같은 주문이 중복 등록되지 않는다.
	 * 운송을 저장하지 못하면 주문 상태도 되돌린다.
	 * @return 이미 처리된 주문이라 등록하지 않았으면 false
	 */
	@Transactional
	public boolean register(Order order, String shipmentId) {
		if (changeStatus(order, OrderStatus.SHIPMENT_SAVED) == 0) {
			return false;
		}
		// 이전 실행에서 운송은 저장됐지만 주문 상태를 커밋하지 못한 경우에는 상태만 바꾼다.
		if (shipmentRepository.existsByOrderId(order.applicantKey(), order.orderId())) {
			log.warn("운송이 이미 등록되어 있어 주문 상태만 변경: ORDER_ID={}", order.orderId());
			return true;
		}
		shipmentRepository.save(new Shipment(shipmentId, order.applicantKey(), order.orderId(), order.itemId(),
				order.address()));
		return true;
	}

	@Transactional
	public void markInvalid(Order order) {
		changeStatus(order, OrderStatus.SHIPMENT_INVALID_DATA);
	}

	/** 이미 연결 실패로 기록된 주문은 다시 바꾸지 않는다. */
	@Transactional
	public void markConnectionFailed(List<Order> orders) {
		orders.stream()
				.filter(order -> order.status() != OrderStatus.SHIPMENT_CONNECTION_FAILED)
				.forEach(order -> changeStatus(order, OrderStatus.SHIPMENT_CONNECTION_FAILED));
	}

	private int changeStatus(Order order, OrderStatus to) {
		return orderRepository.updateStatus(order.orderId(), order.applicantKey(), order.status(), to);
	}
}
