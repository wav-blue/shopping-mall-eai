package io.github.wav_blue.eai.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import io.github.wav_blue.eai.exception.EaiException;
import io.github.wav_blue.eai.exception.ErrorCode;
import io.github.wav_blue.eai.file.OrderFileService;
import io.github.wav_blue.eai.order.parser.OrderLine;
import org.junit.jupiter.api.Test;

class OrderServiceTest {

	private static final OrderLine VALID = new OrderLine("U1", "홍길동", "서울", "I1", "우산", "100");
	private static final OrderLine NO_HEADER = new OrderLine("U2", null, null, "I2", "양말", "200");

	private final OrderRepository repository = mock();
	private final OrderFileService orderFileService = mock();
	private final OrderService service = new OrderService(new SequentialIdGenerator(), repository,
			orderFileService, new EaiProperties("KEY", "NAME"));

	@Test
	void 값이_모두_있는_주문만_ID를_발급해_저장한다() {
		when(repository.findLastOrderId("KEY")).thenReturn("A010");

		List<Order> saved = service.save(List.of(NO_HEADER, VALID));

		assertThat(saved).containsExactly(
				new Order("A011", "KEY", "U1", "I1", "홍길동", "서울", "우산", "100", OrderStatus.ORDER_SAVED));
		verify(repository).saveAll(saved);
		verify(orderFileService).prepare(saved);
	}

	@Test
	void 저장할_주문이_없으면_실패한다() {
		assertThatThrownBy(() -> service.save(List.of(NO_HEADER))).isInstanceOfSatisfying(EaiException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.NO_VALID_ORDER));
		verify(repository, never()).saveAll(any());
	}
}
