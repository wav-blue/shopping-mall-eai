package io.github.wav_blue.eai.shipment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import io.github.wav_blue.eai.entity.Order;
import io.github.wav_blue.eai.entity.OrderStatus;
import io.github.wav_blue.eai.entity.Shipment;
import io.github.wav_blue.eai.order.OrderRepository;
import org.junit.jupiter.api.Test;

class ShipmentServiceTest {

	private static final Order ORDER = order("A011", OrderStatus.ORDER_SAVED);
	private static final Order FAILED_ORDER = order("A012", OrderStatus.SHIPMENT_CONNECTION_FAILED);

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

	@Test
	void 운송이_이미_있으면_주문_상태만_바꾼다() {
		when(orderRepository.updateStatus("A011", "KEY", OrderStatus.ORDER_SAVED, OrderStatus.SHIPMENT_SAVED))
				.thenReturn(1);
		when(shipmentRepository.existsByOrderId("KEY", "A011")).thenReturn(true);

		assertThat(service.register(ORDER, "A001")).isTrue();

		verify(shipmentRepository, never()).save(any());
	}

	@Test
	void 연결에_실패했던_주문을_다시_등록한다() {
		when(orderRepository.updateStatus("A012", "KEY", OrderStatus.SHIPMENT_CONNECTION_FAILED,
				OrderStatus.SHIPMENT_SAVED)).thenReturn(1);

		assertThat(service.register(FAILED_ORDER, "A001")).isTrue();

		verify(shipmentRepository).save(new Shipment("A001", "KEY", "A012", "I1", "서울"));
	}

	@Test
	void 연결_실패로_아직_기록하지_않은_주문만_상태를_바꾼다() {
		service.markConnectionFailed(List.of(ORDER, FAILED_ORDER));

		verify(orderRepository).updateStatus("A011", "KEY", OrderStatus.ORDER_SAVED,
				OrderStatus.SHIPMENT_CONNECTION_FAILED);
		verifyNoMoreInteractions(orderRepository);
	}

	private static Order order(String orderId, OrderStatus status) {
		return new Order(orderId, "KEY", "U1", "I1", "홍길동", "서울", "우산", "100", status);
	}
}
