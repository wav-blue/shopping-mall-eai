package io.github.wav_blue.eai.shipment;

import io.github.wav_blue.eai.entity.Order;
import io.github.wav_blue.eai.entity.OrderStatus;
import io.github.wav_blue.eai.entity.Shipment;
import io.github.wav_blue.eai.order.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ShipmentService {

	private final OrderRepository orderRepository;
	private final ShipmentRepository shipmentRepository;

	/**
	 * 주문 한 건을 운송으로 등록한다. 상태를 먼저 바꿔 주문 행을 잠그므로 같은 주문이 중복 등록되지 않는다.
	 * @return 이미 처리된 주문이라 등록하지 않았으면 false
	 */
	@Transactional
	public boolean register(Order order, String shipmentId) {
		if (changeStatus(order, OrderStatus.SHIPMENT_SAVED) == 0) {
			return false;
		}
		shipmentRepository.save(new Shipment(shipmentId, order.applicantKey(), order.orderId(), order.itemId(),
				order.address()));
		return true;
	}

	@Transactional
	public void markInvalid(Order order) {
		changeStatus(order, OrderStatus.SHIPMENT_INVALID_DATA);
	}

	private int changeStatus(Order order, OrderStatus to) {
		return orderRepository.updateStatus(order.orderId(), order.applicantKey(), OrderStatus.ORDER_SAVED, to);
	}
}
