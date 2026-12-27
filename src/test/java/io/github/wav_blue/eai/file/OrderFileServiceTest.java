package io.github.wav_blue.eai.file;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.matches;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.util.List;

import io.github.wav_blue.eai.EaiProperties;
import io.github.wav_blue.eai.entity.Order;
import io.github.wav_blue.eai.entity.OrderStatus;
import org.junit.jupiter.api.Test;

class OrderFileServiceTest {

	private static final List<Order> ORDERS = List.of(
			new Order("A001", "KEY", "U1", "I1", "홍길동", "서울", "우산", "100", OrderStatus.ORDER_SAVED));

	private final OrderCsvWriter csvWriter = new OrderCsvWriter();
	private final FileSender fileSender = mock();
	private final OrderFileService service = new OrderFileService(csvWriter, fileSender,
			new EaiProperties("KEY", "NAME"));

	@Test
	void 이름과_일시로_파일명을_만들어_보낸다() throws IOException {
		service.send(ORDERS);

		verify(fileSender).send(matches("^NAME_\\d{8}_\\d{9}\\.csv$"), eq(csvWriter.write(ORDERS)));
	}

	@Test
	void 전송에_실패해도_예외를_던지지_않는다() throws IOException {
		doThrow(new IOException("전송 실패")).when(fileSender).send(any(), any());

		assertThatCode(() -> service.send(ORDERS)).doesNotThrowAnyException();
	}
}
