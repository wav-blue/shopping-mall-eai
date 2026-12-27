package io.github.wav_blue.eai.order;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import io.github.wav_blue.eai.EaiProperties;
import io.github.wav_blue.eai.common.SequentialIdGenerator;
import io.github.wav_blue.eai.entity.Order;
import io.github.wav_blue.eai.entity.OrderStatus;
import io.github.wav_blue.eai.exception.EaiException;
import io.github.wav_blue.eai.exception.ErrorCode;
import io.github.wav_blue.eai.file.OrderFileService;
import io.github.wav_blue.eai.order.parser.OrderLine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

	private final SequentialIdGenerator idGenerator;
	private final OrderRepository repository;
	private final OrderFileService orderFileService;
	private final EaiProperties properties;

	/**
	 * 값이 모두 있는 주문만 저장하고, 회계팀에 보낼 CSV를 준비한다. 도중에 오류가 나면 전부 롤백한다.
	 * @return 저장한 주문
	 */
	@Transactional
	public List<Order> save(List<OrderLine> lines) {
		List<OrderLine> valid = lines.stream().filter(this::isComplete).toList();
		if (valid.isEmpty()) {
			throw new EaiException(ErrorCode.NO_VALID_ORDER);
		}

		List<String> ids = idGenerator.nextIds(repository.findLastOrderId(properties.applicantKey()), valid.size());
		List<Order> orders = new ArrayList<>();
		for (int i = 0; i < valid.size(); i++) {
			orders.add(toOrder(ids.get(i), valid.get(i)));
		}
		repository.saveAll(orders);
		orderFileService.prepare(orders);
		log.info("주문 {}건 저장, {}건 제외", orders.size(), lines.size() - orders.size());
		return orders;
	}

	private boolean isComplete(OrderLine line) {
		boolean complete = Stream.of(line.userId(), line.name(), line.address(), line.itemId(), line.itemName(),
				line.price()).allMatch(Objects::nonNull);
		if (!complete) {
			// 이름과 주소가 모두 없으면 USER_ID가 같은 HEADER가 없는 것으로 본다.
			String reason = line.name() == null && line.address() == null ? "고객 정보가 없는 상품" : "값이 누락된 상품";
			log.warn("{} : USER_ID={}, ITEM_ID={}", reason, line.userId(), line.itemId());
		}
		return complete;
	}

	private Order toOrder(String orderId, OrderLine line) {
		return new Order(orderId, properties.applicantKey(), line.userId(), line.itemId(), line.name(), line.address(),
				line.itemName(), line.price(), OrderStatus.ORDER_SAVED);
	}
}
