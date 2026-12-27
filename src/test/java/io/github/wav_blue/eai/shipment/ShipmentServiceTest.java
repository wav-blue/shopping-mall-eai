package io.github.wav_blue.eai.shipment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.wav_blue.eai.entity.Order;
import io.github.wav_blue.eai.entity.OrderStatus;
import io.github.wav_blue.eai.entity.Shipment;
import io.github.wav_blue.eai.order.OrderRepository;
import org.junit.jupiter.api.Test;

class ShipmentServiceTest {

	private static final Order ORDER = new Order("A011", "KEY", "U1", "I1", "홍길동", "서울", "우산", "100",
			OrderStatus.ORDER_SAVED);

	private final OrderRepository orderRepository = mock();
	private final ShipmentRepository shipmentRepository = mock();
	private final ShipmentService service = new ShipmentService(orderRepository, shipmentRepository);

	@Test
	void 주문_상태를_바꾸고_운송을_저장한다() {
		when(orderRepository.updateStatus("A011", "KEY", OrderStatus.ORDER_SAVED, OrderStatus.SHIPMENT_SAVED))
				.thenReturn(1);

		assertThat(service.register(ORDER, "A001")).isTrue();

		verify(shipmentRepository).save(new Shipment("A001", "KEY", "A011", "I1", "서울"));
	}

	@Test
	void 이미_처리된_주문은_저장하지_않는다() {
		assertThat(service.register(ORDER, "A001")).isFalse();

		verify(shipmentRepository, never()).save(any());
	}
}
