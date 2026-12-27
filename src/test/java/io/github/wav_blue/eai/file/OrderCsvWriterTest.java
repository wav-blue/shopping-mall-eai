package io.github.wav_blue.eai.file;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;

import io.github.wav_blue.eai.entity.Order;
import io.github.wav_blue.eai.entity.OrderStatus;
import org.junit.jupiter.api.Test;

class OrderCsvWriterTest {

	private static final String HEADER = "\uFEFFORDER_ID,APPLICANT_KEY,USER_ID,ITEM_ID,NAME,ADDRESS,ITEM_NAME,PRICE\r\n";

	private final OrderCsvWriter writer = new OrderCsvWriter();

	@Test
	void BOM과_컬럼명_다음에_주문을_한_줄씩_쓴다() {
		assertThat(write(order("A001", "서울", "우산"), order("A002", "부산", "양말"))).isEqualTo(HEADER
				+ "A001,KEY,U1,I1,홍길동,서울,우산,100\r\n"
				+ "A002,KEY,U1,I1,홍길동,부산,양말,100\r\n");
	}

	@Test
	void 쉼표_큰따옴표_줄바꿈이_있는_값은_큰따옴표로_감싼다() {
		assertThat(write(order("A001", "서울, 강남구\n1층", "24\" 우산"))).isEqualTo(HEADER
				+ "A001,KEY,U1,I1,홍길동,\"서울, 강남구\n1층\",\"24\"\" 우산\",100\r\n");
	}

	private String write(Order... orders) {
		return new String(writer.write(List.of(orders)), StandardCharsets.UTF_8);
	}

	private static Order order(String orderId, String address, String itemName) {
		return new Order(orderId, "KEY", "U1", "I1", "홍길동", address, itemName, "100", OrderStatus.ORDER_SAVED);
	}
}
