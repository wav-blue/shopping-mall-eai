package io.github.wav_blue.eai.order;

import java.util.List;

import io.github.wav_blue.eai.entity.Order;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class OrderRepository {

	private final JdbcTemplate jdbcTemplate;

	/** 규칙에 맞는 ORDER_ID 중 가장 큰 값. 없으면 null */
	public String findLastOrderId(String applicantKey) {
		return jdbcTemplate.queryForObject("""
				SELECT MAX(ORDER_ID)
				  FROM ORDER_TB
				 WHERE APPLICANT_KEY = ?
				   AND REGEXP_LIKE(ORDER_ID, '^[A-Z][0-9]{3}$')
				""", String.class, applicantKey);
	}

	public void saveAll(List<Order> orders) {
		jdbcTemplate.batchUpdate("""
				INSERT INTO ORDER_TB
				       (ORDER_ID, APPLICANT_KEY, USER_ID, ITEM_ID, NAME, ADDRESS, ITEM_NAME, PRICE, STATUS)
				VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
				""", orders.stream().map(this::toRow).toList());
	}

	private Object[] toRow(Order order) {
		return new Object[] {
				order.orderId(), order.applicantKey(), order.userId(), order.itemId(), order.name(),
				order.address(), order.itemName(), order.price(), order.status().name()
		};
	}
}
