package io.github.wav_blue.eai.shipment;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import io.github.wav_blue.eai.EaiProperties;
import io.github.wav_blue.eai.common.SequentialIdGenerator;
import io.github.wav_blue.eai.entity.Order;
import io.github.wav_blue.eai.entity.OrderStatus;
import io.github.wav_blue.eai.order.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.CannotCreateTransactionException;

class ShipmentBatchTest {

	private static final Order FIRST = order("A001");
	private static final Order SECOND = order("A002");

	private final OrderRepository orderRepository = mock();
	private final ShipmentRepository shipmentRepository = mock();
	private final ShipmentService service = mock();
	private final ShipmentBatch batch = new ShipmentBatch(orderRepository, shipmentRepository, service,
			new SequentialIdGenerator(), new EaiProperties("KEY", "NAME"));

	@Test
	void 마지막_ID_다음부터_발급해_등록한다() {
		givenOrders(FIRST, SECOND);
		when(shipmentRepository.findLastShipmentId("KEY")).thenReturn("A010");

		batch.run();

		verify(service).register(FIRST, "A011");
		verify(service).register(SECOND, "A012");
	}

	@Test
	void 데이터가_잘못된_주문만_실패로_바꾸고_계속한다() {
		givenOrders(FIRST, SECOND);
		when(service.register(FIRST, "A001")).thenThrow(new DataIntegrityViolationException("제약 조건 위반"));

		batch.run();

		verify(service).markInvalid(FIRST);
		verify(service).register(SECOND, "A002");
	}

	@Test
	void DB_연결에_실패하면_중단한다() {
		givenOrders(FIRST, SECOND);
		when(service.register(FIRST, "A001")).thenThrow(new CannotCreateTransactionException("연결 실패"));

		batch.run();

		verify(service, never()).markInvalid(any());
		verify(service, never()).register(SECOND, "A002");
	}

	private void givenOrders(Order... orders) {
		when(orderRepository.findByStatus("KEY", OrderStatus.ORDER_SAVED)).thenReturn(List.of(orders));
	}

	private static Order order(String orderId) {
		return new Order(orderId, "KEY", "U1", "I1", "홍길동", "서울", "우산", "100", OrderStatus.ORDER_SAVED);
	}
}
